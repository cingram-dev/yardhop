<#
.SYNOPSIS
  Builds and distributes YardHop Android APK to Firebase App Distribution.
.PARAMETER BuildType
  Build variant: 'debug' or 'release' (default: 'debug').
.PARAMETER Groups
  Tester group alias in Firebase Console (default: 'beta-testers').
.PARAMETER ReleaseNotes
  Custom release notes. If omitted, uses the latest Git commit subject and author.
.PARAMETER SkipBuild
  If set, skips the Gradle build and uses the existing APK.
#>
param(
    [ValidateSet("debug", "release")]
    [string]$BuildType = "debug",
    [string]$Groups = "beta-testers",
    [string]$ReleaseNotes = "",
    [switch]$SkipBuild
)

$ErrorActionPreference = "Stop"
$ProjectDir = (Split-Path -Parent $PSScriptRoot)
Set-Location $ProjectDir

$AppId = "1:875983604396:android:0fb44710638bef7895ad09"
$FirebaseProject = "garage-sales-3202d"

Write-Host "═══════════════════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host " 🚀 YardHop: Firebase App Distribution Pipeline" -ForegroundColor Cyan
Write-Host "   Project: $FirebaseProject | App ID: $AppId" -ForegroundColor Gray
Write-Host "═══════════════════════════════════════════════════════════" -ForegroundColor Cyan

# 1. Resolve Release Notes
if ([string]::IsNullOrWhiteSpace($ReleaseNotes)) {
    try {
        $commitMsg = git log -1 --pretty=format:"%s (%h)" 2>$null
        $commitAuthor = git log -1 --pretty=format:"%an" 2>$null
        if ($commitMsg) {
            $ReleaseNotes = "YardHop Pre-Release ($BuildType)`nChange: $commitMsg`nAuthor: $commitAuthor`nDate: $(Get-Date -Format 'yyyy-MM-dd HH:mm')"
        } else {
            $ReleaseNotes = "YardHop build ($BuildType) uploaded on $(Get-Date -Format 'yyyy-MM-dd HH:mm')"
        }
    } catch {
        $ReleaseNotes = "YardHop build ($BuildType) uploaded on $(Get-Date -Format 'yyyy-MM-dd HH:mm')"
    }
}

Write-Host "`n📝 Release Notes:" -ForegroundColor Yellow
Write-Host $ReleaseNotes -ForegroundColor Gray

# 2. Build APK (unless -SkipBuild)
$apkDir = Join-Path $ProjectDir "androidApp\build\outputs\apk\$BuildType"
if (-not $SkipBuild) {
    Write-Host "`n🔨 Building Android APK ($BuildType)..." -ForegroundColor Yellow
    $gradlew = Join-Path $ProjectDir "gradlew.bat"
    if (Test-Path $gradlew) {
        $task = if ($BuildType -eq "release") { "assembleRelease" } else { "assembleDebug" }
        & $gradlew $task
        if ($LASTEXITCODE -ne 0) {
            Write-Error "Gradle build failed with exit code $LASTEXITCODE."
            exit $LASTEXITCODE
        }
    } else {
        Write-Warning "gradlew.bat not found in $ProjectDir. Searching for existing APK..."
    }
}

# 3. Locate Built APK
$apkFiles = Get-ChildItem -Path $apkDir -Filter "*.apk" -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending
if (-not $apkFiles -or $apkFiles.Count -eq 0) {
    # Fallback: search anywhere under androidApp\build
    $apkFiles = Get-ChildItem -Path (Join-Path $ProjectDir "androidApp\build") -Filter "*$BuildType*.apk" -Recurse -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending
}

if (-not $apkFiles -or $apkFiles.Count -eq 0) {
    Write-Error "Could not find a built APK for variant '$BuildType'. Please build the app first or run without -SkipBuild."
    exit 1
}

$targetApk = $apkFiles[0].FullName
Write-Host "`n📦 Located APK: $targetApk ($( [math]::Round($apkFiles[0].Length / 1MB, 2) ) MB)" -ForegroundColor Green

# 4. Distribute via Firebase CLI
Write-Host "`n☁️ Uploading to Firebase App Distribution..." -ForegroundColor Yellow
$firebaseCmd = "firebase.cmd"
try {
    & $firebaseCmd appdistribution:distribute $targetApk `
        --app $AppId `
        --project $FirebaseProject `
        --groups $Groups `
        --testers "chr1st3nd0@gmail.com, marchelle.ingram@gmail.com" `
        --release-notes $ReleaseNotes

    if ($LASTEXITCODE -eq 0) {
        Write-Host "`n✅ Successfully distributed build to group '$Groups'!" -ForegroundColor Green
        Write-Host "   Testers will receive notification emails and in-app update prompts." -ForegroundColor Gray
        Write-Host "   Console: https://console.firebase.google.com/project/$FirebaseProject/appdistribution" -ForegroundColor Cyan
    } else {
        Write-Error "Firebase app distribution exited with code $LASTEXITCODE."
    }
} catch {
    Write-Error "Failed to run firebase.cmd. Ensure Firebase CLI is installed and logged in."
}
