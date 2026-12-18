# CookEase

CookEase is a Kotlin Android app that helps you find Malaysian recipes using ingredients you already have. Take a photo, choose one from your gallery, or type ingredient names in English or Malay. CookEase ranks recipes by how many of your selected ingredients they use.

## From ingredients to dinner

| Home | Scan or enter ingredients | Ranked matches | Recipe checklist |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/cookease-home.png" alt="CookEase home with ingredient scanner, categories and popular recipes" width="210"> | <img src="screenshots/cookease-scanner.png" alt="Scanner with egg and garlic selected and options for camera and gallery" width="210"> | <img src="screenshots/cookease-matches.png" alt="Nasi Goreng Kampung ranks first among recipes matching both ingredients" width="210"> | <img src="screenshots/cookease-recipe.png" alt="Nasi Goreng Kampung with a 20-minute cooking time and eight ingredients to check off" width="210"> |

**Try this example.** Open **Scan ingredients**, enter `telur` and `garlic`, then tap **Find recipes**. CookEase recognises `telur` as egg and matches garlic with `bawang putih`. Nasi Goreng Kampung appears first. **2 of 2** means the recipe uses both selected items. Open the checklist to see the other ingredients you need.

## Features

- **On-device scanning.** Detect several ingredients in one photo, review the highlighted items, remove incorrect suggestions and add anything the scanner missed.
- **Bilingual matching.** Search with common English and Malay ingredient names. Recipes with partial matches appear below stronger matches.
- **Recipe browsing.** Explore 37 bundled recipes by category or search by title. Check off ingredients and switch to numbered cooking steps without losing your progress.
- **Personal profiles.** Register or sign in with email and password, then save a display name across devices.

## How scanning works

CookEase runs [Smart Fridge YOLO11n](https://huggingface.co/BeimingJingli/smart-fridge-yolo11n) through ONNX Runtime and [EfficientDet-Lite0](https://ai.google.dev/edge/mediapipe/solutions/vision/object_detector) through TensorFlow Lite. The first model covers 30 food categories. The second helps detect apples, bananas, oranges, broccoli and carrots.

For a close-up of **garlic, egg or cili padi**, turn on **Single item mode** before taking or selecting a photo. This uses the original three-class TensorFlow Lite model. For other foods, leave it off. Separate ingredients in good light and review suggestions before searching. Some local ingredients, including pandan and onion, require manual entry.

Photo analysis runs locally and has no per-scan API fee. Room stores recipe text on the device. Firebase sign-in, Firestore profile sync and uncached recipe photos require an internet connection.

## Run locally

1. Open the project root in Android Studio. Use JDK 17 and install Android SDK Platform 35. The app supports Android 5.1 (API 22) and later.
2. Register an Android app in your Firebase project with the package name `com.practice.recipesapp`. Place your own `google-services.json` in `app/` and keep it out of version control.
3. Enable **Email/Password** in Firebase Authentication. For profile sync, create a Cloud Firestore database and review the owner-only rules in `firestore.rules` before publishing them to your project.
4. Sync Gradle, select the `app` configuration and run it on a device or emulator. Use **Gallery** to try a saved photo if the emulator has no camera input.

### Build and test

From PowerShell in the project root, run

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```

On macOS or Linux, use `./gradlew assembleDebug testDebugUnitTest`. To run the Android instrumentation suite, connect a test device or start an emulator and run `connectedDebugAndroidTest` through Gradle. Photo-based detector checks skip when their local test images are absent.

## Project notes

I built CookEase as my final-year project. It began as an Android tutorial project and grew into an ingredient-first recipe app with local storage, on-device recognition and Firebase accounts.

The bundled Smart Fridge model is distributed by its author under [AGPL-3.0](https://www.gnu.org/licenses/agpl-3.0.html). Review the [model licence and attribution](https://huggingface.co/BeimingJingli/smart-fridge-yolo11n#license) before redistributing the app. See `SCANNER.md` for model sources, checksums and testing notes.
