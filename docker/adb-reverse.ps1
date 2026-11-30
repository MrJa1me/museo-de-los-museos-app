# Redirige los puertos de los microservicios del PC al teléfono conectado por USB (adb reverse).
# Requiere: depuración USB, msHost=127.0.0.1 en gradle.properties y app recompilada.
# Vuelve a ejecutar este script si desconectas el cable o reinicias adb.

function Get-AdbPath {
    if ($env:ADB -and (Test-Path -LiteralPath $env:ADB)) { return $env:ADB }
    $candidatos = @(
        (Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"),
        (Join-Path $env:USERPROFILE "AppData\Local\Android\Sdk\platform-tools\adb.exe")
    )
    if ($env:ANDROID_HOME) {
        $candidatos = @(Join-Path $env:ANDROID_HOME "platform-tools\adb.exe") + $candidatos
    }
    if ($env:ANDROID_SDK_ROOT) {
        $candidatos = @(Join-Path $env:ANDROID_SDK_ROOT "platform-tools\adb.exe") + $candidatos
    }
    foreach ($ruta in $candidatos) {
        if ($ruta -and (Test-Path -LiteralPath $ruta)) { return (Resolve-Path -LiteralPath $ruta).Path }
    }
    return $null
}

$adb = Get-AdbPath
if (-not $adb) {
    Write-Error @"
No se encontró adb.exe. Opciones:
  1) En esta terminal (solo sesión actual):
     `$env:PATH += `";$env:LOCALAPPDATA\Android\Sdk\platform-tools`"
  2) Ruta explícita:
     `$env:ADB = `"$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe`"
  Luego vuelve a ejecutar: .\docker\adb-reverse.ps1
"@
    exit 1
}

Write-Host "Usando: $adb"
& $adb devices

$ports = @(8081, 8082, 8083, 8084)
foreach ($p in $ports) {
    & $adb reverse "tcp:$p" "tcp:$p"
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
Write-Host "adb reverse list:"
& $adb reverse --list