<img src="screenshots/icon-512.png" width="96" alt="">

# I Ching

The I Ching, the Classic of Changes: a hexagram for the day, casts with your own questions, and all 64 to read. For the [Mudita Kompakt](https://mudita.com/products/kompakt/) and other E Ink devices with Android 12 or later.

| | | | |
|---|---|---|---|
| ![Today's reading](screenshots/1-today.png) | ![Casting a line at a time](screenshots/2-cast.png) | ![A reading](screenshots/3-reading.png) | ![All the hexagrams](screenshots/4-hexagrams.png) |

## Features

- **Today:** one hexagram for the day, cast once and kept until midnight.
- **Cast:** ask a question if you like, then cast a line at a time or all at once.
- **Method:** three coins, or yarrow-stalk odds from Settings.
- **Changing lines:** marked, with the hexagram they turn into beside the first.
- **Journal:** every cast with its question and your note, saved to a file when you want.
- **All 64:** trigrams, judgment, image and all six lines.
- **Two languages:** the text in English or German.

Everything it does, in detail: [the guide](docs/GUIDE.md).

## Install

Download [ekikyo.apk](https://github.com/wanderwildwood/ekikyo/releases/latest/download/ekikyo.apk) and open it on the phone. For updates, use [InkWell](https://github.com/kongeskog/inkwell) or [Obtainium](https://github.com/ImranR98/Obtainium).

## Privacy

The app has no internet permission and asks you for no permissions. Your journal stays on the phone unless you export it. The full list is in the [privacy policy](PRIVACY.md).

## Building

```
./gradlew assembleRelease
```

Without a signing key of your own in `signing/`, the APK comes out unsigned.

## Credits and license

The English text is James Legge's translation, *The Yî King*, from *The Sacred Books of the East*, volume 16. The German is Richard Wilhelm's *I Ging: Das Buch der Wandlungen*. Both are in the public domain and given as written. The short names of the hexagrams were written for this app. Thanks to [baud-9600](https://github.com/baud-9600) for bringing in the German text ([#1](https://github.com/wanderwildwood/ekikyo/pull/1)).

[GPL-3.0-only](LICENSE), copyright wander wildwood. Questions and ideas: [Discord](https://discord.gg/UMW8yJg7dQ).
