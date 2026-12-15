# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

```
./gradlew installDebug      # build and install the debug APK
./gradlew test lint         # what CI runs
./gradlew test --tests "io.github.kolod.bridgeszp.TrafficRulesTest"
```

## Architecture

Single-activity Compose app, one module (`:app`). Layout, CI and release workflows follow the sibling apps (`dcim-organizer`, `updater`).

- Data comes from one public endpoint, `GET https://digital.zp.gov.ua/hub/api/traffic/locations`. It was found in the Hermes bundle of «Цифрове Запоріжжя» 1.1.5 (`com.digitalzaporizhzhia.app`, an Expo/React Native app). Its other feeds (`/notification`, alerts) need an account and are not about bridges: do not add them.
- `BridgeRepository` is the only owner of state (`StoredState`: last snapshot with ETag, history, last check time). It is created once in `BridgesApp` and shared by the screen and `RefreshWorker`; concurrent `refresh()` calls share one request.
- `TrafficRules` holds every pure decision and is what the tests cover.

## Key Constraints

- Be gentle with the server. Use ETag / `If-None-Match`, keep timeouts short, back off on failure, and never send parallel requests. Poll at most once a minute while visible and every 15 minutes in the background.
- Always show the cached state first. A failed request never clears it.
- The history records a change of status, direction, detour or comment. A new `updateDate` alone is not a change. Only a change of status kind is notified.
- Every string and plural must exist in English (`values`) and Ukrainian (`values-uk`) (`LocaleCoverageTest`, plus Lint `MissingTranslation` as an error).
