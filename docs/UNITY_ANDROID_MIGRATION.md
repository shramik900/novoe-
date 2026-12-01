# Знайка: перенос 3D-мира на Unity for Android

## Что переносится
- В Unity пересоздаётся процедурный 3D-город из текущего `world_hub.gd`: парящий остров, дорожки, школа, арена олимпиад, игровой парк, библиотека, четыре планеты предметов, достижения, профиль, настройки, фонтан, деревья, персонаж и робот-компаньон.
- Камера: изометрический режим по умолчанию и режим 3D от третьего лица; вращение одним пальцем, масштабирование двумя пальцами; тап отделён от свайпа порогом 22 px.
- Нажатия отправляются через существующие Android deep links `znayka://open/...`.
- Нативные экраны уроков, классов 1–11, предметов, олимпиад, заданий, родительского чата, Cloudflare/WorkManager sync и профильные данные остаются в текущем Android-модуле. Unity заменяет только движок 3D-мира.

## Текущая стадия
Исходный Unity-проект и C#-сцена находятся в `unity/ZnaykaUnity`. Это первый перенос геометрии, интерактивных точек входа, HUD и сенсорного управления. Он ещё не является проверенным APK.

В репозитории нет установленного Unity Editor и Unity Android Library export. Для сборки требуется Unity 2022.3.62f1 с Android Build Support (SDK/NDK/OpenJDK) и активированная Unity Personal/Pro лицензия. GitHub Actions workflow `Unity Android library export` использует секрет репозитория `UNITY_LICENSE` (содержимое файла .ulf). До появления лицензии Godot-ветка и обычный Android APK build остаются нетронутыми.

## Экспорт Unity as a Library
1. Добавить в GitHub repository secrets `UNITY_LICENSE` — полное содержимое активированного Unity license file (.ulf).
2. Запустить Actions → Unity Android library export → Run workflow.
3. Workflow собирает IL2CPP ARM64 Android library export и прикладывает `unity-export` как artifact.
4. В CI интеграция копирует `unityLibrary` в существующий Android Gradle проект, меняет только 3D Activity с GodotActivity на UnityPlayerActivity и оставляет остальные Java-экраны и CloudSyncClient без изменений.

## Android параметры
- Minimum Android: API 29 (Android 10)
- Target API: 35
- Scripting Backend: IL2CPP
- ABI: ARM64 + x86_64 (для Android Emulator Maestro; на телефоне используется ARM64)
- Graphics APIs: OpenGLES3, затем Vulkan
- Orientation: Auto Rotation (portrait и landscape)

## Важная проверка перед переключением основного APK
Нужно успешно пройти Android Gradle build, unit tests, lint, затем Maestro smoke tests для 13 сценариев. Только после этого можно убрать Godot runtime из основного Android build workflow и публиковать Unity APK как основной.
