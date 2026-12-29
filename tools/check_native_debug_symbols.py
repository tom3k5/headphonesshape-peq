#!/usr/bin/env python3
"""Inspect native debug metadata in an Android App Bundle without modifying it."""

import argparse
import json
import struct
import sys
import zipfile
from dataclasses import dataclass
from pathlib import Path


SYMBOL_PREFIX = "BUNDLE-METADATA/com.android.tools.build.debugsymbols/"


@dataclass(frozen=True)
class ElfInfo:
    build_id: str | None
    has_functions: bool


def inspect_elf(data: bytes) -> ElfInfo:
    """Read the GNU build ID and defined functions in the full symbol table."""
    if len(data) < 16 or data[:4] != b"\x7fELF" or data[4] not in (1, 2) or data[5] not in (1, 2):
        raise ValueError("not a supported ELF file")
    wide = data[4] == 2
    endian = "<" if data[5] == 1 else ">"

    def unpack(fmt: str, offset: int) -> tuple:
        try:
            return struct.unpack_from(endian + fmt, data, offset)
        except struct.error as exc:
            raise ValueError("truncated ELF structure") from exc

    header = unpack("HHIQQQIHHHHHH" if wide else "HHIIIIIHHHHHH", 16)
    phoff, shoff = header[4], header[5]
    phsize, phnum, shsize, shnum = header[8:12]
    phfmt = "IIQQQQQQ" if wide else "IIIIIIII"
    shfmt = "IIQQQQIIQQ" if wide else "IIIIIIIIII"
    if (phnum and phsize < struct.calcsize(endian + phfmt)) or (
        shnum and shsize < struct.calcsize(endian + shfmt)
    ):
        raise ValueError("invalid ELF table size")

    notes = []
    for i in range(phnum):
        ph = unpack(phfmt, phoff + i * phsize)
        if ph[0] == 4:  # PT_NOTE
            notes.append((ph[2], ph[5]) if wide else (ph[1], ph[4]))
    sections = [unpack(shfmt, shoff + i * shsize) for i in range(shnum)]
    for section in sections:
        if section[1] == 7:  # SHT_NOTE
            notes.append((section[4], section[5]))

    build_id = None
    for offset, size in notes:
        end = offset + size
        if end > len(data):
            raise ValueError("truncated ELF note")
        while offset + 12 <= end:
            namesz, descsz, kind = unpack("III", offset)
            offset += 12
            name_end = offset + namesz
            desc_start = (name_end + 3) & ~3
            desc_end = desc_start + descsz
            if desc_end > end:
                raise ValueError("invalid ELF note size")
            if kind == 3 and data[offset:name_end].rstrip(b"\0") == b"GNU":
                build_id = data[desc_start:desc_end].hex()
            offset = (desc_end + 3) & ~3

    has_functions = False
    symfmt = "IBBHQQ" if wide else "IIIBBH"
    symsize = struct.calcsize(endian + symfmt)
    for section in sections:
        if section[1] != 2:  # SHT_SYMTAB, excluding the dynamic symbol table
            continue
        offset, size, link, entry_size = section[4], section[5], section[6], section[9]
        if entry_size < symsize or offset + size > len(data) or link >= len(sections):
            raise ValueError("invalid ELF symbol table")
        strings = sections[link]
        start, length = strings[4], strings[5]
        if start + length > len(data):
            raise ValueError("truncated ELF string table")
        for pos in range(offset, offset + size - symsize + 1, entry_size):
            sym = unpack(symfmt, pos)
            name, info, index = (sym[0], sym[1], sym[3]) if wide else (sym[0], sym[3], sym[5])
            if (info & 15) == 2 and index != 0 and 0 < name < length:
                has_functions = True
                break
    return ElfInfo(build_id, has_functions)


def load_allowlist(path: str) -> dict[tuple[str, str, str], str]:
    """Load known upstream pre-stripped native libraries keyed by (abi, library, build_id)."""
    raw = json.loads(Path(path).read_text(encoding="utf-8"))
    entries = raw.get("libraries") if isinstance(raw, dict) else None
    if not isinstance(entries, list):
        raise ValueError("allowlist JSON must contain a 'libraries' list")
    allowlist: dict[tuple[str, str, str], str] = {}
    for index, entry in enumerate(entries):
        if not isinstance(entry, dict):
            raise ValueError(f"allowlist entry {index} must be an object")
        abi = entry.get("abi")
        library = entry.get("library")
        build_id = entry.get("build_id")
        if not all(isinstance(v, str) and v.strip() for v in (abi, library, build_id)):
            raise ValueError(f"allowlist entry {index} requires non-empty abi, library, and build_id")
        key = (abi.strip(), library.strip(), build_id.strip().lower())
        if key in allowlist:
            raise ValueError(f"duplicate allowlist entry for {'/'.join(key[:2])} ({key[2]})")
        artifact = entry.get("artifact")
        reason = entry.get("reason")
        parts = [v.strip() for v in (artifact, reason) if isinstance(v, str) and v.strip()]
        allowlist[key] = " - ".join(parts) if parts else "known upstream stripped library"
    return allowlist


