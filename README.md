# Sign Learn: Bridging Communication Gaps

Sign Learn is a native Android app for learning the basics of **Indian Sign Language (ISL)**. It teaches numbers, the alphabet, everyday signs and short sentences with clear photos and looping video clips, then checks what you have learned with a quiz for each level. Everything works offline, and accounts and progress stay on the device.

Built with **Java and XML** only (no Kotlin, no Jetpack Compose). Package: `com.omwaghmare.signlearn`.

## Features

### Four learning sections

| Level | Lessons | How each sign is shown |
|---|---|---|
| 1 · Numbers 1–10 | 10 | A sign photo plus 2–3 numbered hand-position steps |
| 2 · Alphabet A–Z | 26 | One sign photo per letter |
| 3 · Basic signs | 27 | A looping video clip, grouped as *Thinking & learning*, *Feelings* and *Everyday ideas* |
| 4 · Basic sentences | 8 | A looping video clip of an everyday sentence |

That is 71 lessons in total. Videos play muted on a loop, with a 0.5× slow-motion button. Lesson lists show a thumbnail of each sign, and each lesson screen follows Title → sign → one-line tip → Previous / Complete / Next.

### Quizzes and progress

- Mark every lesson in a level complete to unlock that level's quiz.
- Each quiz question shows a sign and four answer options. Sentence quizzes hide the printed caption, so the video never gives the answer away.
- Scores are saved, and the Progress screen shows lessons completed per level and your quiz history.

### Accounts and privacy

- Local accounts with first name, last name, username and password.
- Passwords are never stored. Each one is hashed with **PBKDF2-HMAC-SHA256** (120,000 iterations, 256-bit key, random per-user salt).
- All data lives in an on-device **SQLite** database (`signlearn.db`, schema version 2):
  - `users`: names, username, salt and password hash
  - `progress`: completed lessons per user
  - `quiz_attempts` and `quiz_scores`: quiz results per level
- The app requests no internet permission; nothing leaves the device.

## Build and run

**Requirements:** Android Studio (recent), JDK 17 or newer, Android SDK Platform 34. The app runs on Android 8.0 (API 26) and above.

### Android Studio

1. Clone the repository:
   ```
   git clone https://github.com/OmWaghmare31/SignLearn-Android-App.git
   ```
2. Open the folder in Android Studio and let Gradle sync finish. Android Studio creates `local.properties` with your SDK path.
3. Pick an emulator or a connected Android device and run the **app** configuration.

### Command line

Windows:
```
gradlew.bat test assembleDebug
```

macOS / Linux:
```
./gradlew test assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Copy it to a phone and open it to install (allow installs from unknown sources when asked).

## Project structure

```
app/src/main/
├── java/com/omwaghmare/signlearn/
│   ├── MainActivity.java        Screens, navigation and data binding
│   ├── data/                    LessonCatalog, QuizEngine, SignDb (SQLite), Lesson, VideoClip
│   ├── ui/                      LessonVideoView, LessonArtworkView, AspectRatioFrameLayout, LevelStyle
│   └── util/AuthUtil.java       PBKDF2 hashing and input validation
├── res/                         XML layouts, Material 3 theme, colours, vector logo and icons
└── assets/
    ├── signs/isl/               Number, letter and thumbnail photos (+ ASSET_MAP.md)
    └── videos/                  Basic signs and Basic sentences clips (+ README.md)
app/src/test/                    Unit tests (lessons, quizzes, password hashing)
```

[ASSET_MAP.md](app/src/main/assets/signs/isl/ASSET_MAP.md) and [videos/README.md](app/src/main/assets/videos/README.md) describe every photo and video and how it was prepared.

## Design

Material Components 3 with a midnight slate (#1E293B), indigo (#4F46E5) and coral (#E05A47) palette on light #F8FAFC / white surfaces, rounded cards and subtle elevation. The app logo (`res/drawable/ic_app_logo.xml`) is a stylized open hand with coral motion arcs on an indigo badge, also used for the adaptive launcher icon.

## Tests

Local unit tests check registration validation, salted password hashing, quiz option uniqueness and scoring, answer matching, that every lesson's photo or video is bundled, that quiz clues never reveal the answer, and that sentence quizzes hide the caption.

## A note on signs

Signs can vary by region and context. Check signs against the [ISLRTC Indian Sign Language Dictionary](https://divyangjan.depwd.gov.in/islrtc/) or with a fluent signer. The app does not link to or bundle ISLRTC content.

## Credits

**Made by Om Waghmare**: design and development.

Sign photos and video clips were prepared and cropped for Sign Learn from ISL reference material supplied for the project. Built with the Android SDK, Java, XML, Material Components and SQLite.
