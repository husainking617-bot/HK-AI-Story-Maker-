# H.K AI Story Maker

Android app for creating a locally assembled story video with phone-based text-to-speech, scene images, captions, and procedural 2D character motion.

## Implemented in the current app

- First-run 4-digit private app PIN, stored as a SHA-256 hash in app preferences.
- Offline story templates in Hindi, Urdu, and English, with Motivation, Adventure, Mystery, and Family genres.
- Editable scenes: add, remove, duplicate, and reorder.
- Attach one image to all scenes or a separate image to each scene.
- Android Text-to-Speech voice preview and full-story playback; available voices and language data depend on the phone's installed TTS engine.
- Selectable voice pitch/gender preference and narration speed; exact voice gender depends on the installed TTS voices.
- MP4 export using Media3 Transformer, with optional background music and scene captions.
- Saves completed MP4 files to Gallery > Movies > HK Story Maker.
- Procedural 2D character poses, gestures, blinking, mouth movement, and subtle camera drift over each selected scene image.

## Important limitations

- The story builder is an offline template-based writer, not a generative AI story service.
- The animated character is drawn 2D artwork, not a true 3D model or AI-generated character. Mouth movement is an animation loop, not audio-synchronised lip-sync.
- The optional Wan 2.2 link opens an external online service. Availability, queue time, output duration, and free GPU quota are controlled by that provider; unlimited free generation is not guaranteed.
- Export requires a usable image for every non-empty scene and compatible TTS language data installed on the Android phone.
- A successful GitHub build and lint run confirm compilation/static checks only. They do not prove that voice synthesis, video export, or playback works on every physical phone. Device testing is still required.

## Build

GitHub Actions builds a debug APK on pushes to `main` or when manually started from the Actions tab. After a successful run, the artifact is named **HK-AI-Story-Maker-debug**.

Build verification: story planner source is included in the current main branch.
