# Power Cut

A puzzle about one small inverter and a family of five. You choose which rooms get power every 10 minutes,
and try to keep everyone happy until the light is back.
Kotlin Multiplatform with Compose Multiplatform. Android first, iOS from the same code.

## Run it

- **Android:** open this folder in Android Studio, let it sync, choose `androidApp`, press Run.
  From a terminal: `./gradlew :androidApp:installDebug`
- **iOS:** open `iosApp/iosApp.xcodeproj` in Xcode, choose your team under Signing, press Run.
- **Tests:** `./gradlew :core:jvmTest`

You need an Android Studio that supports Android Gradle plugin 9.3, and SDK platform 37.
All versions are in `gradle/libs.versions.toml`.

The game is complete with no setup at all. Everything below is optional until release.

## Where things are

| Folder | What is inside |
|---|---|
| `core` | Rules, the 10 levels, the solver, the game flow and all its tests. Plain Kotlin, no Android |
| `shared` | Every screen, the drawings, fonts, voice and sound effects |
| `androidApp` | The Android app, Firebase, Play Games and the reward ads |
| `iosApp` | The small Swift app that opens the shared screens |
| `firebase` | Firestore security rules |

To change or add a level, edit `Levels.kt`, then run the tests. They solve every level, prove that it can be won,
and check that `best` really is the least battery possible. A new level also needs its two plan counts in `LevelsTest`.
The map makes room for it by itself.

All text is in `Words.kt`, `Levels.kt` and the screens.

## Turn on Firebase ("send love" and saving)

1. Create a Firebase project just for this game (Gully Fielding uses the same collection names) and add an Android app with the package `com.shyakdas.powercut`.
   Add the SHA-1 of your debug key, your upload key and the Play app signing key.
2. Put `google-services.json` in `androidApp/`. The build notices it by itself.
3. Authentication: turn on **Anonymous** and **Play Games**.
4. Create a Firestore database and publish `firebase/firestore.rules`.

Hearts are in the `loves` collection, one document per player. The number of documents is your love count.

## Turn on Play Games sign-in

1. Play Console > Play Games services > Configuration. Link the same Google Cloud project as Firebase.
2. Add a **Game server** credential (the web client) and an **Android** credential.
3. Paste the web client id and secret into the Play Games provider in Firebase Authentication.
4. Set `powercut.playGames.projectId` in `gradle.properties` to the project id from step 1.
5. Add yourself as a tester while it is not published.

Until both parts are set, the "Save progress" buttons stay hidden.

## Before release

- `applicationId` can never change after the first upload. Check that you like `com.shyakdas.powercut`.
- **Ads:** put your AdMob ids in `gradle.properties` and set up a privacy message in AdMob.
  With the test ids, release builds give the move hint and the rewind for free.
- **Age group:** the game has cartoon people, one of them a child. If you choose an audience that includes under 13s in Play Console,
  Google's Families policy applies, and the ad requests must then be marked as child-directed.
- **Privacy policy and Data safety form:** needed once Firebase or ads are on. Also offer a way to delete saved data.
- **Signing:** create `keystore.properties` in this folder (git ignores it) with
  `storeFile`, `storePassword`, `keyAlias` and `keyPassword`, then run `./gradlew :androidApp:bundleRelease`.

## Not in this version

- iOS has no online saving, love delivery or ads yet. It uses the offline defaults in `Services.kt`.
- No music, no daily puzzle, and English only.
- Levels ship inside the app. New ones come with an app update.
- No "remove ads" purchase, because the only ads are ones the player chooses to watch.

Font: Baloo 2, SIL Open Font License, see `FONT_LICENSE.txt`.
