# Знайка — Yandex Cloud gateway

Backend compatible with the Android `CloudSyncClient` REST contract. It uses one YDB Serverless database and one Node.js 22 Cloud Function behind API Gateway.

## Important billing note

This repository does not deploy cloud resources and does not guarantee zero cost. Yandex Cloud requires an active billing account for this setup, and official YDB/Cloud Functions tutorials list these as billable resources. Free-tier quotas may offset eligible usage, but overages and some resources can be charged. Set a billing budget/alerts before enabling public traffic. Never enable paid resources without account-owner approval.

## Resources to create manually

1. A YDB **Serverless** database.
2. A service account for the function, with the minimum YDB database access role required by your selected database configuration (do not use broad `editor` unless absolutely necessary).
3. A Cloud Function running Node.js 22, attached to that service account.
4. An API Gateway using `openapi.yaml` with `FUNCTION_ID` replaced by the function ID.
5. Function environment variable `YDB_CONNECTION_STRING` in the documented format:
   `grpcs://ydb.serverless.yandexcloud.net:2135/<database-path>`.

The function uses Yandex metadata credentials. No service-account private key belongs in the Android app or GitHub.

## Database

Run `schema.yql` once in the YDB query editor before enabling the function.

## Function upload

From this directory, install dependencies with `npm install`, then upload the source and dependencies as a ZIP using the Yandex Cloud console or CLI. Configure entry point `index.handler`, runtime Node.js 22, and the environment variable above. The function must be attached to the service account that has access to the database.

## Android

The existing Android client already uses the following routes:
- `GET /health`
- `POST /v1/devices/register`
- `POST /v1/pair/create`
- `POST /v1/pair/join`
- `POST /v1/sync/events`
- `GET /v1/sync/events?after=...`

Build with the API Gateway URL:
`./gradlew assembleDebug -PznaykaGatewayUrl=https://<gateway-domain>`

The Android app stores device tokens in encrypted preferences, queues child events offline, and the parent client polls while the parent app is active. This is polling, not push notifications.

## Security / release checklist

- Keep YDB private; only the function service account should access it.
- Do not expose the database endpoint or IAM credentials in Android.
- Restrict CORS to production app/web origins if a browser client is ever added.
- Add rate limiting / abuse controls to the API Gateway before public release.
- Test pairing expiry, concurrent pairing, token revocation, offline retry, duplicate events, and cross-family isolation.
- Do not use real children's personal data until security review and two-device testing pass.

## Status

Scaffold only. Cloud resources are not deployed; the API has not yet been integration-tested against a live YDB instance. Review and test before production use.
