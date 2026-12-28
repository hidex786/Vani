# Vaani Teacher

A Hindi and English text-to-speech teacher for Android 8+. Kotlin, Jetpack Compose, MVVM, Room.
Speech is offline, through the phone's TextToSpeech engine.

## Status

- The text engine (`engine/`) is covered by unit tests, which pass.
- The Android app (`app/`) has **not yet been compiled or run**. The first GitHub Actions run is its first build.
- Nothing has been tested on a real phone.

## Get the APK

Push to GitHub, open **Actions → Build APK**, and download the `VaaniTeacher-debug-apk` artifact.
Locally: `./gradlew :engine:test :app:assembleDebug` (JDK 17 and Android SDK 35).

On the phone, install Hindi and English (India) voice data in the text-to-speech settings.

## Layout

| Path | Contents |
|---|---|
| `engine/src/main/resources/lang/` | Editable `hi.json`, `en.json`, `hinglish.json` |
| `engine/src/main/kotlin/` | Text to segments, numbers, grammar rules, WAV joining, mouth shapes |
| `app/.../speech/` | `VoiceProvider` (replaceable) and the offline Android voice |
| `app/.../data/` | Room: saved lessons and pronunciation dictionary |
| `app/.../ui/` | ViewModel, screens, avatar |

In the JSON files, `symbols` (name, pause, speak), `abbreviations`, `exceptions` and the Hinglish
words drive the engine. `letters` is a reference list that the engine does not read yet.

## Cloud neural voice

No cloud service is connected. Implement `VoiceProvider` and create it in `MainViewModel`.
Take API keys from the user at run time. Never commit them.

## Known limitations

- **Emotion** changes only rate, pitch and volume. Android has no standard emotional-style API.
- **Language switching** uses one utterance per language run. Some engines leave an audible gap.
- **Pauses** are added on top of any silence the voice itself puts at the ends of utterances.
- **Word highlighting** depends on the engine reporting word positions. Without that, a phrase is highlighted.
- **Lip-sync** is estimated from spelling, not from the audio.
- **Grammar suggestions** are a few simple rules, not a full Hindi or Indian English grammar check.
- **Pronunciation** of ordinary words is the voice's own. Silent letters and digraphs are not modelled.
- **Hinglish** detection uses a short word list; add more in the Dictionary tab.
- **Headings, years, ranges and Roman numerals** are guessed from context and can be wrong.
  Roman numerals are read as numbers only as list markers or after words such as Class or Chapter.
- **Audio export** is WAV, and needs a voice that produces 16-bit audio.
- **Practice mode** does not record or score your speech.
- Text is limited to 100,000 characters. Very long text may be slow.
