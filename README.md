<p align="center">
  <img src="docs/images/banner.png" alt="Power Cut: one inverter, five people" width="100%">
</p>

<p align="center">
  <b>The light is gone. One small inverter, five people, and everyone wants something.</b><br>
  A small, original puzzle game for Android and iOS, built with Kotlin Multiplatform.
</p>

<p align="center">
  <img alt="Kotlin 2.4.21" src="https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white">
  <img alt="Compose Multiplatform 1.13.0" src="https://img.shields.io/badge/Compose%20Multiplatform-1.13.0-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white">
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white">
  <img alt="iOS 16+" src="https://img.shields.io/badge/iOS-16%2B-555555?style=flat-square&logo=apple&logoColor=white">
  <img alt="Works offline" src="https://img.shields.io/badge/Works-offline-9A7420?style=flat-square">
</p>

<p align="center">
  <a href="#watch-it">Watch it</a> ·
  <a href="#how-to-play">How to play</a> ·
  <a href="#screenshots">Screenshots</a> ·
  <a href="#run-it">Run it</a> ·
  <a href="#how-it-is-built">How it is built</a> ·
  <a href="#make-your-own-level">Make a level</a> ·
  <a href="#roadmap">Roadmap</a>
</p>

> [!NOTE]
> Power Cut is being tested on Android now and is not on Google Play yet. The iOS app shares the same code but has not been tested.

## Watch it

<p align="center">
  <a href="https://youtu.be/bfFIThRFUFc"><img src="docs/images/video.jpg" alt="Watch the one-minute Power Cut video on YouTube" width="720"></a>
</p>

<p align="center"><a href="https://youtu.be/bfFIThRFUFc">▶ Watch the one-minute video on YouTube</a></p>

## How to play

<table>
<tr>
<td width="36%"><img src="docs/images/gameplay.gif" alt="Turning rooms on and off until the light comes back"></td>
<td valign="top">

1. **See who wants what.** Papa has a match, Didi has an exam form, Chhotu has kulfi in the freezer.
2. **Tap rooms** to give them power. The inverter can only run so much at once.
3. **Wait 10 minutes**, then choose again, until the light is back.

**Watch two numbers.** *Load* is what runs right now. *Battery* is what you have left for the evening.

**Everyone is different**

| | Uses | Wants |
|---|---|---|
| **Papa** | 3 | The TV for his match |
| **Dadi** | 2 | Her fan, never off twice in a row |
| **Didi** | 1 | Wi-Fi until her form is sent |
| **Maa** | 1 | Light while she cooks |
| **Chhotu** | 4 | A cold freezer for a few turns |

**Then the guests come, and guests never forgive**

| | Uses | Wants |
|---|---|---|
| **Phupha ji** | 5 | The AC, without a break |
| **Bua ji** | 3 | Her mixer, which is loud |
| **Mama ji** | 1 | A charged phone, without a break |
| **Golu** | 1 | His cradle, and no noise at nap time |
| **DJ Bunty** | 4 | Speakers, without a break, and very loud |
| **Pandit ji** | 1 | His mic at the right moment |

</td>
</tr>
</table>

## Screenshots

<table>
<tr>
<td width="33%"><img src="docs/images/2_rooms.png" alt="Five rooms, some with power"></td>
<td width="33%"><img src="docs/images/4_who_wants_what.png" alt="What each person needs and when"></td>
<td width="33%"><img src="docs/images/3_light_back.png" alt="Light aa gayi, the whole house lit up"></td>
</tr>
<tr>
<td align="center">Share the power</td>
<td align="center">Who wants what</td>
<td align="center">Light aa gayi!</td>
</tr>
<tr>
<td width="33%"><img src="docs/images/5_angry.png" alt="A dark house and an angry family"></td>
<td width="33%"><img src="docs/images/6_map.png" alt="The levels of one chapter along a street"></td>
<td width="33%"><img src="docs/images/1_home.png" alt="The home screen"></td>
</tr>
<tr>
<td align="center">The house is angry</td>
<td align="center">Your street</td>
<td align="center">Home</td>
</tr>
</table>

## What is inside

