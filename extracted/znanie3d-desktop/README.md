# Знание 3D для ПК

Настольная оболочка для Windows, macOS и Linux. Использует тот же интерфейс и учебную логику, что и Android: HTML находится в `../znanie3d-android/app/src/main/assets/index.html`.

## Требования

- Node.js 20+
- npm

## Запуск

```bash
npm install
npm start
```

## Сборка установщиков

```bash
npm run build:win
npm run build:mac
npm run build:linux
```

Файлы появятся в `dist/`. Для надёжной подписи и упаковки macOS/Windows сборку рекомендуется запускать на целевой ОС.

Профиль и прогресс сохраняются локально на каждом компьютере. Синхронизация с Android требует отдельного облачного сервиса и здесь не включена.
