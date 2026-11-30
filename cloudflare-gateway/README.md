# Бесплатный шлюз Знайки (Cloudflare Workers + D1)

Этот вариант заменяет платный Render-сервер и PostgreSQL. Используются Cloudflare Workers и D1 на бесплатном тарифе. Данные событий ребёнка хранятся в D1; родительский Android-клиент проверяет новые события каждые 5 секунд, пока приложение активно. Если интернет пропал, события остаются в локальной зашифрованной очереди и повторно отправляются примерно каждые 30 секунд и при новых событиях.

## Что передаётся
- прогресс: баллы и число завершённых уроков;
- сохранённые ошибки: предмет, вопрос и правильный ответ;
- будущие события обучения через общий формат событий;
- текстовые сообщения между привязанными устройствами родителя и ребёнка (до 4000 символов);
- родительские настройки доступа к учебным разделам, 3D-играм и олимпиадам.

Привязка выполняется одноразовым кодом на 8 символов, который создаётся на телефоне ребёнка и вводится на телефоне родителя. Код действует 10 минут. Токены устройств хранятся в Android EncryptedSharedPreferences, на сервере хранится только SHA-256-хеш токена.

## Развёртывание без платных ресурсов

1. Создай бесплатный аккаунт Cloudflare и открой Workers & Pages.
2. Установи Node.js 20+ и Wrangler:
   `npm install -g wrangler`
3. Войди в свой аккаунт:
   `wrangler login`
4. Если база ещё не создана, создай D1 с именем `znayka-family`:
   `wrangler d1 create znayka-family`
   Если ты уже создал эту базу в Cloudflare, повторно создавать её не нужно.
5. Проверь, что `database_id` и `database_name` в `cloudflare-gateway/wrangler.toml` совпадают с базой в твоём аккаунте. В текущем файле имя базы — `znayka-family`.
6. В репозитории уже настроены миграции Wrangler: `0001_initial_schema.sql` (базовые таблицы), `0002_family_settings.sql` (настройки семьи), `0003_expand_daily_limit.sql` (лимит до 1440 минут). Первая миграция использует `IF NOT EXISTS`, поэтому подходит и для D1, где базовые таблицы были созданы вручную ранее. Wrangler сохраняет историю миграций в D1 и не запускает успешно применённые миграции повторно.
7. Для автоматической публикации открой Cloudflare → Manage Account → API Tokens → Create Token → Custom. Выдай права только нужному аккаунту: Workers Scripts — Edit (для существующего Worker) и D1 — Edit (для применения миграций). Не включай права на другие продукты. Скопируй токен один раз; не отправляй его в чат и не добавляй в Git.
8. В GitHub открой `https://github.com/shramik900/novoe-/settings/secrets/actions` и добавь два **Repository secrets**: `CLOUDFLARE_API_TOKEN` (токен из шага 7) и `CLOUDFLARE_ACCOUNT_ID` (Account ID Cloudflare). Это именно Secrets, не Variables.
9. Workflow `.github/workflows/cloudflare-deploy.yml` запускается автоматически при изменениях в `cloudflare-gateway/**` в рабочей ветке `feature/znayka-split-parent-app`; также его можно запустить вручную через Actions → Deploy Cloudflare Worker and D1 → Run workflow. Он сначала запускает тесты, затем применяет удалённые миграции D1 и только после успеха публикует Worker.
10. После запуска проверь результат в GitHub Actions. Workflow проверяет `https://znayka-cloud-gateway.shramik90067.workers.dev/health`; ответ должен содержать `"ok":true`.

## Встроенный ИИ-помощник

В Worker добавлен защищённый маршрут `POST /v1/tutor/ask`. Android-клиент отправляет вопрос, класс и предмет по HTTPS; секрет модели не хранится в APK. В `wrangler.toml` включена привязка Workers AI (`AI`), модель по умолчанию — `@cf/meta/llama-3.1-8b-instruct`.

После публикации Worker проверь в Cloudflare Dashboard, что для Worker доступна привязка Workers AI и аккаунту разрешён вызов выбранной модели. Если привязка не активна или модель недоступна, приложение покажет понятное сообщение вместо фиктивного ответа. Запросы ограничены 1500 символами, класс — 1–11; не отправляй личные данные ребёнка.

## Проверка
- `GET /health` — проверка доступности.
- `POST /v1/tutor/ask` — учебный вопрос к Workers AI; нужен зарегистрированный child device token.
- `POST /v1/chat/messages` — отправка текста от привязанного родителя или ребёнка.
- `GET /v1/chat/messages?after=<id>` — получение следующих сообщений семейной пары (до 100 за запрос).
- `GET /v1/family/settings` — получить настройки семейного доступа на любом привязанном устройстве.
- `PUT /v1/family/settings` — изменить настройки может только родительское устройство; поля `allowLearning`, `allowGames`, `allowOlympiads`, `dailyLimitMinutes` (0–1440; 0 — без ограничения).
- После привязки новый результат ученика должен появиться в родительском кабинете обычно в пределах одного цикла опроса (до ~5 секунд при активном приложении и доступном интернете).
- При отсутствии сети приложение сохраняет события локально и повторяет отправку; это не мгновенная доставка офлайн.

## Ограничения бесплатного режима
- Нет push-уведомлений Android: обновление кабинета идёт коротким опросом раз в 5 секунд, пока приложение активно.
- Бесплатные тарифы имеют квоты и ограничения; при превышении квот провайдер может ограничить запросы.
- Для реального запуска на пользователях дополнительно нужны политика конфиденциальности, удаление семейных данных, блокировка/отвязка устройств, лимиты запросов и проверка восстановления доступа.
- Чат использует HTTPS и токены устройств, но пока не реализует сквозное шифрование сообщений; текст хранится в D1. Не отправляйте пароли, телефоны, адреса и другие чувствительные данные в чат или payload событий.
- В текущей версии чата нет вложений, аудио/видеозвонков и подтверждений прочтения.
- Родительские переключатели доступа и дневной лимит сохраняются в D1. Детское приложение применяет лимит ко времени, когда оно находится на переднем плане; счётчик сохраняется локально на устройстве.
- Cloudflare аккаунт и развёртывание должны быть выполнены владельцем аккаунта. Из этого репозитория нельзя опубликовать Worker в чужой аккаунт без входа/авторизации.

## Локальная сборка APK
После публикации шлюза можно собрать Android APK, передав адрес:
`./gradlew :app:assembleDebug -PznaykaGatewayUrl=https://<worker-url>`


## Branded voice playback (Russian)

The Android lesson player does **not** use Android TextToSpeech. It requests MP3 audio from
`POST /v1/voice/synthesize`; the app only plays the returned audio. The Worker proxies the
request to ElevenLabs so the provider credential is never shipped inside the APK.

Configure the Worker secret:

```sh
npx wrangler secret put ELEVENLABS_API_KEY
```

Paste the ElevenLabs API key when prompted, then deploy the Worker. The Android settings screen
contains four selectable voice profiles and a preview button. The selected profile is saved on
the device and used for lesson narration. The Worker currently supports Russian narration only.
Tatar narration intentionally returns a clear "not ready" response until a native-speaker-checked
Tatar voice/recording is connected; it is never silently replaced with Russian speech.

Voice profile IDs are mapped in `src/index.js`. If an account does not have access to one of the
preset voice IDs, replace that ID with a voice ID available in the configured ElevenLabs account.
