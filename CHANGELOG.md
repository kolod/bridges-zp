# Changelog

All notable changes are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
[Semantic Versioning](https://semver.org/).

## [Unreleased]

## [0.1.0] - 2026-12-15

### Added

- The main screen shows whether each bridge of Zaporizhzhia and the DniproHES dam is closed, restricted or open, with the time it was set and any direction, detour or comment. The data comes from the public endpoint of «Цифрове Запоріжжя».
- The last answer of the server is stored and shown at once on start, and stays on screen when the server cannot be reached.
- A history screen lists every change the app noticed, newest first.
- A background check every 15 minutes posts a notification when a crossing closes or opens.
- Gentle polling: once a minute while the app is visible, ETag so an unchanged answer is an empty 304, one shared request in flight, short timeouts and growing pauses after failures.
- English and Ukrainian.
- Signed release builds from a version tag (`bridges-zp.apk`).
