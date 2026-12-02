# 壳工程（Capacitor 最小可运行版）

用途：验证「本地网页 → 安卓 APK → 装到手机能跑」这条链路，之后把真正的业务页面放进 `www` 即可。

## 目录说明

```
app-shell/
├─ www/index.html          页面源码（改这里）
├─ capacitor.config.json   应用配置（包名 com.snow.trade、应用名）
├─ android/                自动生成的安卓工程（不要手改，除非要改权限/图标）
└─ 打包APK.bat             一键打包（并自动装到已连接的手机）
```

## 常用命令

| 想做的事 | 怎么做 |
|---|---|
| 改完页面重新打包 | 双击 `打包APK.bat` |
| 只把网页同步进安卓工程 | `npx cap copy android` |
| 电脑上先看效果 | 用浏览器直接打开 `www/index.html` |
| 看手机日志 | `adb logcat \| findstr com.snow.trade` |

## 打包产物

- `app-shell/android/app/build/outputs/apk/debug/app-debug.apk`
- 打包脚本会自动复制一份到项目根目录：`二手交易平台-debug.apk`（可直接发给别人装）

## 环境要求（本机已配好）

- JDK 21：`D:\Dev\Java\jdk-21.0.13.1+2`（Capacitor 7 的安卓库要求 Java 21）
- Android SDK：`D:\Dev\Android\Sdk`（platform 35 + build-tools 35.0.0）
- Gradle 8.13：`D:\Dev\Android\gradle\gradle-8.13`
- 手机开「USB 调试 + USB 安装」，连上后 `adb devices` 能看到设备

## 以后接真实项目时

1. 用 Vite 建前端工程，`npm run build` 产出 `dist/`
2. 把 `capacitor.config.json` 的 `webDir` 改成 `dist`
3. `npm i @capacitor/core @capacitor/cli @capacitor/android` 后 `npx cap sync android`
4. 还是双击 `打包APK.bat` 出包
