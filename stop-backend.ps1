# Arrête tous les microservices RévisIA (processus java lancés depuis les jars du projet).
Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" |
    Where-Object { $_.CommandLine -match "(config|discovery|gateway|auth|course|quiz|attempt|ai)-service-1\.0\.0\.jar" } |
    ForEach-Object {
        Stop-Process -Id $_.ProcessId -Force
        Write-Host "Arrêté : $($Matches[0])"
    }