- **30 levels in 3 chapters**, each with 3 bulbs to earn: the first cuts, the relatives, and wedding week
- **A story you play**: say hello to the family, watch the city go dark, then learn the game in the same house
- **One plot for each chapter**, with a secret that only its last level tells
- **Original music** for the menu, the game and the dark
- **Undo any turn**, as often as you like
- **Hints** that start with a clue and can go on to the exact best move
- **Works offline.** Signing in is optional and only backs up your levels
- **No ad you did not ask for.** Ads only play when you choose one for a hint or to go back 20 minutes
- **Labels for screen readers**, and it respects the phone's "remove animations" setting

## Run it

You need an Android Studio that supports Android Gradle plugin 9.3, and SDK platform 37.1.

```bash
git clone https://github.com/shyakdas/PowerCut.git
cd PowerCut
./gradlew :androidApp:installDebug
```

| I want to | Do this |
|---|---|
| Run on Android | Open the folder in Android Studio, choose `androidApp`, press Run |
| Run on iOS | Open `iosApp/iosApp.xcodeproj` in Xcode, choose your team under Signing, press Run |
| Run the tests | `./gradlew :core:jvmTest` |

The game needs no keys and no setup. Firebase, Play Games and ads stay off until you add your own accounts.
Those steps are in **[docs/RELEASE.md](docs/RELEASE.md)**.

## How it is built

One Kotlin codebase draws every screen on both phones. There are no picture files in the game: the people,
the rooms and the street are all drawn in code.

```mermaid
flowchart LR
    core["core<br/>rules, levels, solver, game flow"] --> shared["shared<br/>screens, art, voice, sound"]
    shared --> android["androidApp<br/>Firebase, Play Games, ads"]
    shared --> ios["iosApp<br/>small Swift shell"]
```

| Module | What it does |
|---|---|
| [`core`](core) | Pure Kotlin with no Android in it, so all 38 tests run on the JVM without a phone |
| [`shared`](shared) | Compose Multiplatform screens, drawings, fonts, voice, music and sound effects |
| [`androidApp`](androidApp) | The Android app, plus online saving and the optional ads |
| [`iosApp`](iosApp) | The Swift app that opens the shared screens |

**Three ideas worth a look**

- **A planner that knows the best evening.** [`Planner.kt`](core/src/commonMain/kotlin/com/shyakdas/powercut/core/Planner.kt) finds the cheapest plan from any point in the game. The hint uses it, and it knows when it is already too late.
- **Levels that prove themselves.** The tests solve all 30 levels and check that three bulbs can really be earned.
- **A whole game in one test.** [`GameTest.kt`](core/src/commonTest/kotlin/com/shyakdas/powercut/core/GameTest.kt) plays from the first launch to the end of level 30.

## Make your own level

A level is a few lines in [`Levels.kt`](core/src/commonMain/kotlin/com/shyakdas/powercut/core/Levels.kt):

```kotlin
Level(
    id = "launch_002",
    number = 2,
    title = "The exam form",
    tip = "Dadi can manage one turn without her fan, but not two.",
    hint = "You can save battery here. Dadi needs the fan only once.",
    turns = 3,
    limit = 3,
    battery = 7,
    best = 4,
    needs = linkedMapOf(
        Room.FAN to Need.NeverOffTwice,
        Room.WIFI to Need.Window(0..1),
    ),
)
```

Change it, then run `./gradlew :core:jvmTest`. If a level cannot be won, or `best` is not really the least battery, the test tells you.
A new level also needs its two plan counts in `LevelsTest` and a story line in `Words.beats`. The map makes room for it by itself.

## Roadmap

- [x] 30 levels, story, hints and saved progress
- [ ] Test on real phones and release on Google Play
- [x] The relatives and Wedding week, two chapters with guests
- [ ] A Diwali chapter
- [ ] A daily puzzle
- [ ] Online saving on iOS
- [ ] Hindi and Bengali

## Credits

- Font: [Baloo 2](https://fonts.google.com/specimen/Baloo+2), under the SIL Open Font License ([copy](FONT_LICENSE.txt))
- Music: original, made for this game in code
- Voice: made with [Kokoro](https://github.com/hexgrad/kokoro), an open text-to-speech model

Made by [shyakdas](https://shyakdas.github.io), who also made **[Gully Fielding](https://github.com/shyakdas/GullyFielding)**, night cricket for your brain.
