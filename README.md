# Osmium OS

A monochrome, privacy-first Android, built in modules. The apps and modules are made to work on many phones; the POCO M2 Pro (`gram`) with crDroid 13.2 (Android 17) is the first one we build and test on.

| Folder | What it is | State |
|---|---|---|
| `apps/privacy` | Osmium Privacy: shows which apps can use the camera, microphone, location, SMS and more | Opens on a POCO M2 Pro with Android 12 |
| `apps/home` | Osmium Home: dot clock, battery and year dots, smooth icons, app drawer, six themes | Built, its own tests pass on a POCO M2 Pro |
| `apps/gallery` | Osmium Gallery: photos, albums, zoom, bin; removes the location when you share a photo or an MP4, MOV or 3GP video | Built; tests of version 1.0 pass on a POCO M2 Pro, those of 1.1 (videos, themed popups) on an Android 12 emulator |
| `apps/camera` | Osmium Camera: simple screen for photo and video; Pro button for ISO, shutter, EV, white, focus and light graph; never saves a place | Built, its own tests pass on a POCO M2 Pro |
| `apps/themes` | Osmium Themes: 16 themes such as Ink, Cyberpunk and Sakura, or make your own; colours Osmium apps, the wallpaper and, on Osmium OS, the whole system | Built, its own tests pass on a POCO M2 Pro; system colours not run yet |
| `stock` | Builds the stock Android 17 camera (Aperture) and gallery (Glimpse) from source, with our changes on top | Both build and open on a POCO M2 Pro. The camera now has a Pro button (ISO, shutter, EV, white, focus, light graph, focus peaking, zebra, frame rate, shutter angle, sound level), tested on that phone except white, EV and focus by hand |
| `stock/gallery` | Our changes to Glimpse: shared copies carry no location (same code as Osmium Gallery), the colours and popups of Osmium Themes, no internet permission | Builds; sharing, popups and themes checked on an Android 12 emulator |
| `stock/calendar` | Osmium Calendar: the open-source calendar Etar 1.0.59 with the colours of Osmium Themes, dates in dots and themed widgets; no internet permission | Builds; month, week, day, agenda, events, reminders and widgets checked on an Android 12 emulator |
| `boot-animation` | Draws the dot "Os" start-up animation | Built, not tested on a phone |
| `modules` | Packs the boot animation, theme, privacy defaults and all apps as Magisk modules | Built and checked against the files of crDroid 13.2, not run on a phone |
| `design/screens` | The 34 screen designs | Design |
| `demo` | The whole phone as a web page; open `index.html` | Works |

## Compatibility

Osmium has three layers. Only the last one depends on the phone.

| Layer | Works on | Needs |
|---|---|---|
| **Osmium apps** | Any phone with Android 10 or newer | Nothing special: no root, no unlocked bootloader |
| **Osmium modules** | Meant for any phone whose system is close to stock Android, such as crDroid or LineageOS | Unlocked bootloader and Magisk |
| **Base system** | One build per phone family | A crDroid or similar build made for that exact phone |

To bring Osmium to another phone, install a base system made for it, then add the same apps and modules. Phones that keep their maker's own system (One UI, HyperOS, ColorOS) can use the apps, but the modules may not work there.

It has not been installed as a full OS on any phone yet.

### Base system: phones

| Phone | Codename | Status |
|---|---|---|
| POCO M2 Pro | `gram` | Main device. Privacy app opens on it; the full OS is not tested yet |
| Redmi Note 9S | `curtana` | Untested |
| Redmi Note 9 Pro (India) | `curtana` | Untested |
| Redmi Note 9 Pro (Global) | `joyeuse` | Untested |
| Redmi Note 9 Pro Max | `excalibur` | Untested |
| Redmi Note 10 Lite | `curtana` | Untested |

These phones share the Snapdragon 720G and one crDroid build, `miatoll`, so the full OS may work on all of them. Other phones need their own base build.

**Not compatible:** Redmi Note 9 (without "Pro") and Redmi Note 9 Pro 5G. The names are close, but they are different phones. Never flash a `miatoll` build on them.

### Parts

| Part | Needs | Tested on |
|---|---|---|
| Osmium Privacy app | Android 10 or newer, any phone | POCO M2 Pro, MIUI 14, Android 12: installs and opens |
| Privacy app switches for tracker blocking and lock screen messages | The Osmium module; without it they open the system settings page | Not tested |
| "Osmium Privacy" row in Settings | The Osmium module | Not tested |
| Boot animation, theme and privacy modules | Unlocked bootloader, Magisk; built for crDroid 13.2 (Android 17) | Not tested |
| Demo | Any current web browser | Chrome |

Unlocking the bootloader erases the phone. Back up first, and try this only on a phone you can afford to reset.

## Build

Needs Ubuntu packages `openjdk-21-jdk-headless aapt apksigner zipalign dalvik-exchange android-sdk-platform-23` and Python with `cairocffi pillow`.

```sh
export OSMIUM_KEY=/path/to/OSMIUM_KEY   # osmium-release.keystore + password.txt
(cd boot-animation && python3 make.py)
sh apps/privacy/build.sh
sh apps/build.sh home                    # writes apps/out/OsmiumHome.apk
sh apps/build.sh gallery
sh apps/build.sh camera
sh apps/build.sh themes
(cd modules && python3 make.py)         # writes modules/out/*.zip
(cd demo && python3 build.py)           # rebuilds screens.js after a design change
```

## Rules

- Nothing in `apps` or `modules` may depend on one phone model. Phone-specific work goes in its own `devices/<codename>` folder.
- Apps support Android 10 and newer, use only standard Android features, and fit any screen size.
- If a phone lacks a feature, the app opens the matching system page or hides the option. It never crashes.
- The signing key never goes into this repository. Android accepts an update only if it has the same key.
- App ids start with `os.osmium.` and never change after release.
- Raise `versionCode` in the manifest for every release.

## Versions

- **1.0** crDroid 13.2 with our theme, boot animation, privacy defaults, Privacy, Home and Gallery apps, microG, F-Droid, Aurora
- **1.1** Our own widgets
- **1.2** Pro camera, one-time codes that delete themselves
- **2.0** Dot lock screen, own update server, final build without root

## License

GPL-3.0. See `LICENSE`. If you share a changed version, you must share its source too.
