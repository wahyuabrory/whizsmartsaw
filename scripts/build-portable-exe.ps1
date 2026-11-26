$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $projectRoot

$javaHome = if ($env:JAVA_HOME) { $env:JAVA_HOME } else { Join-Path $env:LOCALAPPDATA "Programs\jdk-21" }
$mavenHome = if ($env:MAVEN_HOME) { $env:MAVEN_HOME } else { Join-Path $env:LOCALAPPDATA "Programs\apache-maven-3.9.9" }
$env:Path = "$javaHome\bin;$mavenHome\bin;$env:Path"

Write-Output "1. Menjalankan mvn clean package..."
& mvn clean package
if ($LASTEXITCODE -ne 0) { throw "Build Maven gagal." }
Remove-Item -Path (Join-Path $projectRoot "dependency-reduced-pom.xml") -Force -ErrorAction SilentlyContinue

$jpackageExe = Join-Path $javaHome "bin\jpackage.exe"
if (-not (Test-Path $jpackageExe)) {
    throw "jpackage.exe tidak ditemukan di $jpackageExe"
}

$distDir = Join-Path $projectRoot "dist"
$stageInput = Join-Path $projectRoot "target\jpackage-input"
New-Item -ItemType Directory -Force -Path $distDir, $stageInput | Out-Null
Copy-Item -Path (Join-Path $projectRoot "target\spk-grandwhiz-1.0.0.jar") -Destination $stageInput -Force

$appImageOut = Join-Path $distDir "SPK-GrandWhiz"
if (Test-Path $appImageOut) {
    Remove-Item -Path $appImageOut -Recurse -Force
}

Write-Output "2. Membungkus Windows portable app-image dengan jpackage..."
& $jpackageExe `
    --type app-image `
    --name "SPK-GrandWhiz" `
    --app-version "1.0.0" `
    --vendor "Hotel Grand Whiz Poins Simatupang" `
    --input $stageInput `
    --main-jar "spk-grandwhiz-1.0.0.jar" `
    --main-class "com.grandwhiz.spk.app.MainApp" `
    --dest $distDir

if ($LASTEXITCODE -ne 0) { throw "jpackage gagal." }
Write-Output "Selesai! Aplikasi portabel siap di: $appImageOut\SPK-GrandWhiz.exe"
