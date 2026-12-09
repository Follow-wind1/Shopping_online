
param(
  [ValidateSet('start','stop','status')]
  [string]$Action = 'status'
)

$ErrorActionPreference = 'Continue'

# 读取 scripts\local.env（KEY=VALUE），用于注入数据库口令等本机配置，文件不进仓库
$localEnv = Join-Path $PSScriptRoot 'local.env'
if (Test-Path $localEnv) {
  Get-Content $localEnv -Encoding UTF8 | ForEach-Object {
    $line = $_.Trim()
    if ($line -and -not $line.StartsWith('#') -and $line.Contains('=')) {
      $idx = $line.IndexOf('=')
      $k = $line.Substring(0, $idx).Trim()
      $v = $line.Substring($idx + 1).Trim()
      [Environment]::SetEnvironmentVariable($k, $v, 'Process')
    }
  }
}
try { [Console]::OutputEncoding = [System.Text.Encoding]::UTF8 } catch { }
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$Root      = Split-Path -Parent $ScriptDir
$Services  = Join-Path $ScriptDir 'services.txt'
$LogDir    = Join-Path $Root 'logs'
$RunDir    = Join-Path $Root '.run'
$PidFile   = Join-Path $RunDir 'pids.txt'

function Write-Title($text) {
  Write-Host ''
  Write-Host ('=' * 60) -ForegroundColor DarkGray
  Write-Host "  $text" -ForegroundColor Cyan
  Write-Host ('=' * 60) -ForegroundColor DarkGray
}
function Write-Ok($t)   { Write-Host "  [OK]   $t" -ForegroundColor Green }
function Write-Warn2($t){ Write-Host "  [提示] $t" -ForegroundColor Yellow }
function Write-Err2($t) { Write-Host "  [错误] $t" -ForegroundColor Red }

function Get-LanIps {
  Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue |
    Where-Object { $_.IPAddress -notlike '127.*' -and $_.IPAddress -notlike '169.254.*' } |
    Select-Object -ExpandProperty IPAddress
}

function Test-Port($port) {
  try {
    $c = New-Object System.Net.Sockets.TcpClient
    $r = $c.BeginConnect('127.0.0.1', [int]$port, $null, $null)
    $ok = $r.AsyncWaitHandle.WaitOne(400) -and $c.Connected
    $c.Close()
    return $ok
  } catch { return $false }
}

function Get-ServiceList {
  if (-not (Test-Path $Services)) { return @() }
  $list = @()
  foreach ($line in Get-Content $Services -Encoding UTF8) {
    $t = $line.Trim()
    if ($t -eq '' -or $t.StartsWith('#') -or $t -match '^rem') { continue }
    $parts = $t.Split('|')
    if ($parts.Count -lt 3) { continue }
    $list += [pscustomobject]@{
      Name = $parts[0].Trim()
      Port = [int]$parts[1].Trim()
      Spec = $parts[2].Trim()
    }
  }
  return $list
}

function Show-MySql {
  $svc = Get-Service -Name 'MySQL80' -ErrorAction SilentlyContinue
  if ($null -eq $svc) { Write-Warn2 '未找到 MySQL80 服务（若用其它实例，可忽略）'; return }
  if ($svc.Status -eq 'Running') { Write-Ok "MySQL80 正在运行（$($svc.StartType) 启动）" }
  else {
    Write-Warn2 "MySQL80 未运行，尝试启动……"
    try { Start-Service MySQL80; Write-Ok 'MySQL80 已启动' }
    catch { Write-Err2 'MySQL80 启动失败（需要管理员权限，或手动在服务里启动）' }
  }
}

function Show-Addresses {
  $ips = @(Get-LanIps)
  Write-Host ''
  Write-Host '  访问地址：' -ForegroundColor White
  Write-Host '    本机        : http://localhost:8080'
  foreach ($ip in $ips) {
    Write-Host "    局域网      : http://${ip}:8080    <-- 手机连同一个网络时用这个" -ForegroundColor Green
  }
  Write-Host '    手机热点模式: 电脑连上手机热点后，上面那个局域网地址同样可用'
  Write-Host '    不依赖网络  : adb reverse tcp:8080 tcp:8080 之后手机访问 http://localhost:8080'
}

