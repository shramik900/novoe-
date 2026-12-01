# Знайка — Android 3D World implementation plan

**Status:** approved product direction; technical spike in progress  
**Target:** Android app, classes 1–11  
**Working branch:** `qa/znayka-full-audit-final`

## Approved decisions

- Both camera modes: isometric city navigation and third-person exploration.
- Premium cartoon 3D art direction: readable silhouettes, layered materials, soft shadows, warm key lighting, restrained bloom/particles, expressive character animation.
- Large-world target from the beginning: a central city and multiple subject planets. Development may be staged internally, but navigation, world IDs, save schema, and content contracts must support the complete world from the first implementation.

## Existing Android baseline (observed in repository)

- Native Java Android application; Gradle Android plugin 8.7.3, Java 17, minSdk 23, targetSdk 35.
- Existing custom OpenGL ES views and `GameWorldActivity`; current learning-world screens are not yet a full navigable 3D world.
- Child and parent apps are separate Gradle modules.
- Existing local profile/progress uses SharedPreferences in several features; a broader world save model must not introduce a second competing wallet.

## Engine integration decision: prototype before commitment

Evaluate the official Godot Android library as an embedded 3D runtime while retaining the existing native Java app for dashboard, lessons, profile, parent controls, and Cloudflare sync.

Official references:
- Godot Android library and embedding guide: https://docs.godotengine.org/en/stable/tutorials/platform/android/android_library.html
- Godot Android embedding sample architecture and caveats are described there; only one engine instance is supported per Android process, and automatic orientation/resize configuration events need explicit handling.
- Android AAR artifact is published as `org.godotengine:godot:<version>` on Maven Central.

Do not upgrade the whole application or replace existing activities until the spike passes. Pin an exact stable Godot version only after the AAR resolves in CI and a real Android device test succeeds.

## Spike 0 — Android integration proof

1. Add an isolated Godot project under the Android app assets (or a separately packaged PCK).
2. Add a dedicated world Activity; do not replace MainActivity.
3. Prove launch, pause/resume, Android Back, finish/return to MainActivity, portrait/landscape behavior, and no duplicate engine instances.
4. Implement a minimal but genuine 3D hub scene with:
   - isometric camera and third-person camera toggle;
   - a walkable central plaza;
   - at least three interactive destinations representing subject planets;
   - a robot/player placeholder with touch movement;
   - tap-to-select buildings/planets and a visible destination label.
5. Pass selected grade, player/world ID, and scene destination through a documented host-to-engine contract. Return completion/reward events to Android; the engine must not own the canonical wallet.
6. Persist selected world, camera mode, and player position through the Android save layer.
7. Run build, lint, Maestro navigation tests, and an on-device smoke test. Keep the existing OpenGL screens available as fallback until acceptance.

## World architecture

- `world`: world registry, central city, planet scenes, transitions.
- `camera`: isometric and third-person camera rigs.
- `character`: avatar, robot companion, animation state.
- `buildings`: interactive destinations and entry points.
- `planet_math`, `planet_language`, `planet_science`, `planet_biology`, `planet_history`, `planet_geography`, `planet_informatics`: subject environments and mission registries.
- `mini_games`: isolated game scenes with common start/finish contracts.
- Android native modules remain authoritative for grade, curriculum, profile, parent controls, wallet, XP, achievements, and sync.

## World data contracts

Every world/planet/mission has a stable string ID, localized display name, required grade range, unlock rule, scene resource, and content version. Never use translated display text as a persistent identifier.

Every game result is an idempotent event with a unique event ID, source mission ID, grade, earned XP/coins/badges, and timestamp. Android validates and applies rewards exactly once.

## Quality and performance gates

- No blank world or broken transition; every visible destination responds to touch.
- Camera switching preserves player/world state.
- Android Back returns to the previous native screen without leaving a running renderer.
- Pause/resume and screen rotation do not crash or create a second engine.
- Save/restore survives process death and offline use.
- World content is grade-aware for classes 1–11.
- Target 30 FPS on the agreed minimum device and 60 FPS on capable devices; profile before setting final hardware requirements.
- Measure APK/AAB size and per-ABI impact. Do not inflate package size merely to reach a target number.
- No reward duplication, progress loss, or network dependency for core movement and local play.

## Out of scope for Spike 0

Full final art assets, every finished planet, all mini-games, multiplayer, and final curriculum authoring. The spike validates the Android runtime and foundational world loop before expanding content.

## Current QA baseline to clear

GitHub Actions run 852 failed: 4/9 Maestro flows passed. Known failing flows from its logs:
- child empty-state text assertion;
- 3D-world title assertion (same title expectation in interactive-worlds and geometry-lab);
- grade selector test did not scroll the side menu to the settings item;
- Bot-Farmer test asserted the third node while it was below the visible scroll area.

The related UI/test corrections are being made on the working branch before the Godot runtime is introduced.


## Prototype implementation committed for Android validation

The current working-branch prototype now includes:
- Godot Android AAR dependency pinned to `4.7.2.stable`;
- a dedicated `World3DActivity` hosted by `GodotActivity`, leaving `MainActivity` and native app navigation intact;
- a procedural 3D central city with Academy, Laboratory, Arena, Spaceport, and four selectable subject planets;
- isometric and third-person camera modes, touch movement controls, destination selection, and local camera/position restore for this spike;
- OpenGL ES 3 capability gating before launch, while the rest of the app retains its existing OpenGL ES 2 baseline;
- a native accessible screen title and Android Back handling;
- a dedicated Maestro smoke flow registered in the existing smoke runner.

**Validation status:** source is committed to the QA branch, but the Godot APK build, emulator run, and real-device behavior are not yet confirmed. The prototype is not a release-ready final world. The native Android app remains the source of truth for wallet, XP, grade, curriculum, parent controls, and cloud sync.
