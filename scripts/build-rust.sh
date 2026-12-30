#!/usr/bin/env bash
# 构建 Rust core（suye-core）：跑测试 → 生成 Kotlin 绑定 → 交叉编译 Android .so。
# 用法：scripts/build-rust.sh
# 前置：Rust（含 x86_64-linux-android / aarch64-linux-android targets）、cargo-ndk、NDK、
#       Windows 上还需要 MSVC link.exe 与 Windows SDK lib（可用环境变量覆盖下面三个默认值）。
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
CORE="$ROOT/suye-core"
CARGO="${CARGO:-$USERPROFILE/.cargo/bin/cargo.exe}"

MSVC_BIN="${MSVC_BIN:-/c/Program Files (x86)/Microsoft Visual Studio/2022/BuildTools/VC/Tools/MSVC/14.42.34433/bin/Hostx64/x64}"
MSVC_LIB="${MSVC_LIB:-C:\\Program Files (x86)\\Microsoft Visual Studio\\2022\\BuildTools\\VC\\Tools\\MSVC\\14.42.34433\\lib\\x64}"
WIN_SDK_LIB="${WIN_SDK_LIB:-C:\\Users\\Administrator\\.win-sdk-nuget\\c}"
export PATH="$MSVC_BIN:$PATH"
export LIB="$MSVC_LIB;$WIN_SDK_LIB\\um\\x64;$WIN_SDK_LIB\\ucrt\\x64"
export ANDROID_NDK_HOME="${ANDROID_NDK_HOME:-$LOCALAPPDATA/Android/Sdk/ndk/25.2.9519653}"

cd "$CORE"
"$CARGO" test
"$CARGO" build
"$CARGO" run --bin uniffi-bindgen -- generate --library target/debug/suye_core.dll --language kotlin --out-dir "$ROOT/app/src/main/java"
"$CARGO" ndk -t x86_64 -t arm64-v8a -o "$ROOT/app/src/main/jniLibs" build --release
echo "done: bindings -> app/src/main/java/uniffi/suye_core, libs -> app/src/main/jniLibs"
