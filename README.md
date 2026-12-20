# Mistri

**[⬇ Download the app](https://rithvik145.github.io/mistri-app/)** (Android 7+, 1.7 MB)

Mistri is an Android app that watches a machine's health using the phone's vibration sensor. Put the phone on the machine (motor, pump, fan) and it listens for changes in vibration.

## Features

- **Live watch:** learns the machine's normal vibration, then flags imbalance, misalignment and looseness.
- **Owner SMS alerts:** save the owner's phone number and the app texts them when a problem lasts more than 10 seconds (at most one SMS every 30 minutes), plus a low-battery warning.
- **Nearby mechanics:** when there's an issue, shows workshops near you that fit the fault (motor/pump rewinding, electrical, welding/fabrication, general). Works offline from a built-in list of about 5,000 Indian workshops, with call and directions buttons.
- **History** of alerts, and 8 languages: English, Hindi, Telugu, Tamil, Bengali, Marathi, Kannada, Malayalam.

## Install

Open **https://rithvik145.github.io/mistri-app/** on your phone (the download starts by itself), or get the APK from [Releases](../../releases/latest), and open it on an Android 7+ phone (allow "install unknown apps"; if Play Protect warns, tap More details → Install anyway; on new Samsung phones turn off Security → Auto Blocker first). The app sends SMS, so it is sideload only.

## Build

```bash
./gradlew assembleRelease
```

Needs JDK 17 and the Android SDK (set `sdk.dir` in `local.properties`). The APK is written to `app/build/outputs/apk/release/`.

## Contributors

- [@rithvik145](https://github.com/rithvik145)
- [@MozhiMukundhan](https://github.com/MozhiMukundhan)

## Mechanic data

`app/src/main/assets/data/mechanics.tsv` is built from OpenStreetMap by the scripts in `dataset/`: the `fetch*.sh` scripts download India in tiles from Overpass servers into `dataset/tiles/`, then `python3 build.py OUT` filters and categorises them.

Map data © OpenStreetMap contributors, available under the Open Database License (ODbL).
