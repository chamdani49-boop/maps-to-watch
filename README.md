# Maps to Watch

Google Maps turn directions on a **Redmi Watch 5 Lite**, by making the watch think it is showing the weather.

![All screens](watchface/NavNight-sheet.png)

The watch can't run third-party apps, but a custom watch face can show the weather. So the app sends **temperature = metres to the turn** and **weather icon = turn direction**, and the face draws them as a night road.

```
Google Maps notification → this Android app → Gadgetbridge → custom watch face
```

## Tested with

One setup only: Redmi Watch 5 Lite (firmware **5.2.154**), vivo X200T, and Gadgetbridge. Other watches and firmware versions may not work, and a bad face can restart the watch. Use it at your own risk.

## Install

1. **Connect the watch to [Gadgetbridge](https://gadgetbridge.org).** Pair it with Mi Fitness first, then follow [Gadgetbridge's guide to get your watch's auth key](https://gadgetbridge.org/basics/pairing/huami-xiaomi-server/). Enter the key with `0x` in front. Treat the key like a password: never post it or your Mi Fitness logs.
2. **Stop Mi Fitness.** Only one app can be connected to the watch at a time.
3. **Install the face.** Switch the watch to a built-in face, then install [`watchface/NavNight.bin`](watchface/NavNight.bin) with Gadgetbridge's file installer.
4. **Build and install the app** (below). Android may ask you to allow restricted settings for sideloaded apps.
5. **In the app,** tap *1. Allow notification access*, then *Watch face test: all arrows*. Nine turns should appear, one every 4 seconds.
6. **Start a route in Google Maps.** The face follows it.

If updates stop when the phone is locked, allow background use for this app and Gadgetbridge.

## Build the app

Needs JDK 17 or newer and the Android SDK (platform 35).

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

The APK is in `app/build/outputs/apk/debug/`.

## Build the watch face

Needs Docker, Python 3.11+ and Pillow (`pip install pillow`). The font path is for macOS; on Linux, change `FONT` in `make_face.py`.

```bash
watchface/build.sh
```

The script draws the images, downloads Mi Create's compiler and Xiaomi Watchface Toolkit, compiles the face, fixes the image format, and rebuilds the screens from the finished file so you can check them.

**Don't skip the fix.** The compiler reports "No Errors", but its own output disconnected the watch during install.

## Where things are

| File | What it does |
|---|---|
| `MapsListenerService.java` | Reads the Google Maps notification |
| `NavInstruction.java` | Turns its text into metres and a direction |
| `Direction.java` | Weather code for each turn |
| `WeatherFace.java` | Sends the fake weather to Gadgetbridge |
| `MusicScreen.java` | Also shows the turn as a "song" |
| `watchface/make_night_face.py` | Draws the face |
| `watchface/check_night_face.py` | Rebuilds the screens from a finished file |

`make_face.py` (plain arrows) and `make_ride_face.py` (Beeline style) are earlier designs. The final face reuses parts of them, and their weather numbers must stay in step with `Direction.java`.

## Limits

- One drawing per type of turn, not a live map. It doesn't show roundabout exits.
- The app reads English notification text. If Google changes it, or shows a turn only as a picture, the face shows **?**.
- The moving light is an effect. It doesn't show speed or distance.
- The watch's weather is wrong while you navigate.
- Keep voice directions on, and only look at the watch when it is safe.

## Privacy

The app has no internet permission. It reads only the Google Maps navigation notification, and sends the turn to Gadgetbridge and to notifications on your phone.

## Credits

- [Gadgetbridge](https://gadgetbridge.org), [Mi Create](https://github.com/ooflet/Mi-Create) and [Xiaomi Watchface Toolkit](https://github.com/small2cats/xiaomi-watchface-toolkit)
- 5 Lite research by [n35tef](https://github.com/n35tef/redmi-watch5lite-claude-faces) and [dppablito4-oss](https://github.com/dppablito4-oss/redmi_5_lite)
- Design inspired by the Beeline Moto II and two Dribbble concepts: [one](https://dribbble.com/shots/25741216-Apple-Watch-Navigation-Widget), [two](https://dribbble.com/shots/23156844-Navigation-Watch-App)
- Built with Claude Code

A personal project, not connected with Google, Xiaomi or Beeline. Licensed under [GPL-3.0](LICENSE). `TurnPictures.java` uses turn pictures from [Gadgetbridge](https://codeberg.org/Freeyourgadget/Gadgetbridge), so that file is under AGPL-3.0.
