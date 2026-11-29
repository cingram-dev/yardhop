<#
.SYNOPSIS
  Installs the post-commit Git hook to automatically build and distribute to Firebase upon local commit.
#>
$ProjectDir = (Split-Path -Parent (Split-Path -Parent $PSScriptRoot))
$gitHooksDir = Join-Path $ProjectDir ".git\hooks"

if (-not (Test-Path $gitHooksDir)) {
    Write-Warning "No .git directory found. Initialize a git repository with 'git init' first."
    exit 0
}

$sourceHook = Join-Path $PSScriptRoot "post-commit"
$targetHook = Join-Path $gitHooksDir "post-commit"

Copy-Item -Path $sourceHook -Destination $targetHook -Force
Write-Host "✅ Installed post-commit hook into $targetHook" -ForegroundColor Green
Write-Host "   Every commit will now automatically trigger Firebase App Distribution!" -ForegroundColor Gray
