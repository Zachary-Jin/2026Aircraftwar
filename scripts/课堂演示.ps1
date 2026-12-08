param([string]$Device)

$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
Push-Location $root
try {
    $sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android/Sdk' }
    $adb = Join-Path $sdk 'platform-tools/adb.exe'
    if (!(Test-Path -LiteralPath $adb)) { throw '请设置 ANDROID_HOME 为已安装的 SDK 路径。' }
    $env:ANDROID_HOME = $sdk
    $pandaJbr = Join-Path $env:LOCALAPPDATA 'Programs/AndroidStudioPanda/jbr'
    if (Test-Path "$pandaJbr/bin/java.exe") { $env:JAVA_HOME = $pandaJbr }

    $devices = @(& $adb devices | ForEach-Object { if ($_ -match '^(\S+)\s+device$') { $Matches[1] } })
    if (!$Device -and $devices.Count -eq 1) { $Device = $devices[0] }
    if (!$Device -or $Device -notin $devices) { throw "启动模拟器或连接真机后，用 -Device 指定设备。当前可用 $devices" }

    & .\gradlew.bat :core:test :app:assembleDebug
    if ($LASTEXITCODE) { throw '构建或内核回归失败，请查看上方日志。' }
    & $adb -s $Device install -r app/build/outputs/apk/debug/app-debug.apk
    if ($LASTEXITCODE) { throw 'APK 安装失败。' }
    & $adb -s $Device reverse tcp:8443 tcp:8443
    if ($LASTEXITCODE) { throw '设备端口转发失败。' }
    & $adb -s $Device shell am start -n edu.hitsz.aircraftwar/edu.hitsz.application.MainActivity
    if ($LASTEXITCODE) { throw '应用启动失败。' }
    Write-Host '本地榜可离线使用。服务启动后即可查看云榜，按 Ctrl+C 可结束服务。'
    & .\gradlew.bat :server:run
    if ($LASTEXITCODE) { throw '服务已退出，请检查端口 8443 或上方日志。' }
} finally {
    Pop-Location
}
