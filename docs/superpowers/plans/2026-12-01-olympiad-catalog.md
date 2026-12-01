# Олимпиадный каталог Знайки — план реализации

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Сделать каталог олимпиад единым: выбор олимпиады открывает только соответствующие ей предметы, а выбор предмета ведёт в существующую тренировку без изменения проверки ответов и сохранения результатов.

**Architecture:** Сохранить текущий Android-навигационный каркас. В `NativeContent` добавить централизованное сопоставление олимпиады с её предметами; в `MainActivity` заменить отдельную карточку «Эверест», общий список и универсальный запуск билетов на один список олимпиад → экран предметов выбранной олимпиады → существующий фильтр вопросов по предмету. Навигация назад должна возвращать к предыдущему каталожному экрану.

**Tech Stack:** Java 17, Android Views, JUnit 4.13.2, существующая Gradle-сборка Android.

**Spec:** `docs/ZNAYKA_REFERENCE_UI_SPEC.md`; источник исходных названий олимпиад и предметной сетки — `Prompt_Znayka_3D_Bez_Vremeni.docx`. Последнее указание пользователя уточняет документ: предметы на экране должны соответствовать выбранной олимпиаде, а не показывать один общий набор для всех.

## Global Constraints

- Работать только в `feature/znayka-reference-ui-refresh`; `main` не изменять.
- Не удалять старые файлы, учебные данные, билеты, настройки и функции.
- Не менять механизм проверки ответов, начисления баллов, записи ошибок и синхронизации.
- «Эверест» присутствует в общем каталоге ровно один раз; отдельный баннер на главном экране не добавлять.
- Переходы: Олимпиады → выбранная олимпиада → её предметы → существующие задания по выбранному предмету.
- Не показывать предметы другой олимпиады и не создавать неподтверждённые официальные обещания.
- Использовать существующие Android Views и JUnit 4.13.2; новые зависимости не добавлять.

## Review Focus

- Неизвестное или пустое название олимпиады: безопасный пустой результат и отсутствие падения.
- Название с вариантами регистра/кавычек: корректное сопоставление без дубликатов.
- Предмет, для которого пока нет локальных вопросов: штатный экран «Материалы готовятся», возврат к предметам той же олимпиады.
- Повторное открытие другой олимпиады: не сохранять предметы предыдущего выбора.
- Ограничение родительского доступа: экран олимпиад остаётся закрытым при выключенном разрешении.

---

### Task 1: Каталог олимпиад с выбором предметов

**Files:**
- Modify: `extracted/znanie3d-android/app/src/main/java/ru/znanie/next/NativeContent.java`
- Modify: `extracted/znanie3d-android/app/src/main/java/ru/znanie/next/MainActivity.java`
- Create: `extracted/znanie3d-android/app/src/test/java/ru/znanie/next/OlympiadCatalogTest.java`

**Interfaces:**
- Consumes: `NativeContent.OLYMPIADS`, `NativeContent.FGOS`, `MainActivity.render(String)`, `MainActivity.runNativeCards(String)`.
- Produces: `NativeContent.subjectsForOlympiad(String): String[]`; отдельный экран `olympiadSubjects`; сохранённый `selectedOlympiad` для корректного возврата.

- [ ] **Step 1: Write failing unit tests** в `OlympiadCatalogTest`:
  - `everestIsListedOnceAndHasTheTenSpecSubjects`: в каталоге одна запись «Эверест»; предметы — Математика, Русский язык, Химия, Физика, История, Информатика, Татарский язык, Татарская литература, Обществознание, Геометрия.
  - `knownOlympiadsReturnOnlyTheirMappedSubjects`: ВсОШ — Математика, Русский язык, Физика, Химия, Информатика; Иннополис — Математика, Информатика; Эйлер — Математика; Максвелл — Физика; «Будущее химии» — Химия, Экология; РОЦ РТ — Татарский язык, История Татарстана, Геология.
  - `unknownOlympiadReturnsNoSubjects`: null и неизвестное название дают пустой массив.
  - `subjectListsAreDefensiveCopies`: изменение возвращённого массива не меняет каталог.
- [ ] **Step 2: Run the tests and verify they fail**:
  `gradle --no-daemon -p extracted/znanie3d-android :app:testDebugUnitTest --tests ru.znanie.next.OlympiadCatalogTest`
  Expected: FAIL because the mapping API and tests' expected catalogue data are not implemented.
- [ ] **Step 3: Implement the catalogue mapping** in `NativeContent`:
  - Сохранить существующие записи и добавить названия из утверждённого ТЗ: «Мудрая Сова», «Юный Эрудит», «Формула Успеха», «Олимпиада Максвелла», «РОЦ РТ» и международное направление по татарскому языку, не дублируя «Эверест».
  - Добавить `subjectsForOlympiad(String)` с точными сопоставлениями, подтверждёнными существующими описаниями и ранее утверждёнными пользователем предметами; для неуточнённых профилей не подменять официальный перечень выдуманным.
  - Вернуть копию массива, не внутреннюю ссылку.
- [ ] **Step 4: Implement catalogue navigation** in `MainActivity`:
  - Удалить отдельную специальную карточку «Эвереста» из метода `olympiads()`; показывать его только в общем каталоге.
  - Для каждой карточки олимпиад открывать `olympiadSubjects`, записав `selectedOlympiad`.
  - В `olympiadSubjects()` показывать только предметы из `subjectsForOlympiad(selectedOlympiad)`.
  - Нажатие на предмет задаёт `nativeCardOriginScreen = "olympiadSubjects"` и запускает существующий `runNativeCards(subject)`; не менять проверку ответов, очки, ошибки или синхронизацию.
  - Если локальных вопросов по выбранному предмету нет, сохранить существующий экран «Материалы готовятся»; кнопка возврата должна возвращать на предметы текущей олимпиады.
  - Удалить общий блок «Подготовка по предметам» из экрана олимпиад, который обходил выбор конкретной олимпиады.
- [ ] **Step 5: Run focused and full unit tests**:
  `gradle --no-daemon -p extracted/znanie3d-android :app:testDebugUnitTest`
  Expected: BUILD SUCCESSFUL; все существующие и новые unit tests проходят.
- [ ] **Step 6: Run Android build and lint**:
  `gradle --no-daemon -p extracted/znanie3d-android :app:assembleDebug :app:lintDebug`
  Expected: BUILD SUCCESSFUL. Зафиксировать любые уже существующие предупреждения отдельно.
- [ ] **Step 7: Commit**:
  `feat: add olympiad-specific subject selection`

