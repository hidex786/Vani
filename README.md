# Vaani Teacher

A Hindi and English text-to-speech teacher for Android 8+ with a 3D anime avatar and quizzes.
Kotlin, Jetpack Compose, MVVM, Room. Speech is offline, through the phone's TextToSpeech engine.

## Get the APK

Open **Actions → Build APK**, pick the latest run and download `VaaniTeacher-debug-apk`.

Locally (JDK 17, Android SDK 35, Node 22):

    (cd avatar-web && npm install && npm run build)
    ./gradlew :engine:test :app:assembleDebug

On the phone, install Hindi and English (India) voice data in the text-to-speech settings.

## Status

- The text engine (`engine/`) is covered by unit tests, including Hindi 0-100 and a 10 MB file.
- The app builds in GitHub Actions. **Nothing has been run on a phone or emulator**, so speech,
  background playback, the screens and the avatar are untested.

## Layout

| Path | Contents |
|---|---|
| `engine/src/main/resources/lang/` | Editable `hi.json`, `en.json`, `hinglish.json` |
| `engine/src/main/kotlin/` | Text to segments, numbers, tables, quiz, paging |
| `app/.../speech/` | `VoiceProvider` (replaceable), Android voice, player, background service |
| `app/.../data/` | Room database, document storage, settings |
| `app/.../ui/` | ViewModel, screens, avatar host |
| `avatar-web/` | three.js + three-vrm script that draws and animates the avatar |

In the JSON files, `symbols`, `abbreviations`, `exceptions`, the Hinglish words and the names of
vowel signs drive the engine. The other `chars` entries (letters, digraphs, silent letters) are a
reference list: the engine leaves their pronunciation to the phone's voice.

## Cloud neural voice

No cloud service is connected. Implement `VoiceProvider` and create it in `Player`.
Take API keys from the user at run time. Never commit them.

## Known limitations

- **Voice quality** (grammar, stress, intonation, breathing) is the phone voice's own. The app adds
  pauses and changes rate, pitch and volume; it cannot make a basic voice sound human.
- **Emotion** in speech is only rate, pitch and volume.
- **Language switching** uses one utterance per language run. Some voices leave an audible gap.
- **Pauses** come on top of any silence the voice puts at the ends of utterances.
- **Word highlighting** needs a voice that reports word positions; otherwise a phrase is highlighted.
- **Avatar:** the model is pixiv's sample character, not a custom-designed teacher. Gestures are
  simple and hand-written. Lip-sync is estimated from spelling, not from audio. You can load your
  own `.vrm` in Settings.
- **Grammar suggestions** are a few simple rules.
- **Hinglish** detection uses a short word list; add more in Library.
- **Headings, years, ranges, Roman numerals and Hindi ordinal agreement** are guessed from context
  and can be wrong.
- **Long files** have no set limit, but they are copied into the app, so they need free storage.
  Texts over 50,000 characters cannot be edited in the app.
- **Audio export** is WAV; texts over 30,000 characters export only the part on screen.
- **Quiz answers** are hidden in the reading view and never spoken early, but **Edit** shows the
  full text of a lesson, answers included.
- **Dictation** scores typed text. Nothing records or scores your speech.
- **Multiple files** play one after another only until the app is closed.
