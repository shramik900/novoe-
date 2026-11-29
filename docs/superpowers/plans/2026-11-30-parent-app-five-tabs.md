# Parent App Five-Tab Shell Implementation Plan

> **For agentic workers:** Execute task-by-task in this session. Keep all work on `feature/znayka-split-parent-app`; do not merge to main.

**Goal:** Replace the single-screen parent app with a polished five-tab Android shell while preserving existing child pairing and event synchronization.

**Architecture:** Keep the existing Java Android Views stack and `ParentActivity`. Add a small pure-Java tab-state helper for deterministic navigation behavior. Reuse `CloudSyncClient` unchanged for pairing and event loading; do not pretend unsupported server features are live.

**Tech Stack:** Android SDK 35, Java 17, Android Views, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-11-30-parent-app-design.md`

## Global Constraints
- applicationId remains `ru.znanie.parent`, minSdk 23, targetSdk 35.
- Keep existing Cloudflare registration, pairing, event endpoints, and encrypted token storage unchanged.
- Do not add paid SDKs or network permissions beyond existing requirements.
- No fake chat, multi-child, remote control, presence, or call functionality.
- All changes stay on `feature/znayka-split-parent-app`; no merge to main.

## Review Focus
- Recreating the Activity preserves the selected tab.
- An unconfigured or offline gateway produces a clear state, not a crash.
- An unpaired parent can still access the pairing flow.
- Event polling and manual refresh continue to update the dashboard.
- The back action exits only from the root tab and otherwise returns to Home.

---

### Task 1: Deterministic parent tab state

**Files:**
- Create: `extracted/znanie3d-android/parent/src/main/java/ru/znanie/parent/ParentTabState.java`
- Create: `extracted/znanie3d-android/parent/src/test/java/ru/znanie/parent/ParentTabStateTest.java`
- Modify: `extracted/znanie3d-android/parent/build.gradle`

**Interfaces:**
- Produces `ParentTabState.TAB_COUNT`, `normalize(int)`, and `nextBackTab(int)`.
- Tab indexes are Home=0, Child=1, Chat=2, Reports=3, Settings=4.
- `normalize` clamps invalid indexes to Home; `nextBackTab` returns Home for any non-Home tab and -1 for Home.

- [ ] Write JUnit tests for valid tabs, invalid indexes, and back navigation.
- [ ] Add JUnit 4 test dependency.
- [ ] Run `:parent:testDebugUnitTest` and confirm tests pass after implementation.
- [ ] Commit as `test: add parent tab navigation state`.

### Task 2: Five-tab parent application shell

**Files:**
- Modify: `extracted/znanie3d-android/parent/src/main/java/ru/znanie/parent/ParentActivity.java`
- Modify: `.maestro/parent-smoke.yaml`

**Interfaces:**
- Uses `ParentTabState` for selected-tab state.
- Keeps `CloudSyncClient.setRealtimeListener`, `ensureRegistered`, `joinPair`, and `loadEvents`.
- Home and Reports render actual events returned by `loadEvents`; Child retains pairing. Chat and Settings display clearly marked not-yet-connected states until APIs exist.

- [ ] Implement a responsive light UI with five bottom-navigation tabs and accessible labels.
- [ ] Preserve the selected tab in `onSaveInstanceState`.
- [ ] Keep pairing and report refresh reachable from the new shell.
- [ ] Back from a secondary tab navigates Home; Back from Home shows the existing exit confirmation.
- [ ] Extend Maestro smoke flow to verify all five tabs can be opened.
- [ ] Run parent unit tests, Android build, lint, and parent smoke flow in CI.
- [ ] Commit as `feat: add five-tab parent app shell`.

## Verification
- Run `gradle --no-daemon -p extracted/znanie3d-android :parent:testDebugUnitTest`.
- Run `gradle --no-daemon -p extracted/znanie3d-android :parent:assembleDebug :parent:lintDebug -PznaykaGatewayUrl=''`.
- Run `maestro test .maestro/parent-smoke.yaml` on the configured Android emulator.
- A successful CI run is required before describing the APK as build-verified.