def inspect_bundle_detailed(
    path: str,
    allowlist: dict[tuple[str, str, str], str] | None = None,
) -> tuple[list[str], list[str], list[str]]:
    """Return missing, invalid, and allowlisted native library entries for an App Bundle."""
    libraries: dict[tuple[str, str], ElfInfo] = {}
    symbols: dict[tuple[str, str], list[tuple[str, ElfInfo]]] = {}
    with zipfile.ZipFile(path) as bundle:
        names = bundle.namelist()
        if "BundleConfig.pb" not in names or "base/manifest/AndroidManifest.xml" not in names:
            raise ValueError("not an Android App Bundle")
        for name in names:
            parts = name.split("/")
            if len(parts) == 4 and parts[1] == "lib" and parts[3].endswith(".so"):
                key = (parts[2], parts[3])
                info = inspect_elf(bundle.read(name))
                if key in libraries and libraries[key] != info:
                    raise ValueError(f"conflicting libraries for {'/'.join(key)}")
                libraries[key] = info
            elif name.startswith(SYMBOL_PREFIX):
                relative = name[len(SYMBOL_PREFIX):].split("/")
                if len(relative) != 2 or not relative[1].endswith((".so.sym", ".so.dbg")):
                    continue
                abi, filename = relative
                key = (abi, filename[:-4])
                symbols.setdefault(key, []).append((name, inspect_elf(bundle.read(name))))

    missing, invalid, allowed = [], [], []
    known = allowlist or {}
    for key, library in sorted(libraries.items()):
        label = "/".join(key)
        candidates = symbols.get(key, [])
        if not candidates:
            allow_key = (key[0], key[1], library.build_id.lower()) if library.build_id else None
            if allow_key and allow_key in known:
                allowed.append(f"{label} (build_id={allow_key[2]}: {known[allow_key]})")
            else:
                missing.append(f"{label} (no metadata)")
            continue
        verified = False
        for name, symbol in candidates:
            if library.build_id and symbol.build_id and library.build_id != symbol.build_id:
                invalid.append(f"{name} (build ID mismatch)")
            elif not symbol.has_functions:
                invalid.append(f"{name} (no defined functions in symbol table)")
            elif library.build_id and symbol.build_id:
                verified = True
        if not verified:
            missing.append(f"{label} (no verified symbols)")
    return missing, invalid, allowed


def inspect_bundle(
    path: str,
    allowlist: dict[tuple[str, str, str], str] | None = None,
) -> tuple[list[str], list[str]]:
    """Return missing symbols and invalid metadata for each packaged native library."""
    missing, invalid, _ = inspect_bundle_detailed(path, allowlist=allowlist)
    return missing, invalid


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("bundle", help="path to the .aab file")
    parser.add_argument("--allowlist", help="JSON file of known upstream pre-stripped native libraries by ABI and build ID")
    parser.add_argument("--require-symbols", action="store_true", help="fail if any non-allowlisted native library lacks verified symbols")
    parser.add_argument("--github-annotations", action="store_true", help="emit a GitHub Actions warning for missing symbols")
    args = parser.parse_args()
    try:
        allowlist = load_allowlist(args.allowlist) if args.allowlist else None
        missing, invalid, allowed = inspect_bundle_detailed(args.bundle, allowlist=allowlist)
    except (OSError, ValueError, zipfile.BadZipFile, json.JSONDecodeError) as exc:
        print(f"Cannot inspect bundle: {exc}", file=sys.stderr)
        return 1
    for item in allowed:
        print(f"Known upstream stripped native library (allowlisted): {item}")
    for item in missing:
        print(f"Missing native symbols: {item}")
    for item in invalid:
        print(f"Invalid native symbols: {item}", file=sys.stderr)
    if missing and args.github_annotations:
        print("::warning title=Native debug symbols::Some native libraries lack verified symbols. See the inspection output.")
    if not missing and not invalid:
        if allowed:
            print("All non-allowlisted native libraries have matching symbols.")
        else:
            print("All packaged native libraries have matching symbols, or the bundle contains no native libraries.")
    return int(bool(invalid or (missing and args.require_symbols)))


if __name__ == "__main__":
    sys.exit(main())
