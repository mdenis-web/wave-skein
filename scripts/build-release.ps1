# Builds the signed APK for GitHub Releases and checks its signature.
# Usage: powershell -ExecutionPolicy Bypass -File scripts/build-release.ps1
# The path of the key is in ~/.gradle/gradle.properties, see README.md. The script asks for its password.
param([switch]$AllowChanges)

$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
Set-Location $root

if (-not $AllowChanges -and (git status --porcelain)) {
    throw 'There are uncommitted changes. A release must match the code in the repository.'
}

$gradleFile = Get-Content app/build.gradle.kts -Raw
$version = [regex]::Match($gradleFile, 'versionName = "([^"]+)"').Groups[1].Value
$code = [regex]::Match($gradleFile, 'versionCode = (\d+)').Groups[1].Value
if (-not $version -or -not $code) { throw 'No version in app/build.gradle.kts.' }

# An old file must not be taken for a new one.
$output = 'app/build/outputs/apk/release'
if (Test-Path $output) { Remove-Item "$output/*.apk" }

$secret = Read-Host 'Password of the release key' -AsSecureString
if ($secret.Length -eq 0) { throw 'The password is empty.' }
$variables = 'ORG_GRADLE_PROJECT_waveskein.storePassword', 'ORG_GRADLE_PROJECT_waveskein.keyPassword'
try {
    # Gradle reads such variables as project properties, and they win over gradle.properties.
    $password = [Net.NetworkCredential]::new('', $secret).Password
    foreach ($name in $variables) { [Environment]::SetEnvironmentVariable($name, $password) }
    # The password must not stay in a waiting daemon or in the configuration cache on the disk.
    & ./gradlew.bat --no-daemon --no-configuration-cache assembleRelease
} finally {
    foreach ($name in $variables) { [Environment]::SetEnvironmentVariable($name, $null) }
    $password = $null
}
if ($LASTEXITCODE -ne 0) { throw 'The build failed, see the messages above.' }
$apk = "$output/app-release.apk"
if (-not (Test-Path $apk)) { throw 'The APK is not signed: set waveskein.storeFile and waveskein.keyAlias in ~/.gradle/gradle.properties.' }

$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA/Android/Sdk" }
$signer = Get-ChildItem "$sdk/build-tools/*/apksigner.bat" | Sort-Object { [version]$_.Directory.Name } | Select-Object -Last 1
if (-not $signer) { throw "No apksigner in $sdk/build-tools." }
$certificate = & $signer.FullName verify --print-certs $apk
if ($LASTEXITCODE -ne 0) { throw 'The signature is wrong.' }
if ($certificate -match 'CN=Android Debug') { throw 'The APK is signed with the debug key.' }
$fingerprint = [regex]::Match(($certificate -join "`n"), 'certificate SHA-256 digest: (\w+)').Groups[1].Value

New-Item -ItemType Directory -Force build/release | Out-Null
$file = "build/release/WaveSkein-$version.apk"
Copy-Item $apk $file -Force
# Without this file nobody can tell which line of the code a crash report means.
$mapping = "build/release/WaveSkein-$version-mapping.txt"
Copy-Item app/build/outputs/mapping/release/mapping.txt $mapping -Force
$hash = (Get-FileHash $file -Algorithm SHA256).Hash.ToLower()

Write-Host ''
Write-Host "Version:         $version ($code)"
Write-Host "Tag:             v$version"
Write-Host "File:            $(Join-Path $root $file)"
Write-Host "Mapping:         $(Join-Path $root $mapping)"
Write-Host "File SHA-256:    $hash"
Write-Host "Key fingerprint: $fingerprint"
