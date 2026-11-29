# XHS Home Hider

[简体中文](README.md) | **English**

An LSPosed / Xposed self-discipline module for Xiaohongshu (REDnote). Blocks passive home feeds to stop endless scrolling, while keeping active search, messages, profiles, and note details unaffected.

<p align="center">
  <img src="docs/screenshots/shield-en.png" width="240" alt="Daylight paper-white shield" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/shield-dark-en.png" width="240" alt="AMOLED pure-black shield" />
</p>

## Features

- **Adaptive Shield & Mute**: Locally shields Explore, Category, Following (optional allowlist), Live, and RED video feeds, matching Xiaohongshu light/dark themes and preventing background audio leaks.
- **Timed Breaks / Permanent Block**: Default 15 min break (30 min custom cap) + 2h cooldown with one-tap early lock, or enable Permanent Block Mode to remove break access completely.
- **Optional Limits**: Daily quota cap, scheduled curfew, and bottom-bar cleanup (hide Market / + / Messages, all off by default).
- **Native Experience**: Material 3 UI, EN/ZH switching, and instant live hot-sync with zero restarts.

## Usage

1. Download and install the APK from [Releases](../../releases).
2. Enable the module in LSPosed and select **Xiaohongshu** only.
3. Force-stop and relaunch Xiaohongshu.

## Build

Requires JDK 17+ and Android SDK (API 35):

```bash
./gradlew testDebugUnitTest assembleDebug
```

## Notes & License

- Supports Android 8.1 to 17 and LSPosed v1.9 to v2.x; verified on Xiaohongshu `9.56.0`.
- Unofficial third-party project unaffiliated with Xiaohongshu. Zero network access or telemetry; for personal digital wellbeing only.
- Licensed under [GPL-3.0](LICENSE).
