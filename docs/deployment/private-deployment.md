# Media Hub 私有部署

Media Hub 以一个镜像部署：Go API 同源提供 Web 静态资源，SQLite 和 Android release 文件保留在宿主机持久目录。

## 目录

```text
/volume1/docker/media-hub/
  compose.yaml
  compose.mikan-egress.yaml
  .env                 # mode 0600, never commit
  data/media-hub.db
  releases/latest.json
  releases/media-hub-<versionCode>.apk
  releases/desktop-latest.json
  releases/media-hub-<versionCode>.exe
  releases/desktop-darwin-latest.json
  releases/media-hub-<versionCode>.dmg
  tunnel/id_ed25519    # mode 0600, never commit
  backups/
```

容器只发布到 `127.0.0.1:18080`。DSM 反向代理将一个 HTTPS 域名转发到该端口；Web、API 和 APK 下载保持同源。

首次启动前，从源码 checkout 执行 `deploy/install-layout.sh /volume1/docker/media-hub`，或手工复制部署文件并创建目录。脚本会设置严格目录权限，并把 SQLite 目录分配给容器 UID/GID `65532`；只有 NAS 明确需要其他映射时才覆盖 `MEDIA_HUB_UID` 和 `MEDIA_HUB_GID`。

## 首次配置

1. 在 NAS 本地使用仅具备 `read:packages` 的 GitHub token 登录 GHCR：

   ```sh
   printf '%s' "$GHCR_READ_TOKEN" | docker login ghcr.io -u himym1 --password-stdin
   ```

2. 从 `backend/.env.example` 创建服务器本地 `.env`。生产至少设置：

   ```text
   MEDIA_HUB_SECURE_COOKIES=true
   MEDIA_HUB_ADMIN_PASSWORD=<one-time bootstrap password, 12+ bytes>
   MEDIA_HUB_DATA_ENCRYPTION_KEY=<base64 AES-256 key>
   MEDIA_HUB_ENABLE_FIXTURES=false
   ```

   密码只用于首次初始化；数据库已有管理员后可以从 `.env` 删除。加密密钥必须长期保留，否则无法恢复加密的 provider 凭据和 workflow payload。

   内置资源源需要独立代理时，在生产 `.env` 中启用可选覆盖文件；该设置只影响蜜柑、Sidhub、FrameHDR、聚影等内置源的 HTTP 客户端：

   ```text
   COMPOSE_FILE=compose.yaml:compose.mikan-egress.yaml
   MEDIA_HUB_SOURCE_PROXY_URL=http://mikan-egress:17898
   MEDIA_HUB_MIKAN_EGRESS_SSH_HOST=<egress-ssh-host>
   MEDIA_HUB_MIKAN_EGRESS_SSH_PORT=2222
   MEDIA_HUB_MIKAN_EGRESS_SSH_USER=root
   ```

   `install-layout.sh` 会安装覆盖文件并创建 mode `0700` 的 `tunnel/`。把专用 SSH 私钥安装为 `tunnel/id_ed25519`、mode `0600`，不要输出或提交它。覆盖文件在 Media Hub 默认网络中运行 `mikan-egress`，并等待隧道健康后启动 Media Hub，因此不依赖其他 Compose 项目或外部网络。代理必须是无凭据的 HTTP(S) URL；不要把全局 `HTTP_PROXY` / `HTTPS_PROXY` 注入 Media Hub。Assrt 搜索走直连；字幕文件站若从容器直连会被重置，需要单独的 `MEDIA_HUB_ASSRT_FILE_PROXY_URL`（容器能访问的 HTTP 混合端口，例如 Clash `:7890`），不要复用 `mikan-egress`。

   内置 STRM（`workflow.syncMode=builtin`）需要把 Emby 正在扫描的 STRM 根目录挂进 Media Hub。生产 NAS 已确认：

   ```text
   宿主机: /volume2/media/115-strm
   QMS / Media Hub 容器: /media
   Emby 容器: /media3/115-strm   # /volume2/media -> /media3
   子目录: 电影/  电视剧/
   STRM URL 基址: https://media.himym.us.ci
   播放重定向: 同源 GET /115/url/video{ext}?pickcode=&userid=
   ```

   启用覆盖文件，不要改默认 `compose.yaml`：

   ```text
   COMPOSE_FILE=compose.yaml:compose.strm.yaml
   MEDIA_HUB_STRM_HOST_PATH=/volume2/media/115-strm
   MEDIA_HUB_STRM_ROOT_MOUNT=/media
   MEDIA_HUB_STRM_BASE_URL=https://media.himym.us.ci
   ```

   也可与蜜柑出口叠加：`compose.yaml:compose.mikan-egress.yaml:compose.strm.yaml`。覆盖文件默认不写 `MEDIA_HUB_STRM_SYNC_MODE`；只要基址和挂载都在，就按 builtin 处理。显式设置 `MEDIA_HUB_STRM_SYNC_MODE=qmediasync` 可回滚。新写入的 `.strm` 指向 Media Hub `/115/url/`；存量文件要等一次全量库同步才会改写。QMS 容器只在回滚时需要。

   Android从Emby媒体库进入Media3时，可将播放重定向解析交给QMediaSync内置的`emby302`内网端口：

   ```text
   MEDIA_HUB_EMBY_PLAYBACK_URL=http://<qmediasync-nas-address>:<mapped-8095-port>
   ```

   该值是部署级路由，不进入加密Provider Settings。普通`MEDIA_HUB_EMBY_URL`继续负责媒体库、详情和播放进度；playback URL只用于读取`/Videos/{id}/stream`的外部HTTPS重定向头。Media Hub和QMediaSync都不应向Media Hub代理视频字节。升级部署文件后，用`docker compose config`和`docker inspect media-hub`确认变量实际进入容器环境。

   QMediaSync `v0.14.23` 对空 body `PlaybackInfo` 请求存在兼容问题时，使用仓库自带的 [`qmediasync-compat`](../../deploy/qmediasync-compat/README.md) sidecar 补充最小 `{}` 请求体。不要重新部署已被真实请求证伪的 GET 二进制补丁；sidecar 的路径拼接、部署门禁和回滚步骤以该文档为准。

   聚影官方源支持两种认证模式：`web` 使用站点用户名/密码并在服务端维护短期 Cookie/token 会话；`developer` 使用 App ID/API Key。建议通过加密 Provider Settings 配置。若使用 `.env` 启动基线，则设置 `MEDIA_HUB_SOURCE_JUYING_AUTH_MODE=web|developer`、`..._ACCOUNT` 和 `..._TOKEN`；历史凭据未设置 mode 时继续按 `developer` 解释。显式切换 mode 会清空旧模式凭据，防止密码与 API Key 互相复用。

