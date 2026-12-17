# Regenerate the Kotlin API models from the FinOS OpenAPI spec.
# Usage: ./scripts/gen-api.ps1 [-SpecUrl <url>] [-OutDir <dir>]
param(
    [string]$SpecUrl = $(if ($env:FINOS_OPENAPI_URL) { $env:FINOS_OPENAPI_URL } else { "https://finos.chinni.uk/api/openapi.json" }),
    [string]$OutDir = "app/src/main/java/com/finsure/mobile/api"
)

$ErrorActionPreference = "Stop"
$tmp = Join-Path $env:TEMP ("finos-kgen-" + [guid]::NewGuid().ToString("N"))

npx --yes @openapitools/openapi-generator-cli generate `
    -i $SpecUrl `
    -g kotlin `
    -o $tmp `
    --additional-properties=library=jvm-retrofit2,serializationLibrary=kotlinx_serialization,useCoroutines=true,packageName=com.finsure.mobile.api,modelPackage=com.finsure.mobile.api.model,apiPackage=com.finsure.mobile.api.service

New-Item -ItemType Directory -Force -Path (Join-Path $OutDir "model") | Out-Null
Copy-Item (Join-Path $tmp "src/main/kotlin/com/finsure/mobile/api/model/*.kt") (Join-Path $OutDir "model") -Force
Remove-Item -Recurse -Force $tmp

Write-Host "Regenerated models into $OutDir/model"
