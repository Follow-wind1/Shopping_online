@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion
title 二手交易平台 - 打包 APK

rem ===== 本机工具位置（换电脑时改这三行）=====
set "JAVA_HOME=D:\Dev\Java\jdk-21.0.13.1+2"
set "ANDROID_HOME=D:\Dev\Android\Sdk"
set "GRADLE_BIN=D:\Dev\Android\gradle\gradle-8.13\bin"
set "ADB=%ANDROID_HOME%\platform-tools\adb.exe"

set "ANDROID_SDK_ROOT=%ANDROID_HOME%"
set "PATH=%JAVA_HOME%\bin;%ANDROID_HOME%\platform-tools;%GRADLE_BIN%;%PATH%"

cd /d "%~dp0"

echo [1/3] 把 www 里的网页同步进安卓工程……
call npx cap copy android || goto :err

echo [2/3] 编译打包（首次会慢一些）……
cd android
call gradle assembleDebug --no-daemon || goto :err

echo [3/3] 复制 APK 到项目根目录……
copy /y "app\build\outputs\apk\debug\app-debug.apk" "..\..\二手交易平台-debug.apk" >nul
if errorlevel 1 goto :err

echo.
echo ============================================
echo  打包完成： 二手交易平台-debug.apk
echo  位置：%~dp0..\..\二手交易平台-debug.apk
echo ============================================

rem 有设备连着就顺手装上
"%ADB%" devices | findstr /r /c:"[0-9a-zA-Z]*[[:space:]]*device$" >nul
if not errorlevel 1 (
  echo.
  echo 检测到已连接手机，正在安装……
  "%ADB%" install -r "..\..\二手交易平台-debug.apk"
  if not errorlevel 1 (
    echo 安装成功，正在启动……
    "%ADB%" shell monkey -p com.snow.trade -c android.intent.category.LAUNCHER 1 >nul 2>&1
    echo 手机上应该已经打开了。
  )
)

echo.
pause
goto :eof

:err
echo.
echo [失败] 构建没有通过，把上面的报错发给我。
pause
exit /b 1
