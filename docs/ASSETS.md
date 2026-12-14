# Assets & License Manifest — Haft Khan: Rostam

Every visual, typographic, audio, and 3D asset in **Haft Khan: Rostam** is self-contained, verified, and free of restrictive dependencies.

| Asset / Category | Source | License | Location |
| --- | --- | --- | --- |
| Persian Lapis-Gold Tile (`tex_persian_tile.png`) | User-provided attachment (`persian_tile_lapis_gold_ddaaf9f2.png`) | User Asset | `app/src/main/res/drawable/tex_persian_tile.png` |
| Procedural PBR Material & Normal Atlases | Procedural noise/normal generator (`TextureLibrary.kt`) | Project Original | `app/src/main/java/com/example/game/engine/TextureLibrary.kt` |
| Hero Key Art (`img_hero_rostam`) | AI-generated build-time artwork (`generate_image`) | Project Original | `app/src/main/res/drawable/img_hero_rostam_*.jpg` |
| Black Cavern Art (`img_div_sepid_cave`) | AI-generated build-time artwork (`generate_image`) | Project Original | `app/src/main/res/drawable/img_div_sepid_cave_*.jpg` |
| Adaptive App Emblem (`ic_haft_khan_emblem`) | AI-generated + ImageMagick multi-DPI mipmaps | Project Original | `app/src/main/res/mipmap-*/ic_launcher*.png` |
| Display Font (`Cinzel`) | Google Fonts via `font-util` | SIL Open Font License 1.1 | `app/src/main/res/font/cinzel.ttf` |
| Persian + Latin UI Font (`Vazirmatn`) | Google Fonts via `font-util` | SIL Open Font License 1.1 | `app/src/main/res/font/vazirmatn.ttf` |
| 3D Characters, Rakhsh, Bosses, Persepolis Columns, Weapons, Terrain | Procedural VBO/IBO mesh generator (`MeshBuilder.kt`) | Project Original (MIT/Apache-compatible) | `app/src/main/java/com/example/game/engine/MeshBuilder.kt` |
| Persian Modal Music & Combat SFX | Real-time procedural PCM synthesizer (`PersianAudioEngine.kt`) | Project Original | `app/src/main/java/com/example/game/audio/PersianAudioEngine.kt` |
| Voice Narration | Android `TextToSpeech` system engine | Android System API | `PersianAudioEngine.kt` |

## Unity External Asset Reference (for Unity 2022 LTS URP Pipeline)
If porting the native Android OpenGL build to Unity URP, recommended CC0 / permissive sources:
- **Terrain & Persepolis Stone Textures**: Poly Haven / AmbientCG (CC0 1.0 Public Domain), compressed to **ASTC 6x6** on Android.
- **Character & Creature Rigging**: Mixamo humanoid base animations retargeted via Unity Humanoid Avatar; custom LOD0 (35k tris) -> LOD1 (16k tris) -> LOD2 (6k tris).
- **Asset Delivery**: Split Trial 3–7 high-res texture packs into Google Play Asset Delivery (`install-time` for Khan 1, `fast-follow` for Khans 2–7).