企业微信通知支持两种发送模式。`app` 复用普通自建应用，通过 `message/send` 使用 Corp ID、Secret、Agent ID 和 ToUser；`appchat` 继续兼容通过 Chat ID 调用 `appchat/send` 的历史配置。生产优先在加密 Provider Settings 中配置并使用“发送测试通知”验收；`.env` 启动基线可设置 `MEDIA_HUB_WECOM_SEND_MODE=app|appchat`，自建应用模式还需 `MEDIA_HUB_WECOM_AGENT_ID` 和 `MEDIA_HUB_WECOM_TO_USER`。测试请求结果未知时不会自动重发。

3. 先备份，再拉取固定版本：

   ```sh
   ./backup.sh
   MEDIA_HUB_IMAGE_TAG=0.9.0 docker compose pull
   MEDIA_HUB_IMAGE_TAG=0.9.0 docker compose up -d
   docker compose ps
   curl --fail http://127.0.0.1:18080/api/v1/health
   ```

不要使用 `latest`。升级时先记录旧 tag 并备份 SQLite。回滚应用镜像可以恢复旧 tag；如果新版本执行了不向后兼容的迁移，使用 `restore.sh` 恢复对应数据库快照。

## Android release

GitHub tag workflow 生成签名 APK 和 `latest.json`。将两者放入 `releases/`，文件名保持 `media-hub-<versionCode>.apk`。App 使用 Bearer 会话下载，验证声明的大小和 SHA-256 后交给 Android Package Installer；系统仍要求用户确认，并需要为 Media Hub 授予“安装未知应用”权限。

同一个 APK 和 `latest.json` 也会附到对应 tag 的 GitHub Release，供手机或 Android TV 首次安装时直接下载；手机与 TV 共用一个 APK。上传失败不阻断 NAS 部署，可用 `workflow_dispatch` 的 `skip_image=true` 补传。

Android 签名密钥只保存在 GitHub Actions secrets 和离线备份中，不能提交到仓库或放入 Docker 镜像。所有后续 APK 必须使用同一签名密钥。

## Desktop release

`desktop-windows` 和 `desktop-macos` workflow 在 `v*.*.*` tag 上分别构建 NSIS 和 DMG，再写入 NAS：`desktop-latest.json` + `media-hub-<versionCode>.exe`，以及 `desktop-darwin-latest.json` + `media-hub-<versionCode>.dmg`。客户端用 Web 会话检查 `/api/v1/client/desktop/releases/latest?platform=windows|darwin`，下载后校验大小和 SHA-256。Windows 会静默运行安装器；macOS 打开磁盘映像，需要把应用拖到「应用程序」。安装或替换期间应用会退出。

不要把 GitHub Release 上的安装包当成应用内更新源；仓库是私有的，客户端只走同源鉴权下载。macOS 包默认未公证，第一次打开可能需要右键打开。

## 验收

- 先验证登录、Web/API 同源、115 授权状态和只读 provider 状态。
- 再验证真实搜索（蜜柑/Sidhub 内置或已部署的合同适配器）、单次转存、QMediaSync、Emby 可播放性、订阅调度和未知态恢复。
