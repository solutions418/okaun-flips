# Okaun Flips

A coin-flip tracker for an **Okaun, Eye of Chaos / Zndrsplt, Eye of Wisdom** Commander deck, for Android. Heads is always a win. No ads, no tracking, no permissions at all, and no network access. Everything is saved and calculated on the phone.

**App design by Sheep627.** Sheep627 designed the concept, the rules and the screens. Unofficial fan tool, not affiliated with Wizards of the Coast.

<img src="docs/home-playing.png" alt="Home screen: Okaun 24/32, Krark's Thumb toggle, turn and game stats" width="240"> <img src="docs/streak-manual-choice.png" alt="Manual flip streak with Krark's Thumb: heads and tails, choose continue or stop" width="240"> <img src="docs/flipn-choose.png" alt="Flip 3 with Krark's Thumb: pick win or loss on the heads + tails flip" width="240">

<sub>Rendered off-device by the tests, with scripted coins.</sub>

## What it does

- **Krark's Thumb toggle** on every flip screen. With it on, every flip is two coins and you keep the one you want. Either way, one resolved result counts as **one flip**.
- **Flip streak, auto**: flips until the first loss. With the thumb a flip is a win if either coin is heads, so the streak only ends on tails + tails. Every flip's coins are shown.
- **Flip streak, manual**: one flip per tap. Without the thumb, tails ends the streak. With the thumb you see both coins and only get the choices the coins allow: H+H can only **continue** (win), T+T can only **stop** (loss), H+T offers both.
- **Flip coins**: flip 1 to 5 at once. With the thumb, any flip that lands heads + tails lets you choose win or loss before it's recorded.
- **Okaun's power/toughness**: base (default 4/4, editable) × 2 for every flip won this turn. The − / + buttons change the number of doublings without touching the stats. It resets to base on **New turn**.
- **Turn and game stats**: flips, wins, win rate, and a **luck percentile**. Turn stats roll into the game, never counted twice. **Edit** corrects this turn's flips and wins; the game totals and Okaun update right away.
- **Undo** takes back the last action: one flip, a whole auto streak or batch, or a correction.
- **New game** saves the game to **History** (date, flips, wins, win %, luck percentile, each turn). Games can be deleted one at a time.
- The game in progress is saved after every change, so closing the app (or the phone killing it) loses nothing, including an unanswered thumb choice.
- Big buttons at the bottom for one-handed use, a quick flip animation (tap to skip; off if the phone's animations are off), and haptic feedback.

## About the luck percentile

It answers "how lucky was that?": the share of players making exactly the same flips who would have won fewer. A plain flip is won half the time and a Krark's Thumb flip three quarters of the time (you lose only on tails + tails), so 3 wins from 4 thumb flips is average, while 3 from 4 plain flips is lucky. 50th is exactly average. It counts flips as recorded, so if you choose to keep tails on a heads + tails flip, that counts as a loss.

The coin uses the system's cryptographic random source (`SecureRandom`), a fair 50/50.

## Install

1. On your phone, open the [latest release](https://github.com/solutions418/okaun-flips/releases/latest) and download `okaun-flips-*.apk`.
2. Open the downloaded file. Android will ask you to allow your browser (or Files app) to install unknown apps. Allow it for that app, then go back and tap **Install**.
3. If Google Play Protect warns that it doesn't recognise the app, choose **Install anyway**. It only says this because the app isn't from the Play Store.

Requires Android 8.0 or newer.

## Build from source

Needs JDK 17+ and the Android SDK (platform 36).

```
./gradlew testDebugUnitTest lintRelease assembleRelease
```

The APK is written to `app/build/outputs/apk/release/`. All the game rules (flips, streaks, thumb choices, stats, corrections, undo, Okaun's P/T, luck, history) are plain Java with no Android code, and are unit-tested on the JVM. Robolectric tests also drive the real screens with scripted coins and write PNGs to `app/build/screenshots/`.

Release signing is read from `~/.android-keys/okaun-flips.properties` (keys `storeFile`, `storePassword`, `keyAlias`, `keyPassword`). Without that file the release APK is unsigned.

## License

GNU General Public License v3.0 or later. See [LICENSE](LICENSE).
