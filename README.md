<div align="center">

# ezBookkeeping Native

**Native Android client and serverless ledger for ezBookkeeping**

<img src="site-ezbook/assets/icon.png" alt="App Icon" width="128"/>

<p align="center">
  <a href="https://github.com/osamaxz0/ezbook-native"><img src="https://m3-markdown-badges.vercel.app/stars/6/2/osamaxz0/ezbook-native" alt="Stars"></a>
  <a href="https://github.com/osamaxz0/ezbook-native/issues"><img src="https://m3-markdown-badges.vercel.app/issues/1/2/osamaxz0/ezbook-native" alt="Issues"></a>
  <a href="LICENSE"><img src="https://ziadoua.github.io/m3-Markdown-Badges/badges/Apache/apache2.svg" alt="Apache 2.0"></a>
  <a href="https://github.com/osamaxz0/ezbook-native/releases/latest"><img src="https://ziadoua.github.io/m3-Markdown-Badges/badges/Android/android3.svg" alt="Android"></a>
  <a href="https://kotlinlang.org"><img src="https://ziadoua.github.io/m3-Markdown-Badges/badges/Kotlin/kotlin2.svg" alt="Kotlin"></a>
  <a href="https://ezbooknative.site"><img src="https://ziadoua.github.io/m3-Markdown-Badges/badges/HTML/html2.svg" alt="Website"></a>
</p>

</div>

A modern, native **Material 3 Expressive** Android client for
**ezBookkeeping 2.x** — or a fully **serverless local ledger** on your phone.
Built from scratch in **Kotlin** and **Jetpack Compose**, with no Google
services, no telemetry and no update checks.

---

## ✨ Features

- 🎨 **Material 3 Expressive design** — dynamic color or nine seed palettes, System/Light/Dark, frosted headers
- 🖥️ **Server mode** — works with any ezBookkeeping 2.x server over HTTPS, LAN HTTP or a user-installed CA
- 📱 **Serverless mode** — keep a complete local ledger on the device, no server needed
- 🧾 **Transactions** — month browsing, search, filters, quick add, photos, tags and location
- 📊 **Statistics** — donut chart, category progress, range totals and multi-select breakdowns
- 🔌 **Offline-first** — scoped Room mirror, queued writes and conflict review on reconnect
- 👥 **Multiple profiles & accounts** — switch between servers, accounts and ledgers
- 💾 **Backup & restore** — encrypted `.ezbk` export/import plus CSV/TSV import
- 🔐 **Privacy & security** — biometric app lock, auto-lock and amount masking
- 🎛️ **Effects mode** — Auto/On/Off motion and blur, reduced-motion and TalkBack aware
- 🚫 **No telemetry** — no analytics, no network update checks

## 📸 Screenshots

<p align="center">
  <img src="site-ezbook/assets/screenshots/overview.png" alt="Overview" width="200" style="border-radius:26px;"/>
  <img src="site-ezbook/assets/screenshots/details.png" alt="Details" width="200" style="border-radius:26px;"/>
  <img src="site-ezbook/assets/screenshots/statistics.png" alt="Statistics" width="200" style="border-radius:26px;"/>
  <img src="site-ezbook/assets/screenshots/add.png" alt="Quick Add" width="200" style="border-radius:26px;"/>
</p>

## ⬇️ Download

| Source | Link |
| ------ | ---- |
| **Obtainium** | [Add repository](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/osamaxz0/ezbook-native) |
| **GitHub Releases** | [Latest release](https://github.com/osamaxz0/ezbook-native/releases/latest) |
| **Website** | [ezbooknative.site](https://ezbooknative.site) |
| **F-Droid** | _Not yet listed_ |

## 🧱 Built with

- [Kotlin](https://kotlinlang.org) + [Jetpack Compose](https://developer.android.com/jetpack/compose) / Material 3 Expressive
- [Room](https://developer.android.com/training/data-storage/room) + [KSP](https://github.com/google/ksp) — scoped offline mirror
- [Ktor Client](https://ktor.io) (OkHttp engine) · [Coil 3](https://coil-kt.github.io/coil/)
- [Haze](https://github.com/chrisbanes/haze) — frosted headers · [AndroidX Security Crypto](https://developer.android.com/jetpack/androidx/releases/security) · [Biometric](https://developer.android.com/jetpack/androidx/releases/biometric)
- [kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines) · [Navigation Compose](https://developer.android.com/jetpack/androidx/releases/navigation)

## 🛠️ Building from source

1. **Clone the repository**
   ```bash
   git clone https://github.com/osamaxz0/ezbook-native
   ```
2. **Open in Android Studio** — *Open an Existing Project*, select the cloned directory
3. **Sync and build** — let Gradle resolve dependencies, then *Build → Make Project*
4. **Run** — connect a device or start an emulator, then press *Run* ▶️

> Prefer the command line? JDK 17 and Android SDK platform 37 with build-tools 37.0.0 are required.
> ```bash
> ./gradlew testDebugUnitTest assembleRelease --no-daemon -Pkotlin.compiler.execution.strategy=in-process
> ```
> The release APK is written to `dist/ezbooknative-<versionName>-release.apk`.

See [docs/development.md](docs/development.md) for signing and build details, and [docs/api.md](docs/api.md) for the ezBookkeeping API reference.

## 🤝 Contributing

Contributions are welcome! Please feel free to submit a pull request.

1. Fork the repository
2. Create your feature branch: `git checkout -b feature/PeakFeature`
3. Commit your changes: `git commit -m 'Add some PeakFeature'`
4. Push to the branch: `git push origin feature/PeakFeature`
5. Open a pull request

## ⭐ Special thanks

- [mayswind/ezbookkeeping](https://github.com/mayswind/ezbookkeeping) — the ezBookkeeping server and API reference
- [WollyDev24/Astra](https://github.com/WollyDev24/Astra) — M3E style and themes
- [anomalyco/opencode-mobile](https://github.com/anomalyco/opencode-mobile) — photo viewer port (MIT)

## 📄 License

This project is licensed under the **Apache 2.0 License** — see the [LICENSE](LICENSE) file for details.
Third-party attributions are listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

---

<div align="center">

Made with ❤️ by [osamaxz0](https://github.com/osamaxz0)

</div>
