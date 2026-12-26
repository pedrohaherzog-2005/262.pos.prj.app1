. "$PSScriptRoot/common.ps1"
foreach ($port in 8080,8082,8091,8081,8761) { Stop-LabService $port }
