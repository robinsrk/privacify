<div align="center">
  <img src="fastlane/metadata/android/en-US/images/featuregraphic.png" alt="Privacify" width="100%" />
</div>

<div align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" width="104" alt="Privacify icon" />
</div>

<h1 align="center">Privacify</h1>

<p align="center">
  <strong>Privacy Control Center</strong> — monitor app permissions, review sensor history, and secure your device.
  <br />
  Your app data stays on your device. No ads, no tracking, no analytics.
</p>

<p align="center">
  <a href="https://f-droid.org/packages/dev.robin.privacify/">
    <img src="https://img.shields.io/badge/F--Droid-1976D2?style=for-the-badge&logo=f-droid&logoColor=white" alt="F-Droid" />
  </a>
  <a href="https://apt.izzysoft.de/fdroid/index/apk/dev.robin.privacify">
    <img src="https://img.shields.io/badge/IzzyOnDroid-E91E63?style=for-the-badge&logo=fdroid&logoColor=white" alt="IzzyOnDroid" />
  </a>
  <a href="https://github.com/robinsrk/privacify/releases">
    <img src="https://img.shields.io/badge/GitHub_Releases-181717?style=for-the-badge&logo=github&logoColor=white" alt="GitHub Releases" />
  </a>
  <a href="https://www.patreon.com/posts/privacify-159119797">
    <img src="https://img.shields.io/badge/Support_on_Patreon-FF424D?style=for-the-badge&logo=patreon&logoColor=white" alt="Patreon" />
  </a>
</p>

<p align="center">
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-Apache%202.0-blue?style=flat-square" alt="License" />
  </a>
  <img src="https://img.shields.io/badge/Min%20SDK-26-brightgreen?style=flat-square" alt="Min SDK" />
  <img src="https://img.shields.io/badge/Target%20SDK-34-brightgreen?style=flat-square" alt="Target SDK" />
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/github/stars/robinsrk/privacify?style=flat-square&logo=github" alt="Stars" />
  <img src="https://img.shields.io/github/downloads/robinsrk/privacify/total?style=flat-square&logo=github" alt="Downloads" />
</p>

---

## 🎬 Privacify in motion

https://github.com/user-attachments/assets/36bd5212-9024-4792-94d7-86a14e81eb59

---

## ✨ Features

### 🛡️ Standard Mode (all devices)

| Feature | Description |
|---------|-------------|
| **Privacy Dashboard** | Local risk score based on the permissions held by installed apps and the state of the local kill switches |
| **Permission Scanner** | Rates installed apps by the sensitive permissions they request |
| **Permission Analytics** | Shows permission grants and risk levels broken down by permission type |
| **App Details** | Shows an app's requested permissions, risk level and available actions |
| **APK & Bundle Installer** | Opens `.apk`, `.apks`, `.apkm` and `.xapk` files with Privacify; bundles install through root/Shizuku, single APKs can be handed to the system installer |

### ⚡ Advanced Mode (Root/Shizuku)

| Feature | Description |
|---------|-------------|
| **Hardware Kill Switches** | Block the microphone, camera and location at the system level |
| **Lockdown Mode** | Blocks all three sensors together; the active state is only shown after the sensor state is verified |
| **App Control** | Freeze/unfreeze apps, clear cache or data, force-stop, revoke permissions and manage per-app sensor access through AppOps |
| **Quick Settings Tile & Widgets** | Lockdown tile and home-screen widgets for lockdown and kill switches (verified through root/Shizuku) |

### 💎 Pro

| Feature | Description |
|---------|-------------|
| **Auto-Guard** ⭐ | Releases a kill switch only while a sensor is genuinely in use, then re-blocks and verifies it — even after sleep, restarts or root hiccups |
| **Sensor History** | Local log of microphone, camera and location use written by Auto-Guard and grouped by day |
| **App Icons** | Swap the launcher icon for Incognito, Padlock, Blind spot or Shield |
| **Extra Palettes** | Ember and Forest accent palettes on top of Tide and Zen |
| **Update Check** | Reads the latest Pro release from the Patreon post and offers the download |

<div align="center">

## 📸 Preview

  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1. Dashboard.png" width="19%" alt="Dashboard" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2. Apps.png" width="19%" alt="Permission Scanner" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3. Analytics.png" width="19%" alt="Analytics" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4. Auto Guard.png" width="19%" alt="Auto-Guard" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5. App icons.png" width="19%" alt="App icons" />

</div>

---

## 🔐 Permissions

### Base permissions (free and Pro builds)

