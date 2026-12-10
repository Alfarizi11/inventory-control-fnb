$ErrorActionPreference = 'Stop'
$defaults = @{
    DB_URL = 'jdbc:mysql://localhost:3306/fnb_inventory?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
    DB_USERNAME = 'root'
    DB_PASSWORD = ''
    APP_PASSWORD_SUPERADMIN = 'Halo123'
    APP_PASSWORD_WAREHOUSE = 'Halo123'
    APP_PASSWORD_PURCHASING = 'Halo123'
    APP_PASSWORD_CASHIER = 'Halo123'
    APP_PASSWORD_MANAGER = 'Halo123'
    SESSION_COOKIE_SECURE = 'false'
}
foreach ($key in $defaults.Keys) {
    $currentValue = [System.Environment]::GetEnvironmentVariable($key, 'Process')
    $replaceLegacyValue = ($key -eq 'DB_URL' -and $currentValue -like 'jdbc:postgresql:*') `
        -or ($key -eq 'DB_USERNAME' -and $currentValue -eq 'fnb_app') `
        -or ($key -eq 'DB_PASSWORD' -and $currentValue -eq 'fnb_local_password')
    if ([string]::IsNullOrWhiteSpace($currentValue) -or $replaceLegacyValue) {
        [System.Environment]::SetEnvironmentVariable($key, $defaults[$key], 'Process')
    }
}

Push-Location $PSScriptRoot
try {
    & mvn clean spring-boot:run
    exit $LASTEXITCODE
}
finally {
    Pop-Location
}
