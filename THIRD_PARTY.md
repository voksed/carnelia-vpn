# Third-party components

ChimeraWire bundles the following native cores and libraries. Their licenses
apply to the respective binaries shipped inside the APK (`android/app/src/main/jniLibs/`).

| Component | File | License | Upstream |
|---|---|---|---|
| sing-box | `libsingbox.so` | **GPL-3.0-or-later** | https://github.com/SagerNet/sing-box |
| Xray-core | `libxray_core.so` | MPL-2.0 | https://github.com/XTLS/Xray-core |
| Hysteria2 | `libhysteria2.so` | MIT | https://github.com/apernet/hysteria |
| AmneziaWG (amneziawg-go) | `libamneziawg.so` | MIT | https://github.com/amnezia-vpn/amneziawg-go |
| hev-socks5-tunnel | `libhev-socks5-tunnel.so` | MIT | https://github.com/heiher/hev-socks5-tunnel |

## Binary provenance (arm64-v8a)

The APK ships a single ABI, `arm64-v8a`. SHA-256 of every shipped `.so` is recorded in
[`android/app/src/main/jniLibs/SHA256SUMS`](android/app/src/main/jniLibs/SHA256SUMS) and checked in CI,
so a binary cannot change without the checksum file changing in the same commit.

| File | Version | SHA-256 | How the version was determined |
|---|---|---|---|
| `libsingbox.so` | sing-box v1.13.12 | `74772e18651a975730f9d3cfd109ad6cf4dbde13e217f0d57da1d26683c83af2` | Go build info embedded in the binary |
| `libxray_core.so` | Xray 26.3.27 | `0d8511d0e9ab5162a38e41cae90e470a1a109591a35d5e19226d781629cb5917` | version banner printed at runtime |
| `libhysteria2.so` | Hysteria 2 (version not recorded) | `c73d7e68cb76fb755a415b4a1e0ab1e3d59f3360072de9094aee28d2cfa70d96` | module path `apernet/hysteria/app/v2` only |
| `libamneziawg.so` | amneziawg-go v0.2.18 | `19101a8191d6d606da975f719c8cdb80b8710b87ab17edc00ef74b9e39588714` | Go build info embedded in the binary |
| `libhev-socks5-tunnel.so` | hev-socks5-tunnel 2.20.0, commit `75dbc1e9ace6c70d3d1b94df7c283efe1de7effc` | `139acb06cddb642bed6b088c3b4881f803216c79dcf444caff9b27415318863a` | **built from source**, recipe below |

### Building `libhev-socks5-tunnel.so`

Built from the upstream tag `2.20.0` with its submodules (hev-task-system 5.12.0, lwip 2.2.1.12,
libyaml 0.2.5.4) using the Android NDK 27.3.13750724 and the project's own `Application.mk`
(which sets 16 KB page alignment):

```
git clone --depth 1 --branch 2.20.0 --recurse-submodules --shallow-submodules \
    https://github.com/heiher/hev-socks5-tunnel
cd hev-socks5-tunnel
ndk-build NDK_PROJECT_PATH=out APP_BUILD_SCRIPT=Android.mk NDK_APPLICATION_MK=Application.mk \
    APP_ABI=arm64-v8a NDK_OUT=obj NDK_LIBS_OUT=libs
```

The result is `libs/arm64-v8a/libhev-socks5-tunnel.so`. The JNI class is the upstream default,
`hev.htproxy.TProxyService`. Rebuilding with the same NDK and sources should give an equivalent binary;
bit-for-bit reproduction has not been verified.

**Known gap:** for sing-box, Xray, Hysteria 2 and amneziawg-go this repository does not record whether
the binaries were downloaded from upstream releases or built locally, nor the exact commits and build
flags. Until that is written down, treat those rows as an inventory, not a reproducible-build statement. To verify
a binary yourself, build the upstream tag with the Android NDK and compare behaviour, or ask
for the build recipe in an issue.

## Removed components

`liberror-code.so` (a closed-source binary from the Happ client, with its `HappDecryptor` and
`ErrorCodeJNIWrapper` wrappers) was removed: it had no source in this repository, was not
listed here, and nothing in the app called it. `happ://crypt*` links are still handled by the
pure-Kotlin `HappCrypt5Decryptor`.

The previous tunnel bridge, tun2socks (`libgojni.so`, `tun2socks.aar`), was removed: it had no source in this
repository and crashed with heap corruption in its lwIP layer (`tcp_abandon`). The `hev-socks5-tunnel` binary
that used to sit in `jniLibs` came from another application and was replaced by the source build above.

Because **sing-box is licensed under GPL-3.0**, the combined work (the ChimeraWire
APK) is distributed under the **GNU General Public License v3.0** — see [LICENSE](LICENSE).
This is a copyleft ("share-alike") obligation: any redistributed or modified build
must also be offered under GPL-3.0 with source available.

> Note: license identifiers above reflect each project's upstream license at the time
> of writing. If you fork or redistribute, verify each dependency against its current
> upstream license.
