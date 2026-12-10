# Shopping_online · 支持订单溯源的二手交易平台

软件工程课程实践项目：一个支持「订单溯源」的二手交易平台，采用微服务架构 + MySQL 关系模型，同时提供 Web 端与可安装的安卓 App。

## 一、架构总览

```
        ┌──────────────┐        ┌───────────────────┐
        │  Web (Vue3)  │        │  Android (Capacitor)│
        └──────┬───────┘        └─────────┬─────────┘
               │        HTTP /api/**      │
               └────────────┬─────────────┘
                            ▼
                    ┌───────────────┐
                    │ API 网关 :8080 │  鉴权、路由、限流、跨域
                    └───────┬───────┘
        ┌───────────┬───────┼────────┬──────────┬───────────┐
        ▼           ▼       ▼        ▼          ▼           ▼
   用户服务     商品服务  订单服务  支付服务  物流服务    售后/聊天服务
   :8081       :8082    :8083    :8084     :8085      :8086/:8087
        │           │       │        │          │           │
        └───────────┴───────┴────────┴──────────┴───────────┘
                            ▼
              MySQL（按服务分 schema）· 逻辑外键
```

### 服务划分

| 服务 | 端口 | 职责 | 数据归属 |
|---|---|---|---|
| gateway | 8080 | 统一入口、JWT 校验、路由、限流 | — |
| user-service | 8081 | 注册登录、账号资料、收货地址、收藏、企业卖家申请与审核 | trade_user |
| product-service | 8082 | 商品上架/下架、搜索、详情与评价读取、溯源校验与关联维护 | trade_product |
| order-service | 8083 | 创建订单（地址快照、库存锁定）、撤销、订单查询、确认收货、评价、售出订单管理 | trade_order |
| payment-service | 8084 | 发起支付、接收支付结果、退款、支付记录维护 | trade_order |
| logistics-service | 8085 | 快递单号登记、物流状态更新、轨迹查询 | trade_order |
| aftersale-service | 8086 | 售后申请、客服判定、退款执行、售后取证 | trade_aftersale |
| chat-service | 8087 | 会话创建、消息收发、按商品或订单查询会话 | trade_chat |

### 角色

| 角色 | role | 能做什么 |
|---|---|---|
| 普通用户 | 0 | 买卖商品、下单支付、售后、聊天 |
| 企业卖家 | 1 | 普通用户能力 + 上架企业商品 |
| 平台客服 | 2 | 售后工单、查看订单与聊天记录、判定退款 |
| 平台管理员 | 3 | 审核企业卖家申请、审核商品上架、强制下架、查看用户 |

## 二、目录结构

```
Shopping_online/
├─ scripts/             启停脚本（start-server / stop-server / status）
├─ mobile/              Capacitor 安卓壳工程（当前为自检页，后续接入 web 构建产物）
├─ gateway/             网关（待建）
├─ user-service/        用户服务（待建）
├─ product-service/     商品服务（待建）
├─ order-service/       订单服务（待建）
├─ payment-service/     支付服务（待建）
├─ logistics-service/   物流服务（待建）
├─ aftersale-service/   售后客服服务（待建）
├─ chat-service/        聊天服务（待建）
├─ common/              公共 DTO / 异常 / 工具（待建）
└─ web/                 前端 Vue 3（待建）
```

> 本仓库只放代码与脚本；需求文档、设计文档、UML 工程等资料不进仓库。

## 三、本地运行

### 1. 环境要求

| 组件 | 版本 | 说明 |
|---|---|---|
| JDK | 17（后端）/ 21（安卓构建） | 后端用 17；Capacitor 7 的安卓库要求 21 |
| Node.js | 20+ | 前端与 Capacitor |
| MySQL | 8.0 | 已注册为 Windows 服务 `MySQL80` |
| Android SDK | platform 35 + build-tools 35.0.0 | 出 APK 用 |
| Gradle | 8.13 | 后端与安卓构建 |

### 2. 启动后端

```bat
scripts\start-server.bat    :: 启动全部服务（先检查 MySQL，再逐个拉起并做健康检查）
scripts\status.bat          :: 查看端口与 /actuator/health
scripts\stop-server.bat     :: 按 PID 停止全部服务
```

服务清单写在 `scripts/services.txt`，每行一个：`服务名|端口|jar:相对路径`。后端模块落地后填进去即可。

启动完成后脚本会打印**局域网地址**，手机与电脑在同一网络（含手机热点）时用这个地址访问。

### 3. 打包安卓 App

```bat
cd mobile
双击 打包APK.bat
```

产物：`mobile/android/app/build/outputs/apk/debug/app-debug.apk`；手机连上 USB 调试时会自动安装并启动。

如果手机与电脑不方便同网，可用 USB 兜底：

```bat
adb reverse tcp:8080 tcp:8080
:: App 里的服务器地址填 http://localhost:8080
```

### 4. 演示网络方案

| 场景 | 做法 |
|---|---|
| 教室/宿舍同一 Wi-Fi | 手机填 `http://<电脑局域网IP>:8080` |
| 手机开热点、电脑连热点 | 同上（电脑会拿到 192.168.x.x，`status.bat` 里有打印） |
| 需要外网访问 | 内网穿透（cloudflared / cpolar 等），只映射网关 8080 一个端口 |

## 四、开发约定

- 提交信息：`feat(user): 注册登录与 JWT 签发`、`fix(order): 修复重复提交`、`chore(ci): 接入构建流水线`
- 分支：`main` 保持可运行；功能在 `feat/xxx` 分支开发后合并
- 每个服务独立模块、独立端口、独立数据 schema；**跨服务只存对方主键，不建物理外键**
- 敏感配置走环境变量或 `application-local.yml`（已在 `.gitignore` 中排除）

