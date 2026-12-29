import json
import struct
import subprocess
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from check_native_debug_symbols import (
    SYMBOL_PREFIX,
    inspect_bundle,
    inspect_bundle_detailed,
    inspect_elf,
    load_allowlist,
)


def make_elf(build_id=b"abcd", symbols=True, wide=True):
    ident = b"\x7fELF" + bytes([2 if wide else 1, 1, 1]) + bytes(9)
    header_size, ph_size, sh_size = (64, 56, 64) if wide else (52, 32, 40)
    note = struct.pack("<III", 4, len(build_id), 3) + b"GNU\0" + build_id
    note += bytes((-len(note)) % 4)
    note_offset = header_size + ph_size
    sh_offset = (note_offset + len(note) + 7) & ~7 if symbols else 0
    header = struct.pack(
        "<" + ("HHIQQQIHHHHHH" if wide else "HHIIIIIHHHHHH"),
        3, 0, 1, 0, header_size, sh_offset, 0, header_size, ph_size, 1,
        sh_size if symbols else 0, 3 if symbols else 0, 0,
    )
    ph = (struct.pack("<IIQQQQQQ", 4, 4, note_offset, 0, 0, len(note), len(note), 4)
          if wide else struct.pack("<IIIIIIII", 4, note_offset, 0, 0, len(note), len(note), 4, 4))
    data = ident + header + ph + note
    if not symbols:
        return data
    data += bytes(sh_offset - len(data))
    sym_size = 24 if wide else 16
    sym_offset = sh_offset + 3 * sh_size
    str_offset = sym_offset + 2 * sym_size
    strings = b"\0function\0"
    shfmt = "<" + ("IIQQQQIIQQ" if wide else "IIIIIIIIII")
    data += struct.pack(shfmt, *([0] * 10))
    data += struct.pack(shfmt, 0, 3, 0, 0, str_offset, len(strings), 0, 0, 1, 0)
    data += struct.pack(shfmt, 0, 2, 0, 0, sym_offset, 2 * sym_size, 1, 0, 8, sym_size)
    data += bytes(sym_size)
    data += (struct.pack("<IBBHQQ", 1, 0x12, 0, 1, 0, 1) if wide
             else struct.pack("<IIIBBH", 1, 0, 1, 0x12, 0, 1))
    return data + strings


class NativeSymbolsTest(unittest.TestCase):
    def make_bundle(self, directory, library, symbol=None):
        path = Path(directory) / "test.aab"
        with zipfile.ZipFile(path, "w") as bundle:
            bundle.writestr("BundleConfig.pb", b"")
            bundle.writestr("base/manifest/AndroidManifest.xml", b"")
            bundle.writestr("base/lib/arm64-v8a/libtest.so", library)
            if symbol is not None:
                bundle.writestr(SYMBOL_PREFIX + "arm64-v8a/libtest.so.dbg", symbol)
        return str(path)

    def test_reads_32_and_64_bit_elf(self):
        for wide in (False, True):
            with self.subTest(wide=wide):
                info = inspect_elf(make_elf(wide=wide))
                self.assertEqual(info.build_id, b"abcd".hex())
                self.assertTrue(info.has_functions)
                self.assertFalse(inspect_elf(make_elf(symbols=False, wide=wide)).has_functions)

    def test_missing_and_matching_symbols(self):
        with tempfile.TemporaryDirectory() as directory:
            library = make_elf(symbols=False)
            missing, invalid = inspect_bundle(self.make_bundle(directory, library))
            self.assertEqual(len(missing), 1)
            self.assertEqual(invalid, [])
            self.assertEqual(inspect_bundle(self.make_bundle(directory, library, make_elf())), ([], []))

    def test_rejects_mismatched_or_empty_symbols(self):
        with tempfile.TemporaryDirectory() as directory:
            for symbol in (make_elf(b"other"), make_elf(symbols=False)):
                with self.subTest(symbol=symbol[:16]):
                    missing, invalid = inspect_bundle(self.make_bundle(directory, make_elf(symbols=False), symbol))
                    self.assertTrue(missing)
                    self.assertTrue(invalid)

    def test_strict_mode_and_invalid_input(self):
        with tempfile.TemporaryDirectory() as directory:
            path = self.make_bundle(directory, make_elf(symbols=False))
            script = Path(__file__).resolve().parents[1] / "check_native_debug_symbols.py"
            self.assertEqual(subprocess.run([sys.executable, script, path], capture_output=True).returncode, 0)
            self.assertEqual(subprocess.run([sys.executable, script, path, "--require-symbols"], capture_output=True).returncode, 1)
            with zipfile.ZipFile(path, "w") as bundle:
                bundle.writestr("unrelated", b"")
            with self.assertRaises(ValueError):
                inspect_bundle(path)
        with self.assertRaises(ValueError):
            inspect_elf(b"not an ELF")

    def test_allowlist_matches_exact_build_id_and_rejects_invalid_symbols(self):
        with tempfile.TemporaryDirectory() as directory:
            allowlist_path = Path(directory) / "allowlist.json"
            allowlist_path.write_text(
                json.dumps({
                    "libraries": [
                        {
                            "abi": "arm64-v8a",
                            "library": "libtest.so",
                            "build_id": b"abcd".hex(),
                            "artifact": "example:lib:1.0.0",
                            "reason": "upstream stripped",
                        }
                    ]
                }),
                encoding="utf-8",
            )
            allowlist = load_allowlist(str(allowlist_path))
            matching_bundle = self.make_bundle(directory, make_elf(b"abcd", symbols=False))
            missing, invalid, allowed = inspect_bundle_detailed(matching_bundle, allowlist=allowlist)
            self.assertEqual((missing, invalid), ([], []))
            self.assertEqual(len(allowed), 1)

            script = Path(__file__).resolve().parents[1] / "check_native_debug_symbols.py"
            res = subprocess.run(
                [sys.executable, script, matching_bundle, "--allowlist", str(allowlist_path), "--require-symbols", "--github-annotations"],
                capture_output=True,
                text=True,
            )
            self.assertEqual(res.returncode, 0)
            self.assertNotIn("::warning", res.stdout)

            # Different build ID must NOT be allowlisted.
            other_bundle = self.make_bundle(directory, make_elf(b"efgh", symbols=False))
            res_other = subprocess.run(
                [sys.executable, script, other_bundle, "--allowlist", str(allowlist_path), "--require-symbols", "--github-annotations"],
                capture_output=True,
                text=True,
            )
            self.assertEqual(res_other.returncode, 1)
            self.assertIn("::warning", res_other.stdout)

            # Corrupt/empty symbol metadata must still fail even when the library is allowlisted.
            bad_sym_bundle = self.make_bundle(directory, make_elf(b"abcd", symbols=False), make_elf(b"abcd", symbols=False))
            missing_bad, invalid_bad, allowed_bad = inspect_bundle_detailed(bad_sym_bundle, allowlist=allowlist)
            self.assertTrue(missing_bad)
            self.assertTrue(invalid_bad)
            self.assertEqual(allowed_bad, [])

    def test_repo_allowlist_is_valid(self):
        repo_allowlist = Path(__file__).resolve().parents[1] / "known_stripped_native_libs.json"
        entries = load_allowlist(str(repo_allowlist))
        self.assertEqual(len(entries), 4)
        self.assertEqual({abi for abi, _, _ in entries}, {"arm64-v8a", "armeabi-v7a", "x86", "x86_64"})


if __name__ == "__main__":
    unittest.main()
