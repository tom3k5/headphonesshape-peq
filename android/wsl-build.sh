#!/usr/bin/env bash
# Build from Linux or WSL with the toolchain in toolchain.env (copy toolchain.env.example and edit it; the copy is
# gitignored). Plain ./gradlew works too - this wrapper only adds the optional flags below.
#
# If Android Studio on Windows shares the repo, it writes android/local.properties with a Windows sdk.dir (C:\...).
# AGP prefers that file over ANDROID_HOME, so a WSL build would fail; the wrapper parks the file for the duration of
# the build and puts it back afterwards.
#
# HSPEQ_BUILD_ROOT (optional) moves every build directory off the repo, e.g. when the repo sits on a slow mount.
# HSPEQ_SIGNING (optional, maintainer) signs the release APK, see app/build.gradle.kts.
# HSPEQ_ISOLATE_CGROUP (default 1) runs Gradle in a transient user systemd scope with memory/swap caps so heavy R8
# builds cannot trip systemd-oomd against the caller's terminal cgroup. Set to 0 to disable.
# The former names CONTOUR_BUILD_ROOT and CONTOUR_SIGNING are still read, so an existing toolchain.env keeps working.
#
# Usage (from anywhere):
#   android/wsl-build.sh :core:test
#   android/wsl-build.sh :app:assembleRelease
#   android/wsl-build.sh :app:assemblePerf
set -euo pipefail
here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# An explicit caller override wins over the maintainer's default build location.
caller_build_root="${HSPEQ_BUILD_ROOT:-${CONTOUR_BUILD_ROOT:-}}"
if [[ -f "$HOME/.config/headphonesshape-peq/toolchain.env" ]]; then
  source "$HOME/.config/headphonesshape-peq/toolchain.env"
elif [[ -f "$here/toolchain.env" ]]; then
  # shellcheck source=toolchain.env.example
  source "$here/toolchain.env"
else
  source "$here/toolchain.env.example"
fi
HSPEQ_BUILD_ROOT="${HSPEQ_BUILD_ROOT:-${CONTOUR_BUILD_ROOT:-}}"
HSPEQ_SIGNING="${HSPEQ_SIGNING:-${CONTOUR_SIGNING:-}}"
[[ -n "$caller_build_root" ]] && HSPEQ_BUILD_ROOT="$caller_build_root"
cd "$here"

parked=""
if [[ -f local.properties ]] && grep -qiE '^sdk\.dir=[A-Z]:' local.properties; then
  parked="local.properties.windows-parked"
  mv local.properties "$parked"
  trap 'mv -f "'"$parked"'" local.properties 2>/dev/null || true' EXIT
fi

flags=()
if [[ -n "${HSPEQ_BUILD_ROOT:-}" ]]; then
  flags+=(--project-cache-dir "$HSPEQ_BUILD_ROOT/project-cache"
          -Phspeq.buildRoot="$HSPEQ_BUILD_ROOT"
          -Pkotlin.project.persistent.dir="$HSPEQ_BUILD_ROOT/kotlin-persistent")
fi
[[ -n "${HSPEQ_SIGNING:-}" ]] && flags+=(-Phspeq.signing="$HSPEQ_SIGNING")

# Isolate Gradle in a transient user systemd scope when available so memory/swap spikes during R8 or Lint
# stay bounded and cannot cause systemd-oomd to kill the caller's terminal cgroup.
HSPEQ_ISOLATE_CGROUP="${HSPEQ_ISOLATE_CGROUP:-1}"
HSPEQ_MEMORY_HIGH="${HSPEQ_MEMORY_HIGH:-50%}"
HSPEQ_MEMORY_MAX="${HSPEQ_MEMORY_MAX:-65%}"
HSPEQ_SWAP_MAX="${HSPEQ_SWAP_MAX:-2G}"

# no exec: the EXIT trap must run to put local.properties back
if [[ "$HSPEQ_ISOLATE_CGROUP" != "0" ]] \
  && command -v systemd-run >/dev/null 2>&1 \
  && [[ -n "${XDG_RUNTIME_DIR:-}" && -S "${XDG_RUNTIME_DIR}/bus" ]] \
  && [[ "$(systemctl --user is-system-running 2>/dev/null || true)" =~ ^(running|degraded)$ ]]; then
  systemd-run --user --scope --quiet \
    -p "MemoryHigh=${HSPEQ_MEMORY_HIGH}" \
    -p "MemoryMax=${HSPEQ_MEMORY_MAX}" \
    -p "MemorySwapMax=${HSPEQ_SWAP_MAX}" \
    -- ./gradlew "${flags[@]}" "$@"
else
  ./gradlew "${flags[@]}" "$@"
fi
