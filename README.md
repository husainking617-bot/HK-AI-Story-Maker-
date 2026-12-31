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
- Procedural 2D character poses and gestures (walking, running, sitting, waving, talking, looking, jumping, dancing, pointing, clapping, praying, reading, typing, and writing) over selected scene images.\n- Scene-aware offline illustrations and simple director instructions for supported locations, weather, and time-of-day keywords.\n- Word-aware fixed-position captions with bounded line wrapping and truncation.\n- Gentle per-scene camera motion and short cross-dissolve transitions at scene boundaries, with each scene's allocated narration duration preserved.\n- Automated unit tests for scene planning, action classification, camera motion, director instructions, and caption formatting.

## Important limitations

- The story builder and scene director are offline template/keyword-based tools, not a generative AI story service or full natural-language film director.
- The animated character is drawn 2D artwork, not a true 3D model or AI-generated character. Mouth movement is a procedural loop, not audio-synchronised lip-sync or phoneme-matched dialogue.
- The optional Wan 2.2 link opens an external online service. Availability, queue time, output duration, and free GPU quota are controlled by that provider; unlimited free generation is not guaranteed.
- Export requires a usable image for every non-empty scene and compatible TTS language data installed on the Android phone.
- Scene visuals are procedural 2D compositions and user-provided images; the app does not generate a fresh AI image for every sentence.\n- The optional Wan 2.2 link is an external provider, not bundled free compute. Its queue, quota, availability, and costs/terms may change.\n- A successful GitHub build and lint run confirm compilation/static checks only. They do not prove that voice synthesis, video export, captions, transitions, or playback work on every physical phone. Final end-to-end testing on the target Vivo phone is still required.

## Build

GitHub Actions builds a debug APK on pushes to `main` or when manually started from the Actions tab. After a successful run, the artifact is named **HK-AI-Story-Maker-debug**.

Build verification: story planner source is included in the current main branch.
