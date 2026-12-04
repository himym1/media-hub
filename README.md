# Media Hub

Media Hub is a self-hosted control plane for searching media resources, transferring them to 115, generating STRM entries through QMediaSync, and indexing them in Emby.

The monorepo contains:

- `backend/`: Go API, SQLite persistence, provider adapters, and the workflow runner.
- `web/`: React, TypeScript, Vite, and TanStack Query responsive client (desktop browser + mobile web).
- `desktop/`: Tauri 2 desktop shell for Windows (NSIS/MSI) and macOS (DMG), reusing the Web UI and pairing with native `mpv` playback.
- `android/`: Native Kotlin, Jetpack Compose, and project-owned `MediaHub*` UI wrappers covering phones, adaptive two-pane tablets, and Android TV / projector 10-foot viewing mode.
- `api/`: The OpenAPI contract shared by all clients.
- `docs/design/tokens.json` & `docs/design/ui-direction.md`: Cross-platform design tokens and visual rules.
- `docs/deployment/private-deployment.md`: GHCR, NAS Compose, backup/restore, and Android release procedure.

Media Hub never proxies media payloads. Playback remains a direct path from 115 CDN to the player.

## Implemented Flow

```text
Authenticated search
  -> TMDB identity verification
  -> encrypted release selection
  -> idempotent source-adapter transfer to 115
  -> QMediaSync manual synchronization and record polling
  -> Emby library refresh and TMDB-aware item matching
  -> Emby playback-information verification
  -> Enterprise WeChat application-chat notification
```

Transfer jobs and append-only events are persisted before external side effects. Source references, adapter operation IDs, 115 file IDs, and provider paths are stored only inside AES-256-GCM opaque payloads. Safe operations retry with bounded backoff. A QMediaSync submission with an uncertain result moves to `needs_attention` and is never replayed automatically.

Web and Android expose the same search, transfer status, event history, explicit retry, provider status, and Emby library semantics. Web uses an HttpOnly session cookie plus CSRF protection; Android uses a revocable bearer session stored through Android Keystore.

Native subscriptions persist movie, series, season, and episode progress with source selection, release preferences, durable scheduling, duplicate suppression, manual runs, batch pause/resume, and atomic backup import/export. Native 115 operations add encrypted PKCE authorization, bounded browsing, durable file commands, symlink-rejecting local uploads, and review-first archive plans across Web and Android. The SubX compatibility layer has been removed. Native adapters are built-in Mikan and Sidhub plus other sources through the HTTP adapter contract.

TMDB trends and recommendations are native. 115 supports encrypted PKCE device authorization with automatic refresh plus user-scoped directory browsing and durable file commands. Create-folder, move, rename, and delete requests are persisted with encrypted parameters before provider submission; delete and uncertain retries require explicit command-ID confirmation.

## Configuration

The backend reads environment variables as a startup baseline and applies embedded SQLite migrations. Authenticated Web and Android settings store encrypted runtime overrides in SQLite and apply them without a restart; secret values are never returned by the settings API. Secrets remain in process memory and must not be placed in logs or committed files.

