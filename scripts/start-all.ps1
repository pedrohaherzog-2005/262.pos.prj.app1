. "$PSScriptRoot/common.ps1"
Start-LabService eureka-server 8761
Start-LabService catalogo-servicos-service 8081
Start-LabService catalogo-servicos-service 8091
Start-LabService chamados-service 8082
Start-LabService api-gateway 8080
Wait-LabRoutes
Write-Host 'Pronto. Abra http://localhost:8080/swagger-ui.html'
