param([switch]$Tests)
$ErrorActionPreference = 'Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $version = python scripts/eclosia-version.py
    if ($LASTEXITCODE -ne 0) { throw 'Invalid version.properties' }
    if (-not (Test-Path -LiteralPath keystore.properties)) {
        throw 'Configure keystore.properties with the persistent Eclosia signing key first.'
    }
    if ($Tests) {
        & .\gradlew.bat :app:testReleaseUnitTest --tests '*EclosiaVersionTest' --tests '*UpdatePromptRulesTest' --tests '*UpdateApkFilesTest' --tests '*UpdateApkSelectionTest' --tests '*PrivilegedAccessRulesTest' --tests '*NavAvailabilityTest' --tests '*EclosiaBrowserTest' --console=plain
        if ($LASTEXITCODE -ne 0) { throw 'Update tests failed' }
    }
    & .\gradlew.bat :app:assembleRelease --console=plain
    if ($LASTEXITCODE -ne 0) { throw 'Release build failed' }
    $apk = "dist/eclosia-$version-arm64.apk"
    New-Item -ItemType Directory -Force dist | Out-Null
    Copy-Item -LiteralPath app/build/outputs/apk/release/app-release.apk -Destination $apk
    $hash = (Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash.ToLowerInvariant()
    "$hash  $(Split-Path $apk -Leaf)" | Set-Content "dist/SHA256SUMS" -Encoding ascii
    Write-Output "Built $apk"
} finally {
    Pop-Location
}
