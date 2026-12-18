# Okaun Flips

A coin-flip tracker for an **Okaun, Eye of Chaos / Zndrsplt, Eye of Wisdom** Commander deck, for Android. Heads is always a win. No ads, no tracking, no permissions at all, and no network access. Everything is saved and calculated on the phone.

**App design by Sheep627.** Sheep627 designed the concept, the rules and the screens. Unofficial fan tool, not affiliated with Wizards of the Coast.

<img src="docs/home-playing.png" alt="Home screen: Okaun 24/32 with +/- buttons for base power and toughness" width="240"> <img src="docs/home-game.png" alt="Game stats: flips, heads, heads rate and the chance of doing this well" width="240"> <img src="docs/streak-manual-choice.png" alt="Manual flip streak with Krark's Thumb: heads and tails, choose continue or stop" width="240"> <img src="docs/flipn-choose.png" alt="Flip 3 with Krark's Thumb: pick win or loss on the heads + tails flip" width="240">

<sub>Rendered off-device by the tests, with scripted coins.</sub>

## What it does

- **Krark's Thumb toggle** on every flip screen. With it on, every flip is two coins and you keep the one you want. Either way, one resolved result counts as **one flip**.
- **Flip streak, auto**: flips until the first loss. With the thumb a flip is a win if either coin is heads, so the streak only ends on tails + tails. Every flip's coins are shown.
- **Streak chance**: during a streak the app shows the chance of winning that many in a row, e.g. "Chance of 4 wins in a row: 6.3% (1 in 16)". A plain flip wins 1/2 of the time and a Krark's Thumb flip 3/4, so the chance multiplies 1/2 or 3/4 per win.
- **Flip streak, manual**: one flip per tap. Without the thumb, tails ends the streak. With the thumb you see both coins and only get the choices the coins allow: H+H can only **continue** (win), T+T can only **stop** (loss), H+T offers both.
- **Flip coins**: flip 1 to 5 at once. With the thumb, any flip that lands heads + tails lets you choose win or loss before it's recorded.
- **Okaun's power/toughness**: base (default 4/4) × 2 for every flip won this turn. Base power and toughness each have − / + buttons, or tap the number to type it. The doublings − / + change the count without touching the stats. It resets to base on **New turn**.
- **Turn stats**: flips, wins and win rate for this turn. **Edit** corrects this turn's flips and wins; Okaun updates right away.
- **Game stats**: every coin flipped this game, how many landed heads, the heads rate, and the chance of doing at least that well (see below). With Krark's Thumb both coins count.
- **Undo** takes back the last action: one flip, a whole auto streak or batch, a correction, or **New turn** (which brings back that turn, its streak and its Okaun doublings).
- **New game** saves the game to **History** (date, flips, wins, win %, luck percentile, each turn). Games can be deleted one at a time.
- The game in progress is saved after every change, so closing the app (or the phone killing it) loses nothing, including an unanswered thumb choice.
- Big buttons at the bottom for one-handed use, a quick flip animation (tap to skip; off if the phone's animations are off), and haptic feedback.

## About the game's "this lucky" number

It is the chance of flipping at least as many heads as you did, with the same number of fair coins, shown as a percentage to at least one decimal. 9 heads from 15 coins shows 30.4%: about 3 in 10 games would do that well or better. Small numbers mean you've been lucky; 100.0% means no heads at all. Each Krark's Thumb flip counts as two coins, whichever one you kept. It is exact (not an approximation) up to 1,000 coins.

Game stats count what the coins actually showed, so a turn **Edit** changes the turn's flips and wins (and Okaun) but not the game's coins and heads. Games saved by version 1.0 didn't record heads for thumb flips; those show "—".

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
