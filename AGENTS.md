# Project Rules: AdGuard Home One UI (`com.infer.adguardhome`)

## Versioning (Mandatory)
- On every code change / fix / feature iteration before building an APK, ALWAYS increment the app version in `app/build.gradle.kts`:
  - Increment `versionCode` by `+1`.
  - Increment the patch number of `versionName` (e.g. `1.0.1` -> `1.0.2`), unless the user explicitly specifies a minor/major version bump.
- Mention the new `versionName` (`versionCode`) in the response after building or installing the APK.
