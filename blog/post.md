That's my bike. That's my watch. And that little glowing road is Google Maps, except my watch has no idea.

**It thinks it's showing the weather.**

![My Redmi Watch 5 Lite strapped to my motorbike's handlebar, showing the navigation screen](https://raw.githubusercontent.com/gmpravin/maps-to-watch/main/blog/images/0-on-the-bike.jpg)

## It started with a camera I didn't want to kill

You know the usual setup: phone on the handlebar, Maps open, go.

The problem is vibration. [Apple even has a page about it](https://support.apple.com/en-us/102175): strong motorcycle vibrations can damage a phone's camera. I like my camera. I also like not getting lost.

So I decided to build my own navigation screen and keep the phone in my pocket. The plan was a Waveshare ESP32 display, some wiring and a few weekends.

Then I looked at my wrist.

Bright screen. Battery. Bluetooth. Strap included. I was *wearing* the hardware I was about to build.

## One small problem

My Redmi Watch 5 Lite doesn't have Google Maps, and I couldn't find any way to put my own app on it.

Fine. If I couldn't get in through the front door, I'd look for a window. I teamed up with Claude Code and we started trying things.

## Window #1: pretend to be a song 🎵

The watch shows whatever song is playing. So I wrote a small Android app that "plays" a song called **→ 200 m** by the artist **Turn right onto MG Road**.

It worked! I had directions on my watch!

It also looked exactly like a music player. Nobody has ever felt cool following a music player through traffic.

## Window #2: pretend to be the weather 🌦️

I could make my own watch face. But a watch face only shows things the watch already knows: time, battery, heart rate, weather...

Wait. **Weather.**

Weather is a number and a picture. Directions are... a number and a picture.

- Temperature → metres to the next turn
- Weather icon → which way to turn

So when my turn is 200 metres away, my app tells the watch it's 200 degrees outside. And heavy rain? That means turn right.

Here's the heart of the trick:

```java
new JSONObject()
    .put("currentTemp", meters + 273)        // "It's 200° today!"
    .put("currentConditionCode", turnCode);  // 502 = heavy rain = turn right
```

The `+ 273` is there because the weather is sent in Kelvin. Yes, my motorbike navigation runs on Kelvin.

The whole journey looks like this:

```
Google Maps notification → my app → Gadgetbridge → watch face
```

[Gadgetbridge](https://gadgetbridge.org) is a brilliant open-source app that talks to the watch in place of the official one. It accepts weather from other apps, and it never asks why it's 200 degrees.

## "No Errors" (there were errors)

Next, I needed a watch face that draws arrows instead of clouds. I built one, and the compiler said:

```
------------- No Errors -------------
```

I installed it. The watch disconnected.

I tried again. *Connecting...* Again. *Connecting...*

So I tried a face that worked for other people. *Connecting...*

That was the clue: maybe it wasn't only my design. It turned out that the compiler saves images in a way my watch's firmware can't read properly. Someone had already worked this out and shared [a tool that fixes it](https://github.com/small2cats/xiaomi-watchface-toolkit). Thank you, stranger on the internet.

I ran the fix and installed it again. Around 2 in the morning, this showed up on my wrist:

![The first working arrow face](https://raw.githubusercontent.com/gmpravin/maps-to-watch/main/blog/images/3-first-arrow-face.png)

One green arrow. I was far too happy about it.

## Then I got picky

A sensible person would have gone to bed. I started redesigning it.

I wanted something that felt like riding at night: a dark road and a glowing lane that bends where you need to turn. Two lovely Dribbble concepts ([this one](https://dribbble.com/shots/25741216-Apple-Watch-Navigation-Widget) and [this one](https://dribbble.com/shots/23156844-Navigation-Watch-App)) pointed the way.

![The final design, with a light moving up the lane](https://raw.githubusercontent.com/gmpravin/maps-to-watch/main/blog/images/2-moving-preview.gif)

That moving light is another small lie. It's just ten pictures, and the last digit of the seconds picks which one you see.

## The mystery of the 525 KB road

My beautiful new face was 525 KB, much bigger than any face I knew had worked on this watch. So we opened the file to see what was eating the space.

The watch has 34 weather icons. I only needed 9 of them. The other 25 each had their own full copy of **the same empty road**.

Twenty-five identical roads, taking up more than half the file, for weather I never use.

Now the road is stored once, and each turn only paints over a small strip. **525 KB became 120 KB**, and it looks just as good.

![All ten navigation screens](https://raw.githubusercontent.com/gmpravin/maps-to-watch/main/blog/images/1-all-screens.png)

## Back to the bike

I strapped the watch to the handlebar and started a route, with my phone safely off the mount.

It isn't perfect:

- It's a drawing of each turn, not a live map.
- It can't tell you which roundabout exit to take.
- If Maps doesn't describe the turn in words, I get a big honest **?**
- My watch's real weather is completely useless while I ride.

I still keep voice directions on, and I only glance at the screen when it's safe. But it's mine, and it cost me nothing extra.

## What stayed with me

**Look at what you already own.** I nearly spent weeks building a screen I was already wearing.

**A closed door isn't the end.** The watch wouldn't take my app, but it happily took my "weather".

**You can build things that used to feel out of reach.** Claude wrote much of the code. I brought the itch, the stubbornness and the motorbike.

## Want to try it?

The code, the watch face and the setup steps are all on GitHub: **[gmpravin/maps-to-watch](https://github.com/gmpravin/maps-to-watch)**

If you want every technical detail, there's a [full step-by-step guide](https://github.com/gmpravin/maps-to-watch/blob/main/blog/full-guide.md) too. I've only tested it on a Redmi Watch 5 Lite with firmware 5.2.154, so be careful with anything else.

Huge thanks to the people behind [Gadgetbridge](https://gadgetbridge.org), [Mi Create](https://github.com/ooflet/Mi-Create) and [Xiaomi Watchface Toolkit](https://github.com/small2cats/xiaomi-watchface-toolkit), and to [n35tef](https://github.com/n35tef/redmi-watch5lite-claude-faces) and [dppablito4-oss](https://github.com/dppablito4-oss/redmi_5_lite) for sharing what they learned about this watch.

*This is a personal project, not connected with Google, Xiaomi, Beeline or Yamaha.*

**Now look around your room. What do you own that could be tricked into doing something better?** Tell me in the comments. 👇