function Do-Start {
  Write-Title '启动服务器'
  Show-MySql

  $list = @(Get-ServiceList)
  if ($list.Count -eq 0) {
    Write-Warn2 'scripts\services.txt 里还没有配置任何服务（后端模块尚未创建）。'
    Write-Warn2 '模块落地后，按文件里的示例格式填一行即可。'
    Show-Addresses
    return
  }

  if (-not (Test-Path $LogDir)) { New-Item -ItemType Directory -Path $LogDir | Out-Null }
  if (-not (Test-Path $RunDir)) { New-Item -ItemType Directory -Path $RunDir | Out-Null }
  Remove-Item $PidFile -ErrorAction SilentlyContinue

  $java = $env:JAVA_HOME
  if ($java) { $java = Join-Path $java 'bin\java.exe' } else { $java = 'java.exe' }
  if (-not (Test-Path $java) -and $java -ne 'java.exe') { $java = 'java.exe' }

  $started = @()
  foreach ($s in $list) {
    if (Test-Port $s.Port) { Write-Warn2 "$($s.Name) 端口 $($s.Port) 已被占用，跳过"; continue }
    if (-not $s.Spec.StartsWith('jar:')) { Write-Warn2 "$($s.Name) 暂只支持 jar 方式，跳过"; continue }
    $jar = Join-Path $Root ($s.Spec.Substring(4))
    if (-not (Test-Path $jar)) { Write-Err2 "$($s.Name) 找不到 jar：$jar（先执行构建）"; continue }

    $out = Join-Path $LogDir "$($s.Name).log"
    $err = Join-Path $LogDir "$($s.Name).err.log"
    $p = Start-Process -FilePath $java -ArgumentList @('-jar', "`"$jar`"", "--server.port=$($s.Port)") `
         -RedirectStandardOutput $out -RedirectStandardError $err -WindowStyle Hidden -PassThru `
         -WorkingDirectory $Root
    Add-Content -Path $PidFile -Value "$($s.Name)|$($p.Id)|$($s.Port)"
    $started += $s
    Write-Ok "$($s.Name) 已启动，PID=$($p.Id)，端口 $($s.Port)"
  }

  if ($started.Count -gt 0) {
    Write-Host ''
    Write-Host '  等待服务就绪……' -ForegroundColor White
    foreach ($s in $started) {
      $ok = $false
      for ($i = 0; $i -lt 60; $i++) {
        Start-Sleep -Milliseconds 1000
        if (Test-Port $s.Port) { $ok = $true; break }
      }
      if ($ok) { Write-Ok "$($s.Name) 端口已监听" } else { Write-Warn2 "$($s.Name) 60 秒内未监听，看日志：logs\$($s.Name).log" }
    }
  }
  Show-Addresses
  Write-Host ''
  Write-Host '  停止服务：双击 scripts\stop-server.bat' -ForegroundColor DarkGray
}

function Do-Stop {
  Write-Title '停止服务器'
  $stopped = 0
  if (Test-Path $PidFile) {
    foreach ($line in Get-Content $PidFile -Encoding UTF8) {
      $p = $line.Split('|')
      if ($p.Count -lt 3) { continue }
      $pidV = [int]$p[1]
      $proc = Get-Process -Id $pidV -ErrorAction SilentlyContinue
      if ($proc) {
        try { Stop-Process -Id $pidV -Force -ErrorAction Stop; Write-Ok "$($p[0]) 已停止（PID=$pidV）"; $stopped++ }
        catch { Write-Warn2 "$($p[0]) 停止失败，可能已退出" }
      } else {
        Write-Warn2 "$($p[0]) 进程已不存在"
      }
    }
  } else {
    Write-Warn2 '没有找到 .run\pids.txt（可能不是通过 start-server 启动的）'
  }

  foreach ($s in @(Get-ServiceList)) {
    if (Test-Port $s.Port) { Write-Warn2 "$($s.Name) 端口 $($s.Port) 仍在监听，可能被其它进程占用" }
  }
  Remove-Item $PidFile -ErrorAction SilentlyContinue
  Write-Host ''
  Write-Ok "已停止 $stopped 个服务（MySQL 保持运行；如需停止：服务里停 MySQL80）"
}

function Do-Status {
  Write-Title '服务器状态'
  Show-MySql
  $list = @(Get-ServiceList)
  if ($list.Count -eq 0) { Write-Warn2 'services.txt 为空：还没有配置后端服务'; Show-Addresses; return }
  Write-Host ''
  Write-Host ('  {0,-22} {1,-8} {2,-10} {3}' -f '服务', '端口', '监听', '健康检查') -ForegroundColor White
  foreach ($s in $list) {
    $up = Test-Port $s.Port
    $health = '-'
    if ($up) {
      try {
        $r = Invoke-WebRequest -Uri "http://127.0.0.1:$($s.Port)/actuator/health" -UseBasicParsing -TimeoutSec 3
        $health = 'UP'
      } catch { $health = '无 /actuator/health' }
    }
    Write-Host ('  {0,-22} {1,-8} {2,-10} {3}' -f $s.Name, $s.Port, $(if ($up) { '是' } else { '否' }), $health)
  }
  Show-Addresses
}

switch ($Action) {
  'start'  { Do-Start }
  'stop'   { Do-Stop }
  'status' { Do-Status }
}
Write-Host ''