## 五、进度

- [x] 环境准备：JDK 17/21、Android SDK、Gradle、MySQL
- [x] 需求与设计文档（在仓库外）
- [x] 安卓壳工程跑通（可打包、可安装）
- [x] 启停脚本
- [ ] 后端服务骨架
- [ ] 前端 Vue 工程
- [ ] 各业务用例实现

## 数据库初始化（MySQL 8）

五个 schema 按服务划分，服务之间只存逻辑外键：

```sql
CREATE DATABASE trade_user      DEFAULT CHARACTER SET utf8mb4;
CREATE DATABASE trade_product   DEFAULT CHARACTER SET utf8mb4;
CREATE DATABASE trade_order     DEFAULT CHARACTER SET utf8mb4;
CREATE DATABASE trade_aftersale DEFAULT CHARACTER SET utf8mb4;
CREATE DATABASE trade_chat      DEFAULT CHARACTER SET utf8mb4;

CREATE USER 'trade_app'@'localhost' IDENTIFIED BY 'Trade@2026';
GRANT ALL PRIVILEGES ON trade_user.*      TO 'trade_app'@'localhost';
GRANT ALL PRIVILEGES ON trade_product.*   TO 'trade_app'@'localhost';
GRANT ALL PRIVILEGES ON trade_order.*     TO 'trade_app'@'localhost';
GRANT ALL PRIVILEGES ON trade_aftersale.* TO 'trade_app'@'localhost';
GRANT ALL PRIVILEGES ON trade_chat.*      TO 'trade_app'@'localhost';
FLUSH PRIVILEGES;
```

连接串写在各服务 `application.yml`，可用环境变量覆盖：`DB_URL`、`DB_USER`、`DB_PASSWORD`、`DB_DRIVER`、`DB_DIALECT`
（开发期未装 MySQL 时也可改用 H2：把驱动换回 `org.h2.Driver`、方言换回 `org.hibernate.dialect.H2Dialect`）。

## 前端（web/）

Vue 3 + Vite，纯手写样式（无 UI 框架），开发时 `/api` 由 Vite 代理到网关 8080。

```bash
cd web
npm install
npm run dev        # http://localhost:5173
npm run build      # 产物在 web/dist
```

页面：首页（搜索/筛选/分页）、商品详情（溯源标识、评价、下单、联系卖家）、登录注册、
我的订单、订单详情（支付/撤销/发货/确认收货/评价/申请售后/物流轨迹）、卖家中心、发布商品、
个人中心（资料/改密/地址簿/企业卖家申请）、消息与聊天、售后工作台（客服）、管理台（管理员）。

开发环境下支持 `?demo=用户名:密码` 自动登录，例如
`http://localhost:5173/?demo=buyer01:123456#/orders`（生产构建不包含该入口）。

## 移动端（mobile/）

Capacitor 7 壳工程，直接加载 `web/dist` 的同一套页面，App ID `com.snow.trade`。

```bat
scriptsuild-apk.bat                       :: 默认 API 指向 http://10.111.188.97:8080
scriptsuild-apk.bat http://192.168.1.7:8080
adb install -r mobilendroidppuild\outputspk\debugpp-debug.apk
```

说明：
- 需要 JDK 21（Capacitor 7 的安卓库要求）与本地 Gradle 8.13，脚本里已写死路径；
- `mobile/android/local.properties` 记录本机 SDK 路径（不入库）；
- 清单开启了 `usesCleartextTraffic`，允许真机访问局域网内的 http 网关；
- 手机与电脑需在同一网络（可开热点让电脑连手机），网关 8080 对外，其余端口仅回环。

## 演示账号

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| admin | 123456 | 平台管理员（商品审核、企业卖家审核、用户封禁） |
| kefu | 123456 | 平台客服（售后工作台） |
| seller01 / seller02 | 123456 | 企业卖家 |
| buyer01 | 123456 | 普通用户 |

## 自动化测试（可现场演示）

一键跑完整接口自动化冒烟，并自动生成可视化报告：

1. 先启动服务：双击 `scripts/start-server.bat`（8 个服务，等待终端出现 8 行 `pid ... port ...`）；
2. 再双击 `scripts/run-test.bat`：脚本会经网关执行 27 项断言（登录鉴权、商品浏览、上传与发布、
   交易主链路、售后、聊天、管理端），跑完自动用浏览器打开 `reports/smoke-report.html`。

报告长这样：绿色横幅显示“全部 27 项断言通过”，四张卡片给出总数/通过/失败/通过率，
下面按 7 个测试组逐条列出 PASS/FAIL（失败项会标红并给出后端返回的 message）。
命令行窗口同时打印同样的 `[PASS] / [FAIL]` 行，两屏对照讲解即可。

也可以手动执行、指定别的后端地址：

```bash
python scripts/smoke.py                                  # 默认 http://127.0.0.1:8080
python scripts/smoke.py http://192.168.1.20:8080         # 手机/局域网
python scripts/smoke.py --html reports/smoke-report.html # 额外产出 HTML 报告
```

退出码为 0 表示全部通过，可直接接入 CI；失败时退出码为 1。

## 里程碑

- M1 后端多模块骨架与网关路由
- M2 用户服务（注册登录、资料、地址簿、收藏、企业卖家申请与审核）
- M3 商品服务（上架、审核、搜索、详情、评价、库存锁定）
- M4 订单与支付（下单锁库存、支付、发货、确认收货、撤销）
- M5 物流、售后、聊天服务，订单接入 MySQL 与物流回写
- M6 Web 前端（Vue3 商城 + 管理台）
- M7 Capacitor 移动端（复用 web 产物，一键出 APK）
