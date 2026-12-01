# Pushes this folder to GitHub as a repo, tags it, and opens a Release with the jar attached.
# Needs: git, curl.exe (ships with Windows 10 1803+), and a GitHub token with "repo" scope.
#
# Note on error handling: native commands (git, curl) write ordinary status messages to
# stderr -- "no such remote" is not a failure, it is an answer. So this script keeps
# $ErrorActionPreference at Continue and checks $LASTEXITCODE itself.

$ErrorActionPreference = 'Continue'
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $here

Write-Host '=== GitHub release upload ===' -ForegroundColor Cyan

if (-not (Get-Command git -ErrorAction SilentlyContinue)) {
    Write-Host 'Git is not installed: https://git-scm.com/downloads' -ForegroundColor Red
    exit 1
}

$jar = Get-ChildItem $here -Filter '*.jar' | Where-Object { $_.Name -notmatch 'sources|javadoc' } | Select-Object -First 1
$version = '1.0.0'
if ($jar -and $jar.BaseName -match '(\d+\.\d+\.\d+)') {
    $version = $Matches[1]
}
$tag = "v$version"

# --- repo -------------------------------------------------------------------
$gitDir = Join-Path $here '.git'
if (-not (Test-Path $gitDir)) {
    Write-Host 'No git repo here, creating one.' -ForegroundColor Yellow
    git init | Out-Null
}
if (-not (Test-Path $gitDir)) {
    Write-Host 'git init failed. Is this folder writable?' -ForegroundColor Red
    exit 1
}

# Read the remote straight out of .git/config: asking git would print to stderr, and
# "no such remote" is a normal answer we do not want treated as an error.
$remote = ''
$configPath = Join-Path $gitDir 'config'
if (Test-Path $configPath) {
    $cfg = Get-Content $configPath -Raw
    if ($cfg -match '(?ms)\[remote "origin"\][^\[]*?url\s*=\s*(\S+)') {
        $remote = $Matches[1].Trim()
    }
}

if (-not $remote) {
    Write-Host 'Repo URL, as shown on the empty repo page:' -ForegroundColor Yellow
    Write-Host '  https://github.com/<你的用户名>/<仓库名>.git' -ForegroundColor DarkGray
    $remote = Read-Host 'Repo URL'
    if (-not $remote) {
        Write-Host 'No repo URL, nothing pushed.' -ForegroundColor Red
        exit 1
    }
    git remote remove origin 2>&1 | Out-Null
    git remote add origin $remote
    if ($LASTEXITCODE -ne 0) {
        Write-Host 'Could not add that remote. Check the URL, or delete .git and run again.' -ForegroundColor Red
        exit 1
    }
}
Write-Host ("Remote: {0}" -f $remote) -ForegroundColor Green

$slug = $remote -replace '^.*github\.com[:/]', '' -replace '\.git$', ''
if (-not $slug) {
    Write-Host 'Could not read owner/repo from that URL.' -ForegroundColor Red
    exit 1
}

$userName = (& git config user.name)
if (-not $userName) {
    $userName = Read-Host 'git user.name (shown in commits)'
    git config user.name $userName
}
$userMail = (& git config user.email)
if (-not $userMail) {
    $userMail = Read-Host 'git user.email'
    git config user.email $userMail
}

# --- commit + push ----------------------------------------------------------
git add -A
& git diff --cached --quiet
if ($LASTEXITCODE -ne 0) {
    git commit -m "MCphone Gun Terminal $version" | Out-Null
    Write-Host 'Committed.' -ForegroundColor Green
} else {
    Write-Host 'Nothing new to commit.' -ForegroundColor Yellow
}

git branch -M main 2>&1 | Out-Null

Write-Host 'Pushing (a login window may appear; use your token as the password)...' -ForegroundColor Yellow
git push -u origin main
if ($LASTEXITCODE -ne 0) {
    Write-Host ''
    Write-Host 'Push failed. Most common causes:' -ForegroundColor Red
    Write-Host '  - it asked for a password: paste the Personal Access Token, not the account password' -ForegroundColor Red
    Write-Host '  - the repo on GitHub is not empty (you ticked Add README): delete it and recreate' -ForegroundColor Red
    Write-Host '  - wrong owner/repo in the URL' -ForegroundColor Red
    exit 1
}

