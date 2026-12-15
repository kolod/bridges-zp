# ZP Bridges (Мости ЗП)

A small Android app that shows whether the bridges of Zaporizhzhia and the DniproHES dam are open or closed to traffic, and keeps a history of the changes.

It does only what the bridge screen of the city app «Цифрове Запоріжжя» does. The rest of that app is left out: accounts, appeals, transport cards and the general news.

Free, ad-free and open source. No account, no analytics.

> **Status:** early release (0.1.x). Install the signed `bridges-zp.apk` from the [latest release](https://github.com/kolod/bridges-zp/releases/latest), or build from source (see **Build**).

## What it does

- **Status now.** The main screen lists every crossing with its status (closed, restricted or open), when the status was set, and any direction, detour or comment the city publishes.
- **Instant start.** The last answer of the server is stored on the phone and shown at once. The original app shows nothing until the server answers.
- **History.** A second screen lists every change the app noticed, newest first, up to 1000 entries.
- **Notifications.** A background check every 15 minutes posts a notification when a crossing closes or opens.

## Data source and server load

The app reads one public endpoint, the same one «Цифрове Запоріжжя» uses:

```
GET https://digital.zp.gov.ua/hub/api/traffic/locations
```

It is gentle with a busy server:

- **One small request.** The answer is about 1 KB. With `If-None-Match`, an unchanged answer is an empty `304`.
- **Polling while on screen.** The app asks once a minute while it is visible. In the background it asks every 15 minutes, through WorkManager, and only when there is a network.
- **No duplicate requests.** The screen, pull-to-refresh and the background worker share one request in flight.
- **Backing off.** Timeouts are short (10 s to connect, 15 s to read). After a failure the next attempt waits 15 s, 30 s, 1 min and so on, up to 10 min. Meanwhile the cached data stays on screen.

The app's other notification feeds (air-raid alerts, news) need a city account. They are not about bridges, so the app does not use them.

`statusId` 1 means closed and 3 means open, as seen on the live server. 2 is the original app's «Ускладнення» (restricted). Any other id falls back to the server's own text.

## Requirements

- Android 8.0 (API 26) or newer.
- JDK 25 (Gradle provisions it automatically, see `gradle/gradle-daemon-jvm.properties`) and an Android SDK with platform `android-37`.

## Build

```
./gradlew installDebug          # build and install the debug APK on a connected device
./gradlew :app:assembleDebug    # just build the APK
./gradlew test lint             # JVM unit tests and Android Lint
```

## Project layout

- `BridgeRepository.kt` — the single source of truth: loads the stored state at creation, shares one request in flight, records changes into the history, saves.
- `TrafficRules.kt` — pure decisions: parsing, status kinds, change detection, history cap, retry delays.
- `HttpTrafficSource.kt` — the only network code (`HttpURLConnection`, ETag, timeouts).
- `FileStateStore.kt` — the stored state as one JSON file, written atomically.
- `RefreshWorker.kt` — the 15-minute background check and its notifications.
- `BridgesViewModel.kt` — polling while visible, with back-off.
- `ui/` — `BridgesScreen` (status now), `HistoryScreen` and the Material 3 theme.
- `app/src/test/kotlin/` — `TrafficRulesTest` (on a real server answer), `BridgeRepositoryTest` (cache, 304, failures, shared request) and `LocaleCoverageTest`.

## Languages

English and Ukrainian.
