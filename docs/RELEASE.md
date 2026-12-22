# Release setup

The game runs with none of this. These steps turn on online saving, "send love" and ads, and get it ready for Google Play.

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

Until Firebase is added, **debug** builds show the sign-in buttons but a tap only moves on to the next screen and saves nothing online.
**Release** builds hide them, so real players never see a button that does nothing.
With Firebase but no Play Games project id, the buttons are hidden in both.

## Before release

- `applicationId` can never change after the first upload. Check that you like `com.shyakdas.powercut`.
- **Ads:** put your AdMob ids in `gradle.properties` and set up a privacy message in AdMob.
  With the test ids, release builds give the move hint and the rewind for free.
- **Age group:** the game has cartoon people, one of them a child. If you choose an audience that includes under 13s in Play Console,
  Google's Families policy applies, and the ad requests must then be marked as child-directed.
- **Privacy policy and Data safety form:** needed once Firebase or ads are on. Also offer a way to delete saved data.
- **Signing:** create `keystore.properties` in the project folder (git ignores it) with
  `storeFile`, `storePassword`, `keyAlias` and `keyPassword`, then run `./gradlew :androidApp:bundleRelease`.

## Not in this version

- iOS has no online saving, love delivery or ads yet. It uses the offline defaults in `Services.kt`.
- No daily puzzle, and English only.
- Levels ship inside the app. New ones come with an app update.
- No "remove ads" purchase, because the only ads are ones the player chooses to watch.
