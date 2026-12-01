# Grade 1 Lesson Audit Fixes Implementation Plan

> **For agentic workers:** Execute task-by-task on the existing feature branch. Do not merge the pull request.

**Goal:** Correct the identified first-grade lesson gaps and prevent generic fallback content from masquerading as authored examples.

**Architecture:** Keep authored lesson content in PrimaryLessonPack and test its public get() contract with local JVM unit tests. Make generic math/Russian fallback wording explicitly disclose missing topic-specific material rather than inventing unrelated worked examples.

**Tech Stack:** Java 17, Android Gradle Plugin 8.7.3, JUnit 4.

**Spec:** Findings from the read-only audit in this conversation.

## Global Constraints
- Work only on feature/znayka-split-parent-app.
- Do not merge PR #15.
- Preserve the existing Lesson constructor and lesson rendering interface.
- Do not invent Tatar language or literature content.

## Review Focus
- Geometry lesson must actually teach a ray and quantities/units, not only segments and polygons.
- The combined Russian orthography topic must include the capital-letter rule named in its title.
- Generic fallback content must not contain unrelated numeric examples or imply that a topic-specific answer was authored.
- Existing grade 1 authored lesson scenarios must remain retrievable.

---

### Task 1: Add regression tests

**Files:**
- Create: extracted/znanie3d-android/app/src/test/java/ru/znanie/next/PrimaryLessonPackTest.java
- Modify: extracted/znanie3d-android/app/build.gradle
- Modify: .github/workflows/android-build.yml

- [ ] Add JUnit 4 dependency and tests for geometry, capitalization, and generic fallback wording.
- [ ] Run :app:testDebugUnitTest in GitHub Actions and confirm the new behavior tests fail before implementation.

### Task 2: Correct lesson content

**Files:**
- Modify: extracted/znanie3d-android/app/src/main/java/ru/znanie/next/PrimaryLessonPack.java
- Modify: extracted/znanie3d-android/app/src/main/java/ru/znanie/next/LessonContentCatalog.java

- [ ] Teach ray, polygon, segment measurement and simple quantities with answerable practice.
- [ ] Add sentence-start and proper-name capitalization to the Russian lesson while retaining ЖИ–ШИ, ЧА–ЩА, ЧУ–ЩУ.
- [ ] Replace unrelated generic fallback examples with explicit incomplete-content guidance.
- [ ] Run unit tests and the Android build/lint workflow.

### Task 3: Review and report

- [ ] Inspect the final diff and CI result.
- [ ] Keep PR #15 in draft and do not merge.
- [ ] Report any remaining curriculum items that still require teacher review.
