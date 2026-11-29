# Fullscreen Topic Lessons Implementation Plan

> **For agentic workers:** Execute task-by-task on the existing feature branch. Do not merge the pull request.

**Goal:** Replace the lesson dialog with a white full-screen lesson Activity and launch 3D mechanics only for explicitly supported grade/subject/topic combinations.

**Architecture:** Add LessonActivity for presentation and LessonMechanicsCatalog for exact routing metadata. Keep SchoolProgramActivity as the catalog screen and pass the resolved mechanic profile to GameWorldActivity; unsupported topics remain readable but do not get a misleading 3D button.

**Tech Stack:** Android Java 17, Android SDK 35, JUnit 4, Maestro.

**Spec:** docs/superpowers/specs/2026-11-29-fullscreen-topic-lessons-design.md

## Global Constraints
- Work only on feature/znayka-split-parent-app.
- Do not merge PR #15.
- No new third-party dependencies.
- Do not claim teacher verification without teacher review.
- Unknown topics must not be routed to a random mechanic.

## Review Focus
- Long lesson text remains scrollable and the bottom action stays reachable.
- Back navigation returns to the subject/topic list without losing the selected grade.
- Unsupported Tatar topics do not launch Russian word puzzles.
- Exact topic matches launch only the intended mechanic profile.
- A selected mechanic round does not accidentally truncate the three-step progress counter.

---

### Task 1: Topic mechanics resolver and tests

**Files:**
- Create: extracted/znanie3d-android/app/src/main/java/ru/znanie/next/LessonMechanicsCatalog.java
- Create: extracted/znanie3d-android/app/src/test/java/ru/znanie/next/LessonMechanicsCatalogTest.java

- [ ] Add failing tests for supported exact keyword-to-mechanic mappings and unsupported topic fallback.
- [ ] Implement immutable profile fields: mode, mechanicRound, title, instruction.
- [ ] Map only mechanics that genuinely match existing interaction: Russian word roots/word formation; physics pendulum/electric circuit/inclined plane; biology cell; geography equator/continents/oceans; history chronology; informatics robot algorithms.
- [ ] Run unit tests.

### Task 2: Full-screen lesson Activity

**Files:**
- Create: extracted/znanie3d-android/app/src/main/java/ru/znanie/next/LessonActivity.java
- Modify: extracted/znanie3d-android/app/src/main/AndroidManifest.xml
- Modify: extracted/znanie3d-android/app/src/main/java/ru/znanie/next/SchoolProgramActivity.java

- [ ] Create a white, scrollable lesson screen with title, class/subject, all seven lesson sections and editorial review notice.
- [ ] Put the 3D action at the bottom; show it enabled only when LessonMechanicsCatalog resolves the topic.
- [ ] Replace the lesson AlertDialog with startActivity(LessonActivity).
- [ ] Route only resolved profiles to GameWorldActivity; keep linear equation special case.
- [ ] Add UI smoke test and run build/lint.

### Task 3: Bind 3D world to selected topic

**Files:**
- Modify: extracted/znanie3d-android/app/src/main/java/ru/znanie/next/GameWorldActivity.java
- Modify: .maestro/grade-one-lesson-smoke.yaml
- Create: .maestro/topic-mechanics-smoke.yaml

- [ ] Pass profile title/instruction/mode/round from LessonActivity.
- [ ] Display the topic-specific task heading and instruction above the existing interactive mechanic.
- [ ] Keep round progress separate from mechanic selection, so all three steps are available.
- [ ] Ensure language mode is only used for Russian word-formation topics.
- [ ] Run unit tests, Android build/lint and Maestro emulator smoke tests.

### Task 4: Review

- [ ] Inspect changed files and exact topic matching.
- [ ] Verify CI results and artifacts.
- [ ] Keep PR #15 draft and do not merge.
