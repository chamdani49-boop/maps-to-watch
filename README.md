# Maps to Watch

Google Maps turn directions on a **Redmi Watch 5 Lite**, so you can ride without mounting your phone. Pick one of 13 designs, and the app and the watch face match.

![All 13 designs, each on the phone and on the watch](screenshots/designs.png)

## How it works

The watch can't run third-party apps, but a custom watch face can show the weather. So the app sends the turn as fake weather: **temperature = distance to the turn** and **weather icon = turn direction**. The face draws them as an arrow and a distance.

```
Google Maps notification → this Android app → Gadgetbridge → custom watch face
```

## Features

- **Live directions** on the watch face, and on the phone in the same design
- **13 designs**, each with its own watch face, sent to Gadgetbridge from the app
- **Turn cards** that buzz at 1000, 500, 200 and 50 m. You choose which.
- **Arrival cards** with the time and distance left: at the start, at 5 km and at 1 km
- **Home and Office** buttons that start Google Maps in two-wheeler mode. Long-press one to change it.
- **Watch voice** (experiment, off by default): speaks directions through a Bluetooth call link. It doesn't work on every watch.

## The app

![Home screen, design picker, installing a face, and settings](screenshots/app.png)

The pictures are drawn by the app's own code on a computer, with made-up roads and times.

## Tested with

One setup only: Redmi Watch 5 Lite (firmware **5.2.154**), vivo X200T, and Gadgetbridge. Other watches and firmware versions may not work, and a bad face can restart the watch. Use it at your own risk.

## Install

1. **Connect the watch to [Gadgetbridge](https://gadgetbridge.org).** Pair it with Mi Fitness first, then follow [Gadgetbridge's guide to get your watch's auth key](https://gadgetbridge.org/basics/pairing/huami-xiaomi-server/). Enter the key with `0x` in front. Treat the key like a password: never post it or your Mi Fitness logs.
2. **Stop Mi Fitness.** Only one app can be connected to the watch at a time.
3. **Build and install the app** (below). Android may ask you to allow restricted settings for sideloaded apps. Open it and finish the setup it asks for.
4. **Choose a design.** Switch the watch to a built-in face first. Then tap *Designs*, pick one, tap *Install on watch*, and confirm in Gadgetbridge. The app and the faces share weather codes, so install the face again after an update. An old face shows 2.8 km as "28 metres".
5. **Test it:** *Settings*, *Tests and tools*, *Watch face test: all arrows*. Twelve screens should appear, one every 4 seconds, starting with **GO**, **1.9 km**, **900 metres** and **200 metres**.
6. **Start a route in Google Maps.** The face follows it.

If updates stop when the phone is locked, allow background use for this app and Gadgetbridge.

## Designs

There are 13: Cockpit, Glass cards, Night road, Road sign, Dot matrix, Neon sunset, Rally roadbook, Radar, Daylight, Truck art, Chronograph, Contour map and Arcade. Each one changes the app's screen and has its own watch face.

`app/src/main/assets/ui/designs.js` draws both, so they match. After changing a design, run `watchface/build_designs.sh` to make the faces again.

Night road, with every type of turn:

![Night road screens](watchface/NavNight-sheet.png)

**Only Night road has been tested on a real watch so far.** The files of the other 12 were checked on a computer. If you try one, start with a single face, and please open an issue to say how it went.

To change design later, pick it in the app and install its face again. Gadgetbridge doesn't let other apps switch between installed faces.

## Build the app

Needs JDK 17 or newer and the Android SDK (platform 35).

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

The APK is in `app/build/outputs/apk/debug/`.

## Build the watch faces

Needs Docker, Google Chrome, Python 3.11+ and Pillow (`pip install pillow`). The font path is for macOS; on Linux, change `FONT` in `make_face.py`.

```bash
watchface/build.sh          # Night road, and downloads the tools
watchface/build_designs.sh  # the other 12
```

The scripts draw the images, download Mi Create's compiler and Xiaomi Watchface Toolkit, compile the faces, fix the image format, and rebuild the screens from the finished file so you can check them.

**Don't skip the fix.** The compiler reports "No Errors", but its own output disconnected the watch during install.

## Where things are

| File | What it does |
|---|---|
| `assets/ui/designs.js` | Draws all 13 designs, for the phone and the watch |
| `assets/ui/app.js` | The app's screens |
| `AppBridge.java` | What those screens can ask the phone to do |
| `FaceFiles.java` | Hands a watch face to Gadgetbridge |
| `MapsListenerService.java` | Reads the Google Maps notification |
| `NavInstruction.java` | Turns its text into metres and a direction |
| `TurnPictures.java` | Recognises the turn picture when Maps sends only a road name |
| `TripInfo.java` | Reads the arrival time and distance left |
| `AlertPolicy.java`, `ArrivalPolicy.java` | Decide when to send a card |
| `Direction.java` | Weather codes for each turn |
| `FaceValue.java` | Chooses metres or km, and a straight or bent lane |
| `WeatherFace.java` | Sends the fake weather to Gadgetbridge |
| `MusicScreen.java` | Also shows the turn as a "song" |
| `watchface/make_night_face.py` | Draws the Night road face |
| `watchface/make_design_faces.py` | Turns the other designs into faces |
| `watchface/builder/set_id.py` | Gives the face its own ID, because the compiler ignores the project's |
| `watchface/check_night_face.py` | Rebuilds the screens from a finished file |

`make_face.py` (plain arrows) and `make_ride_face.py` (Beeline style) are earlier designs. Night road reuses parts of them, and the weather numbers in `make_face.py` and `make_night_face.py` must stay in step with `Direction.java`.

## Limits

- One drawing per type of turn, not a live map. It doesn't show roundabout exits.
- On Night road, the lane bends for a left or right turn only in the last 300 m. The faces can't show bends in the road that Google doesn't announce.
- The longest distance it can show is 9.9 km.
- The face can't show road names. They appear on notification cards instead.
- The app reads English notification text and known turn pictures. If Google changes them, the face may show **?**.
- Moving parts, such as Night road's light, are effects. They don't show speed or distance.
- Arrival times are tested only with sample text so far, not on a real ride.
- The watch's weather is wrong while you navigate.
- Keep voice directions on, and only look at the watch when it is safe.

## Privacy

The app has no internet permission. It reads only the Google Maps navigation notification, and sends the turn to Gadgetbridge and to notifications on your phone. Home and Office stay on the phone until you tap one, which opens it in Google Maps.

## Credits

- [Gadgetbridge](https://gadgetbridge.org), [Mi Create](https://github.com/ooflet/Mi-Create) and [Xiaomi Watchface Toolkit](https://github.com/small2cats/xiaomi-watchface-toolkit)
- 5 Lite research by [n35tef](https://github.com/n35tef/redmi-watch5lite-claude-faces) and [dppablito4-oss](https://github.com/dppablito4-oss/redmi_5_lite)
- Design inspired by the Beeline Moto II and two Dribbble concepts: [one](https://dribbble.com/shots/25741216-Apple-Watch-Navigation-Widget), [two](https://dribbble.com/shots/23156844-Navigation-Watch-App)
- Fonts from Google Fonts, under the [SIL Open Font License](app/src/main/assets/ui/fonts/OFL.txt)
- Built with Claude Code

A personal project, not connected with Google, Xiaomi or Beeline. Licensed under [GPL-3.0](LICENSE). `TurnPictures.java` uses turn pictures from [Gadgetbridge](https://codeberg.org/Freeyourgadget/Gadgetbridge), so that file is under AGPL-3.0.
