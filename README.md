# 在线二手交易平台

软件工程课程实践项目。系统以“支持订单溯源的二手交易平台”为业务背景，包含 Vue 3 前端、Spring Boot 微服务、统一 API 网关和 MySQL。项目也提供 Capacitor Android 壳工程。

## 当前架构

```text
Web 浏览器 ──> Nginx 静态站点 :8088 ──> API 网关 :8080 ──> 七个业务服务
Android App ────────────────────────────> API 网关 :8080
                                                     │
                                MySQL 五个 schema ────┘
```

| 服务 | 端口 | 主要职责 | 数据存储 |
|---|---:|---|---|
| gateway | 8080 | API 转发、JWT 校验、跨域 | 无 |
| user-service | 8081 | 用户、地址、卖家申请与后台用户管理 | `trade_user` |
| product-service | 8082 | 商品、审核、图片上传、评价与溯源关联 | `trade_product` |
| order-service | 8083 | 订单、库存联动、支付记录、订单状态与物流信息 | `trade_order` |
| payment-service | 8084 | 课程演示用模拟支付和退款 | 进程内存 |
| logistics-service | 8085 | 物流单与轨迹 | `trade_order` |
| aftersale-service | 8086 | 凭证、售后判定、退货与签收 | `trade_aftersale` |
| chat-service | 8087 | 会话和消息 | `trade_chat` |

商品、订单、售后和物流服务通过 HTTP 调用协作。服务使用独立进程和 API，但物流数据与订单数据共用 `trade_order` schema。支付服务是内存模拟器，重启后支付平台记录会清空。商品图片文件存放在 `uploads` 目录。代码中尚未接入 Nacos、Redis、RabbitMQ、MinIO、OpenFeign、Sentinel 或 Kubernetes。

## 使用 Docker Compose 启动

需要安装 Docker Desktop 并启用 Docker Compose。首次运行会构建八个 Java 服务和前端镜像，下载 MySQL 镜像，初次构建需要一些时间。

```powershell
Copy-Item .env.example .env
# 编辑 .env，修改数据库密码和 JWT_SECRET
docker compose up --build -d
docker compose ps
```

- Web 前端：`http://localhost:8088`
- API 网关：`http://localhost:8080`
- 首次启动会自动创建五个数据库 schema 和演示账号。演示账号密码均为 `123456`。
- MySQL 数据和上传文件保存在 Docker 命名卷中。停止服务使用 `docker compose down`。删除数据库和上传文件使用 `docker compose down -v`。

同一 Wi-Fi 或手机热点下的手机可以打开 `http://<电脑局域网 IPv4 地址>:8088` 使用 Web 前端。Android App 的服务器地址填写 `http://<电脑局域网 IPv4 地址>:8080`。手机热点重新开启后，若电脑获得了新地址，在 App 登录页打开“打不开、连不上？点这里设置服务器地址”，或进入“我的 - 服务器地址”，更新为新的 IP 并测试连接。服务器设置页面在网络不可用和未登录时也能打开。电脑可在 PowerShell 执行 `ipconfig` 查看连接手机热点的无线网卡 IPv4 地址。Windows 防火墙需要允许入站 TCP 8080 和 8088。

Compose 对外发布网关和前端端口，微服务端口和 MySQL 端口仅供 Compose 网络内部访问。演示用账号和本地密钥不适合公网部署。

## 本地开发

### 后端

需要 JDK 17、Gradle 8.x 和 MySQL 8。创建 `trade_user`、`trade_product`、`trade_order`、`trade_aftersale`、`trade_chat` 五个 schema，并配置各服务的 `DB_URL`、`DB_USER`、`DB_PASSWORD` 环境变量。Windows 下可运行 `scripts\start-server.bat`、`scripts\status.bat` 与 `scripts\stop-server.bat` 管理服务。脚本使用 `scripts\services.txt` 中列出的服务 JAR 路径。

服务支持环境变量覆盖数据库连接、JWT 密钥以及跨服务 URL。Docker 环境通过 Compose 服务名通信，本地进程默认连接 `127.0.0.1`。

### Web 前端

需要 Node.js 20 或更高版本。

```powershell
cd web
npm ci
npm run dev
npm run build
```

Vite 开发服务器运行在 `http://localhost:5173`，并把 `/api` 和 `/uploads` 转发到本机网关 `8080`。

### Android App

`mobile` 是 Capacitor Android 壳工程，加载 Web 构建产物。Windows 环境需按 `scripts\build-apk.bat` 配置的路径准备 JDK 21、Android SDK 与 Gradle 8.13。脚本会自动探测电脑局域网 IPv4，也可以显式传入服务器地址。IP 变化后可在 App 设置页修改，无需重新安装。

```powershell
scripts\build-apk.bat
scripts\build-apk.bat http://192.168.1.20:8080
```

## 售后与退货

1. 买家从已付款订单的「订单详情 → 申请售后」填写原因（1 至 300 字），附 1 至 4 张 JPG 或 PNG 图片，每张提交时不超过 3 MB。旧版仅文字申请会提示升级。历史工单可继续查看。
2. 客服或管理员在「我的 → 售后工作台 → 详情信息」核对商品明细、订单金额、物流及凭证。「查看聊天记录」只读展示交易双方在本订单及对应商品下的咨询，未绑定订单的同商品会话可能包含下单前或多次购买时的沟通。
3. 客服判定「仅退款」时直接退款，「驳回」恢复原订单状态。「退货退款」先进入待买家寄回。买卖双方自行核对退货地址。
4. 买家在「我的 → 售后与纠纷 → 我的申请」提交实际寄回的快递单号。单号只能提交一次，系统记录单号，未接入真实快递查询。
5. 原订单卖家在「卖 → 卖家售后」核对单号并收到商品后，点击「确认收到退货并退款」。模拟支付平台确认成功后，工单、订单和支付流水更新为已退款。售后期间请保持支付服务运行。

申请接口使用 multipart 表单（orderId、type、reason、重复的 images 文件字段）。凭证保存在售后库 refund_images 表中，按工单鉴权读取。退货阶段沿用工单状态 2，按 return_tracking_no 区分待寄回与待签收。升级时请同步更新网关和业务服务，保持 JWT_SECRET 一致。开发环境由 Hibernate update 增加表和可空列，已有库无需清空。聊天服务通过 AFTERSALE_SERVICE_URL 调用售后服务核对工单。

## 自动化检查

服务运行后可以经网关执行接口冒烟流程。脚本会检查登录授权、商品发布与浏览、订单、支付、售后、聊天和管理端等核心路径，并可生成 HTML 结果页。

```powershell
python scripts/smoke.py
python scripts/smoke.py http://192.168.1.20:8080 --html reports/smoke-report.html
python scripts/nfr_check.py
```

冒烟脚本需要演示账号和可写的图片上传目录。非功能脚本会创建演示商品并产生测试数据，请仅对课程演示环境运行。单元测试通过根 Gradle 工程执行 `gradle test`。

## 已知边界

- 当前 Docker Compose 体现容器打包、服务隔离、服务名寻址、健康检查和持久化卷，适合课程演示。项目未包含容器编排集群、服务发现平台或自动扩缩容。
- 支付采用进程内存模拟，服务重启后交易记录丢失，不是持久化支付系统。
- 多服务的跨服务业务操作依赖同步 HTTP 请求，尚未实现消息队列、完整分布式事务或补偿任务。
- 默认 JWT 密钥、数据库密码和演示账户仅为本地课堂环境设置。公网部署前应更换密钥与密码，并完善网络安全、日志、备份和监控配置。
