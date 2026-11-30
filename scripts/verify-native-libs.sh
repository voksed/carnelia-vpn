#!/usr/bin/env bash
# Fails when the APK is missing a native core or a shipped .so differs from SHA256SUMS.
# usage: scripts/verify-native-libs.sh <apk>
set -euo pipefail
apk="${1:?apk path}"
root="$(cd "$(dirname "$0")/.." && pwd)"
libs="$root/android/app/src/main/jniLibs"
required="libxray_core.so libsingbox.so libhysteria2.so libamneziawg.so libhev-socks5-tunnel.so libgojni.so"

listing="$(unzip -l "$apk")"
for so in $required; do
  grep -q "lib/arm64-v8a/$so" <<<"$listing" || { echo "MISSING in APK: $so"; exit 1; }
done
if grep -q "lib/x86_64/\|lib/armeabi" <<<"$listing"; then
  echo "APK contains an ABI without full cores"; exit 1
fi
if grep -q "liberror-code" <<<"$listing"; then
  echo "liberror-code.so must not ship"; exit 1
fi
(cd "$libs/arm64-v8a" && sha256sum -c ../SHA256SUMS)
echo "native libs OK"