| Permission | Reason |
|------------|--------|
| `PACKAGE_USAGE_STATS` | Special app access. Onboarding checks whether it is granted, and Pro Auto-Guard reads recent usage as a fallback to identify the foreground app |
| `QUERY_ALL_PACKAGES` | List installed apps for the permission scanner and app picker |
| `POST_NOTIFICATIONS` | Show install progress/result notifications and the Pro Auto-Guard foreground-service notification |
| `FOREGROUND_SERVICE` | Required to run foreground services |
| `FOREGROUND_SERVICE_DATA_SYNC` | Keeps `InstallService` alive while an APK or bundle installs in the background |
| `REQUEST_INSTALL_PACKAGES` | Hand APK files to the installation flow |
| `REQUEST_DELETE_PACKAGES` | Open the system uninstall confirmation dialog from app control |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Open the system prompt/settings so Auto-Guard can be exempted from battery optimization |
| `rikka.shizuku.permission.V3` | Shizuku API v3 client permission required to talk to Shizuku Manager |
| `INTERACT_ACROSS_USERS_FULL` | Declared because the bundled `rikka.shizuku.ShizukuProvider` component is protected by this system permission; it is not requested from the user and grants no ordinary app access |

The Shizuku library also merges `moe.shizuku.manager.permission.API_V23` (compatibility with older Shizuku Manager versions), and AndroidX Core adds its internal signature permission `dev.robin.privacify.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` for non-exported dynamic receivers.

### Pro build only

| Permission | Reason |
|------------|--------|
| `INTERNET` | The Pro update check reads the latest release from Patreon's public post API/page. The free build does not declare this permission |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Runs the Auto-Guard monitoring service |
| `RECEIVE_BOOT_COMPLETED` | Restart Auto-Guard after a reboot or app update |
| `USE_EXACT_ALARM` | Schedule exact restore-check alarms while the device is in Doze |

`ACCESS_NETWORK_STATE` and `WAKE_LOCK` are not declared: the app does not use them.

---

## 📦 Download

| Source | Link |
|--------|------|
| <img src="https://f-droid.org/badge/get-it-on.png" height="20" alt="F-Droid" /> | [F-Droid](https://f-droid.org/packages/dev.robin.privacify/) |
| <img src="https://gitlab.com/IzzyOnDroid/repo/-/raw/master/assets/IzzyOnDroid.png" height="20" alt="IzzyOnDroid" /> | [IzzyOnDroid](https://apt.izzysoft.de/fdroid/index/apk/dev.robin.privacify) |
| <img src="https://github.githubassets.com/favicons/favicon.svg" height="20" alt="GitHub" /> | [GitHub Releases](https://github.com/robinsrk/privacify/releases) |

---

## 🔒 Privacy

- **No ads** — zero advertising SDKs
- **No tracking** — no analytics, crash reporting or telemetry
- **Local storage** — settings and sensor history stay in app-private storage on your device; Android backup and device-to-device transfer are disabled (`android:allowBackup="false"` plus explicit exclude rules)
- **No network in the free build** — the free build neither declares `INTERNET` nor makes network requests
- **One outbound request in Pro** — the Pro update check sends an HTTPS `GET` to Patreon's public post API (`https://www.patreon.com/api/posts/159119797`, with the post page as fallback) once when the app comes to the foreground and when you tap "Check for updates". It sends no account, advertising or device identifiers; only the standard HTTP request (including your IP address and the User-Agent header) reaches Patreon

### What is stored locally

| Data | Storage |
|------|---------|
| Theme settings | Jetpack DataStore Preferences (`theme_prefs`) |
| Onboarding completion | Jetpack DataStore Preferences (`onboarding`) |
| App preferences, kill-switch intent, Auto-Guard settings, exemptions | `SharedPreferences` (`privacify_prefs`) |
| Lockdown state | `SharedPreferences` (`lockdown_prefs`) |
| Shell preference | `SharedPreferences` (`shizuku_prefs`) |
| Sensor history (Pro) | JSON file `sensor_log.json` in the app-private files directory, capped at 200 events |
| Temporary install/share files | App-private cache and app-specific external files directories; removed after use or by stale-file cleanup |

---

## 🧱 Tech Stack

| Tech | Choice |
|------|--------|
| **Language** | Kotlin |
| **UI** | Jetpack Compose + Material 3 Expressive |
| **Architecture** | MVVM with StateFlow |
| **DI** | Manual dependency injection via providers |
| **Storage** | DataStore Preferences, SharedPreferences and a local JSON log |
| **Theming** | Material 3 Expressive, dynamic color, AMOLED, palettes |
| **Privileged access** | Root shell (`su`) and Shizuku API |
| **Min SDK** | 26 |
| **Target SDK** | 34 |

---

## ⭐ Star History

<a href="https://star-history.com/#robinsrk/privacify&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=robinsrk/privacify&type=Date&theme=dark" />
    <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/svg?repos=robinsrk/privacify&type=Date" />
    <img alt="Star History Chart" src="https://api.star-history.com/svg?repos=robinsrk/privacify&type=Date" width="100%" />
  </picture>
</a>

---

## ☕ Support

If you find Privacify useful, consider supporting development on Patreon:

[![Support on Patreon](https://img.shields.io/badge/Support%20on%20Patreon-FF424D?style=for-the-badge&logo=patreon&logoColor=white)](https://www.patreon.com/posts/privacify-159119797)

Your support helps maintain the project, develop new features, and keep it free and open source.

---

## 📄 License

```
Copyright 2026 Robin

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```

See [LICENSE](LICENSE) for the full text.
