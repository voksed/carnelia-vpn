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
| tun2socks bridge | `libgojni.so`, `tun2socks.aar` | see upstream | https://github.com/xjasonlyu/tun2socks |

## Binary provenance (arm64-v8a)

The APK ships a single ABI, `arm64-v8a`. SHA-256 of every shipped `.so` is recorded in
[`android/app/src/main/jniLibs/SHA256SUMS`](android/app/src/main/jniLibs/SHA256SUMS) and checked in CI,
so a binary cannot change without the checksum file changing in the same commit.

| File | Version | SHA-256 | How the version was determined |
|---|---|---|---|
| `libsingbox.so` | sing-box v1.13.12 | `c73d7e68cb76fb755a415b4a1e0ab1e3d59f3360072de9094aee28d2cfa70d96` | Go build info embedded in the binary |
| `libxray_core.so` | Xray 26.3.27 | `19101a8191d6d606da975f719c8cdb80b8710b87ab17edc00ef74b9e39588714` | version banner printed at runtime |
| `libhysteria2.so` | Hysteria 2 (version not recorded) | `0d8511d0e9ab5162a38e41cae90e470a1a109591a35d5e19226d781629cb5917` | module path `apernet/hysteria/app/v2` only |
| `libamneziawg.so` | amneziawg-go v0.2.18 | `74772e18651a975730f9d3cfd109ad6cf4dbde13e217f0d57da1d26683c83af2` | Go build info embedded in the binary |
| `libhev-socks5-tunnel.so` | hev-socks5-tunnel 0.2.5 (unconfirmed) | `14d648ba1d383ead34b70077dd02f0a3b8d238f6c8fe4c058b742feda3d21ebd` | version string found in the binary |
| `libgojni.so` | tun2socks bridge (version not recorded) | `4073bf13bee5ae7578d6aa305cd4783e533abacc2b6361bfb042fa33058c45ea` | none |

**Known gap:** this repository does not record whether these binaries were downloaded from
upstream releases or built locally, nor the exact commits and build flags. Until that is written
down, treat the table above as an inventory, not a reproducible-build statement. To verify
a binary yourself, build the upstream tag with the Android NDK and compare behaviour, or ask
for the build recipe in an issue.

## Removed components

`liberror-code.so` (a closed-source binary from the Happ client, with its `HappDecryptor` and
`ErrorCodeJNIWrapper` wrappers) was removed: it had no source in this repository, was not
listed here, and nothing in the app called it. `happ://crypt*` links are still handled by the
pure-Kotlin `HappCrypt5Decryptor`.

Because **sing-box is licensed under GPL-3.0**, the combined work (the ChimeraWire
APK) is distributed under the **GNU General Public License v3.0** — see [LICENSE](LICENSE).
This is a copyleft ("share-alike") obligation: any redistributed or modified build
must also be offered under GPL-3.0 with source available.

> Note: license identifiers above reflect each project's upstream license at the time
> of writing. If you fork or redistribute, verify each dependency against its current
> upstream license.
