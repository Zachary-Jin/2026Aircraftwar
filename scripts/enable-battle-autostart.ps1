$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot
$studioJava = Join-Path $env:LOCALAPPDATA 'Programs/AndroidStudioPanda/jbr/bin/java.exe'

if ($env:JAVA_HOME) {
    $java = Join-Path $env:JAVA_HOME 'bin/java.exe'
} elseif (Test-Path -LiteralPath $studioJava) {
    $java = $studioJava
    $env:JAVA_HOME = Split-Path -Parent (Split-Path -Parent $java)
} else {
    $java = (Get-Command java.exe).Source
}

$javaw = Join-Path (Split-Path -Parent $java) 'javaw.exe'
if (!(Test-Path -LiteralPath $javaw)) { throw "Java launcher not found: $javaw" }

& (Join-Path $project 'gradlew.bat') -p $project :server:installDist --console plain
if ($LASTEXITCODE -ne 0) { throw 'Failed to build the battle server.' }

# Run the built server directly at sign-in so Gradle is only needed during setup.
$launchArgs = '-cp "server\build\install\server\lib\*" edu.hitsz.server.battle.BattleServer'
$startup = [Environment]::GetFolderPath('Startup')
$shortcutPath = Join-Path $startup 'AircraftWar Battle Server.lnk'
$shell = New-Object -ComObject WScript.Shell
$shortcut = $shell.CreateShortcut($shortcutPath)
$shortcut.TargetPath = $javaw
$shortcut.Arguments = $launchArgs
$shortcut.WorkingDirectory = $project
$shortcut.Save()

$network = [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties()
if ($network.GetActiveTcpListeners().Port -notcontains 8888) {
    $server = Start-Process -FilePath $javaw -ArgumentList $launchArgs -WorkingDirectory $project -WindowStyle Hidden -PassThru
    for ($attempt = 0; $attempt -lt 20; $attempt++) {
        if ($server.HasExited -or $network.GetActiveTcpListeners().Port -contains 8888) { break }
        Start-Sleep -Milliseconds 250
    }
    if ($server.HasExited -or $network.GetActiveTcpListeners().Port -notcontains 8888) {
        throw 'The battle server did not start listening on TCP port 8888.'
    }
}
Write-Host "Battle server startup shortcut: $shortcutPath"
