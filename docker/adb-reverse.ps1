# Redirige los puertos de los microservicios del PC al teléfono conectado por USB (adb reverse).
# Requiere: depuración USB, msHost=127.0.0.1 en gradle.properties y app recompilada.
# Vuelve a ejecutar este script si desconectas el cable o reinicias adb.
$ports = @(8081, 8082, 8083, 8084)
foreach ($p in $ports) {
    adb reverse "tcp:$p" "tcp:$p"
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
Write-Host "adb reverse list:"
adb reverse --list