```text
MEDIA_HUB_ADDR=:8080
MEDIA_HUB_DATABASE_PATH=data/media-hub.db
MEDIA_HUB_PROBE_TIMEOUT=3s
MEDIA_HUB_SEARCH_TIMEOUT=15s
MEDIA_HUB_SOURCE_PROXY_URL=<optional-http-proxy-for-built-in-sources>
MEDIA_HUB_ASSRT_FILE_PROXY_URL=<optional-http-proxy-for-assrt-file-cdn>
MEDIA_HUB_SECURE_COOKIES=true
MEDIA_HUB_ENABLE_FIXTURES=false

MEDIA_HUB_ADMIN_PASSWORD=<initial-password-at-least-12-bytes>
MEDIA_HUB_DATA_ENCRYPTION_KEY=<base64-encoded-32-byte-key>

MEDIA_HUB_TMDB_ACCESS_TOKEN=<tmdb-read-access-token>
MEDIA_HUB_TMDB_URL=https://api.themoviedb.org/3

MEDIA_HUB_115_ACCESS_TOKEN=<115-open-api-token>
MEDIA_HUB_115_CLIENT_ID=<115-open-client-id>
MEDIA_HUB_115_MOVIE_DESTINATION_ID=<directory-id>
MEDIA_HUB_115_SERIES_DESTINATION_ID=<directory-id>
MEDIA_HUB_LOCAL_UPLOAD_ROOTS=/mnt/media/incoming,/mnt/media/staging

MEDIA_HUB_QMS_URL=<qmediasync-base-url>
MEDIA_HUB_QMS_API_KEY=<qmediasync-api-key>
MEDIA_HUB_QMS_ACCOUNT_ID=<qmediasync-account-id>
MEDIA_HUB_QMS_MOVIE_TARGET_PATH=<strm-target-path>
MEDIA_HUB_QMS_SERIES_TARGET_PATH=<strm-target-path>

MEDIA_HUB_EMBY_URL=<emby-base-url>
MEDIA_HUB_EMBY_PLAYBACK_URL=<qmediasync-emby302-internal-url>
MEDIA_HUB_EMBY_API_KEY=<emby-api-key>
MEDIA_HUB_EMBY_USER_ID=<emby-user-id>
MEDIA_HUB_EMBY_MOVIE_LIBRARY_ID=<library-id>
MEDIA_HUB_EMBY_SERIES_LIBRARY_ID=<library-id>

MEDIA_HUB_SOURCE_DIAN_URL=<adapter-base-url>
MEDIA_HUB_SOURCE_DIAN_TOKEN=<adapter-token>
MEDIA_HUB_SOURCE_FRAMEHDR_URL=<optional-official-base-url>
MEDIA_HUB_SOURCE_FRAMEHDR_ACCOUNT=<username>
MEDIA_HUB_SOURCE_FRAMEHDR_TOKEN=[REDACTED:Generic Password Field]
MEDIA_HUB_SOURCE_GIMY_URL=<adapter-base-url>
MEDIA_HUB_SOURCE_GIMY_TOKEN=<adapter-token>
MEDIA_HUB_SOURCE_GUANYING_URL=<adapter-base-url>
MEDIA_HUB_SOURCE_GUANYING_TOKEN=<adapter-token>
MEDIA_HUB_SOURCE_HDHIVE_URL=<adapter-base-url>
MEDIA_HUB_SOURCE_HDHIVE_TOKEN=<adapter-token>
MEDIA_HUB_SOURCE_JUYING_URL=<optional-official-base-url>
MEDIA_HUB_SOURCE_JUYING_AUTH_MODE=<web-or-developer>
MEDIA_HUB_SOURCE_JUYING_ACCOUNT=<username-or-app-id>
MEDIA_HUB_SOURCE_JUYING_TOKEN=[REDACTED:Generic Password Field]
MEDIA_HUB_SOURCE_MIKAN_URL=<adapter-base-url>
MEDIA_HUB_SOURCE_MIKAN_TOKEN=<adapter-token>
MEDIA_HUB_SOURCE_SIDHUB_URL=<adapter-base-url>
MEDIA_HUB_SOURCE_SIDHUB_TOKEN=<adapter-token>

MEDIA_HUB_WECOM_CORP_ID=<enterprise-id>
MEDIA_HUB_WECOM_SECRET=<application-secret>
MEDIA_HUB_WECOM_SEND_MODE=app
MEDIA_HUB_WECOM_AGENT_ID=<application-agent-id>
MEDIA_HUB_WECOM_TO_USER=@all
MEDIA_HUB_WECOM_CHAT_ID=
MEDIA_HUB_WECOM_URL=https://qyapi.weixin.qq.com
```

Integration URLs must be absolute HTTP(S) URLs without embedded credentials, query parameters, or fragments. When a TMDB token is set without `MEDIA_HUB_TMDB_URL`, the official API URL is used.

Resource adapters implement the normalized [search and transfer contract](docs/integrations/source-adapter.md). Mikan and Sidhub are built-in anonymous adapters. FrameHDR and Juying are built-in account adapters whose official URLs may be left empty. FrameHDR `ACCOUNT`/`TOKEN` are username/password. Juying `AUTH_MODE=web` uses username/password, while `AUTH_MODE=developer` uses App ID/API Key; legacy Juying credentials without `AUTH_MODE` remain developer mode. `MEDIA_HUB_SOURCE_PROXY_URL` optionally routes only built-in source HTTP clients through an unauthenticated HTTP(S) proxy; the legacy `MEDIA_HUB_MIKAN_PROXY_URL` remains a fallback. `MEDIA_HUB_ASSRT_FILE_PROXY_URL` optionally routes only Assrt subtitle file downloads; Assrt search stays direct. Neither source proxy nor the Assrt file proxy affects 115, TMDB, QMediaSync, Emby, WeCom, or contract adapters. Other sources use the HTTP adapter contract. Fixture search data is available only with explicit `MEDIA_HUB_ENABLE_FIXTURES=true` and never performs transfers.

Enterprise WeChat supports `app` delivery through a normal self-built application's `message/send` API using Agent ID and ToUser, plus legacy `appchat` delivery using Chat ID. Prefer encrypted Provider Settings over environment variables and verify a saved configuration with the fixed test-notification action. Unknown submission results are never retried automatically.

## Local Verification

One-command (works from any directory):

```bash
./scripts/test              # Android unit tests + debug APK + lint
./scripts/test web          # Vitest + lint + quality + build
./scripts/test backend      # go test ./...
./scripts/test all          # backend + web + android
./scripts/test android-apk  # also assembleDebugAndroidTest
./scripts/test android-ui   # instrumented UI tests (needs emulator)
```

Or run the pieces manually:

```bash
# Backend
go -C backend test ./...
go -C backend test -race ./...
go -C backend vet ./...

# Web
pnpm --dir web install --frozen-lockfile
pnpm --dir web test
pnpm --dir web lint
pnpm --dir web build

# Android (from repo root)
./android/gradlew -p android :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

## Private deployment

Release tags publish a multi-architecture private image to `ghcr.io/himym1/media-hub`. The image serves the Web client and `/api/v1` from one origin. See [private deployment](docs/deployment/private-deployment.md) for NAS layout, GHCR login, SQLite backup/restore, TLS, and Android release handling.

Do not commit credentials, cookies, API keys, `.env` files, NAS exports, SQLite databases, or generated APKs.

See the [roadmap](docs/development/roadmap.md) and [system design](docs/architecture/system-design.md).