# --- tag --------------------------------------------------------------------
& git rev-parse -q --verify "refs/tags/$tag" *> $null
if ($LASTEXITCODE -ne 0) {
    git tag -a $tag -m "MCphone Gun Terminal $version" 2>&1 | Out-Null
}
git push origin $tag 2>&1 | Out-Null
if ($LASTEXITCODE -ne 0) {
    Write-Host "Tag $tag already exists on the remote, continuing." -ForegroundColor Yellow
}

# --- release ----------------------------------------------------------------
$token = $env:GITHUB_TOKEN
if (-not $token) {
    Write-Host ''
    Write-Host 'GitHub token with "repo" scope (Settings -> Developer settings -> Tokens).' -ForegroundColor Yellow
    $token = Read-Host 'Token'
}
if (-not $token) {
    Write-Host 'No token. Source is pushed and tagged; create the Release on the web page.' -ForegroundColor Yellow
    exit 0
}

$headers = @{
    Authorization = "Bearer $token"
    Accept        = 'application/vnd.github+json'
}

$changelog = ''
$changelogPath = Join-Path $here 'CHANGELOG.md'
if (Test-Path $changelogPath) {
    $changelog = Get-Content $changelogPath -Raw -Encoding UTF8
}

$payload = @{
    tag_name   = $tag
    name       = "MCphone Gun Terminal $version"
    body       = $changelog
    prerelease = $true
}
$json = $payload | ConvertTo-Json -Depth 5 -Compress
# Send UTF-8 bytes explicitly: PowerShell 5.1 encodes a plain string body as ASCII, which
# turns any non-ASCII character into '?' and can make GitHub answer 422.
$bytes = [System.Text.Encoding]::UTF8.GetBytes($json)

try {
    $release = Invoke-RestMethod -Method Post -Uri "https://api.github.com/repos/$slug/releases" `
        -Headers $headers -Body $bytes -ContentType 'application/json; charset=utf-8'
    Write-Host ('Release created: {0}' -f $release.html_url) -ForegroundColor Green
} catch {
    Write-Host ''
    Write-Host 'Could not create the release. The server said:' -ForegroundColor Red
    $detail = ''
    try {
        $resp = $_.Exception.Response
        if ($resp) {
            $stream = $resp.GetResponseStream()
            $reader = New-Object System.IO.StreamReader($stream)
            $detail = $reader.ReadToEnd()
        }
    } catch { }
    if ($detail) {
        Write-Host $detail -ForegroundColor DarkYellow
    } else {
        Write-Host ('  {0}' -f $_.Exception.Message) -ForegroundColor Red
    }
    Write-Host ''
    Write-Host 'Most common: 422 with "already_exists means the tag is already released",' -ForegroundColor Yellow
    Write-Host 'or 422 with "Validation Failed" listing the field GitHub did not like.' -ForegroundColor Yellow
    exit 1
}

if (-not $jar) {
    Write-Host 'No jar in this folder: attach it on the Release page yourself.' -ForegroundColor Yellow
    exit 0
}

$curl = 'C:\Windows\System32\curl.exe'
if (-not (Test-Path $curl)) { $curl = 'curl.exe' }

Write-Host ("Uploading {0} ({1} bytes) ..." -f $jar.Name, $jar.Length) -ForegroundColor Yellow
$uploadUrl = "https://uploads.github.com/repos/$slug/releases/$($release.id)/assets?name=$($jar.Name)"
& $curl -sS -X POST -H "Authorization: Bearer $token" -H 'Content-Type: application/octet-stream' --data-binary "@$($jar.FullName)" $uploadUrl

Write-Host ''
if ($LASTEXITCODE -eq 0) {
    Write-Host 'Done. The JSON above is the uploaded asset.' -ForegroundColor Green
} else {
    Write-Host 'Asset upload failed. You can drag the jar into the Release page instead.' -ForegroundColor Red
}
