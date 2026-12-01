# Модель персонажа Знайки

Файл: `znayka_boy.glb` (Vuena, `blocky_01_hero.glb`).

- Формат: glTF Binary (GLB), импортируется Godot 4 как PackedScene.
- Скелет: 22 кости, Mixamo-compatible.
- Анимации: idle, walk, run, jump, fall, wave, cheer, dance, punch, death.
- Лицензия: CC0 1.0 Universal — можно свободно использовать и изменять, в том числе в коммерческих проектах.
- Источник: https://github.com/Vuena/free-low-poly-characters-cc0
- Автор модели: Vuena.

Анимации idle/walk/run/fall настроены на повтор; jump проигрывается однократно.

Модель импортируется как PackedScene и загружается в player.gd. Управление и камера остаются на существующем CharacterBody3D.
