# Osmium OS

A monochrome, privacy-first Android for the POCO M2 Pro (`gram`), built in modules on top of crDroid 13.2 (Android 17).

| Folder | What it is | State |
|---|---|---|
| `apps/privacy` | Osmium Privacy: shows which apps can use the camera, microphone, location, SMS and more | Opens on a POCO M2 Pro with Android 12 |
| `boot-animation` | Draws the dot "Os" start-up animation | Built, not tested on a phone |
| `modules` | Packs the boot animation, theme, privacy defaults and Privacy app as Magisk modules | Built, not tested on a phone |
| `design/screens` | The 34 screen designs | Design |
| `demo` | The whole phone as a web page; open `index.html` | Works |

## Build

Needs Ubuntu packages `openjdk-21-jdk-headless aapt apksigner zipalign dalvik-exchange android-sdk-platform-23` and Python with `cairocffi pillow`.

```sh
export OSMIUM_KEY=/path/to/OSMIUM_KEY   # osmium-release.keystore + password.txt
(cd boot-animation && python3 make.py)
sh apps/privacy/build.sh
(cd modules && python3 make.py)         # writes modules/out/*.zip
(cd demo && python3 build.py)           # rebuilds screens.js after a design change
```

## Rules

- The signing key never goes into this repository. Android accepts an update only if it has the same key.
- App ids start with `os.osmium.` and never change after release.
- Raise `versionCode` in the manifest for every release.

## Versions

- **1.0** crDroid 13.2 with our theme, boot animation, privacy defaults, Privacy app, microG, F-Droid, Aurora
- **1.1** Home, app drawer, widgets
- **1.2** Gallery that removes location on share, Pro camera, one-time codes that delete themselves
- **2.0** Dot lock screen, own update server, final build without root

## License

GPL-3.0. See `LICENSE`. If you share a changed version, you must share its source too.
