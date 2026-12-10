$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot
$port = if ($env:SERVER_PORT) { [int]$env:SERVER_PORT } else { 8443 }
$healthUrl = "https://localhost:$port/health"

function Test-CloudReady {
    $cert = Join-Path $project 'server/build/demo-tls/res/raw/demo_ca.cer'
    if (!(Test-Path -LiteralPath $cert)) { return $false }

    # curl 使用 PEM 格式，信任范围仅限本项目生成的证书。
    $pem = [IO.Path]::GetTempFileName()
    try {
        $base64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes($cert), 'InsertLineBreaks')
        [IO.File]::WriteAllText($pem, "-----BEGIN CERTIFICATE-----`n$base64`n-----END CERTIFICATE-----`n")
        $json = & "$env:SystemRoot/System32/curl.exe" --noproxy '*' --cacert $pem --silent --fail --max-time 3 $healthUrl
        if ($LASTEXITCODE -ne 0) { return $false }
        return (($json | ConvertFrom-Json).status -eq 'up')
    } catch {
        return $false
    } finally {
        Remove-Item -LiteralPath $pem
    }
}

function Connect-Devices {
    $sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA/Android/Sdk" }
    $adb = Join-Path $sdk 'platform-tools/adb.exe'
    if (!(Test-Path -LiteralPath $adb)) {
        Write-Warning '找不到 adb，请检查 ANDROID_HOME。电脑上的云榜仍可启动。'
        return
    }
    $lines = & $adb devices
    if ($LASTEXITCODE -ne 0) {
        Write-Warning '读取设备列表失败。设备就绪后再运行一次本脚本即可接通。'
        return
    }
    $devices = @($lines | ForEach-Object { if ($_ -match '^(\S+)\s+device\s*$') { $Matches[1] } })
    if ($devices.Count -eq 0) { Write-Host '当前没有在线设备。打开模拟器后再双击一次即可接通。' }
    foreach ($serial in $devices) {
        & $adb -s $serial reverse tcp:8443 "tcp:$port" | Out-Null
        if ($LASTEXITCODE -eq 0) { Write-Host "已为 $serial 设置云榜转发。" }
        else { Write-Warning "$serial 转发失败，请检查设备连接后重试。" }
    }
}

Connect-Devices
if (Test-CloudReady) {
    Write-Host '云榜已经运行。应用中打开「排行榜 → 云榜」即可查看。'
    exit 0
}

$listener = [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners()
if ($listener.Port -contains $port) {
    throw "端口 $port 已被占用，但本项目的 HTTPS 健康检查没有通过。若服务刚开始启动，请稍后重试。"
}

$pandaJbr = "$env:LOCALAPPDATA/Programs/AndroidStudioPanda/jbr"
if (Test-Path "$pandaJbr/bin/java.exe") { $env:JAVA_HOME = $pandaJbr }
Push-Location $project
try {
    Write-Host '正在启动云榜。使用期间保持此窗口打开，按 Ctrl+C 可停止服务。'
    & .\gradlew.bat :server:run --console plain | ForEach-Object {
        Write-Host $_
        if ($_ -match 'Started ServerApplication in ') {
            if (Test-CloudReady) { Write-Host '云榜已就绪。应用中打开「排行榜 → 云榜」即可查看。' }
            else { Write-Warning "服务已启动，但 $healthUrl 检查失败。请查看上方服务日志。" }
        }
    }
    if ($LASTEXITCODE -ne 0) { throw '云榜启动失败或已停止，请查看上方日志。' }
} finally {
    Pop-Location
}
