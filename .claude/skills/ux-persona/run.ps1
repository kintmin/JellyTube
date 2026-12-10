param(
    [Parameter(Mandatory=$true)][string]$Serial,
    [Parameter(Mandatory=$true)][string]$Persona
)

# ASCII only: Windows PowerShell 5.1 misreads BOM-less UTF-8 scripts.
$ErrorActionPreference = 'Stop'
$Package = 'com.kintmin.jellytube.dev'
$Skill = $PSScriptRoot
$Repo = (Resolve-Path (Join-Path $Skill '..\..\..')).Path
# The persona session must start outside the repo, or CLAUDE.md, hooks and docs come along.
$Lab = Join-Path (Split-Path $Repo -Parent) 'ux-lab'
$RunName = "$Persona-" + (Get-Date -Format 'yyyyMMdd-HHmm')
$RunDir = Join-Path $Lab "runs\$RunName"
$Utf8 = New-Object Text.UTF8Encoding($false)

$card = Join-Path $Skill "personas\$Persona.md"
if (-not (Test-Path $card)) { throw "No persona card: $card" }
if (-not ((& adb -s $Serial shell pm list packages $Package) -match "package:$Package$")) {
    throw "$Package is not installed on $Serial"
}
# Wake only at the start: whether the screen goes off mid-run is part of what personas see.
& adb -s $Serial shell input keyevent KEYCODE_WAKEUP
& adb -s $Serial shell wm dismiss-keyguard
Start-Sleep -Seconds 1
if ((& adb -s $Serial shell dumpsys window) -match 'isStatusBarKeyguard=true|mKeyguardShowing=true') {
    throw "$Serial is locked. Ask the user to unlock it, then run again."
}

New-Item -ItemType Directory -Force $RunDir | Out-Null
Copy-Item (Join-Path $Skill 'act.ps1') $Lab -Force
[IO.File]::WriteAllText((Join-Path $Lab 'device.txt'), $Serial, $Utf8)
[IO.File]::WriteAllText((Join-Path $Lab 'current-run.txt'), $RunName, $Utf8)

$settings = Get-Content (Join-Path $Skill 'persona-settings.json') -Raw | ConvertFrom-Json
$repoRule = '//' + $Repo.Substring(0, 1).ToLower() + ($Repo.Substring(2) -replace '\\', '/') + '/**'
$settings.permissions.deny += "Read($repoRule)"
$settingsFile = Join-Path $Lab 'persona-settings.json'
[IO.File]::WriteAllText($settingsFile, ($settings | ConvertTo-Json -Depth 5), $Utf8)

& adb -s $Serial shell pm clear $Package | Out-Null
& adb -s $Serial shell monkey -p $Package -c android.intent.category.LAUNCHER 1 | Out-Null
Start-Sleep -Seconds 3

$prompt = (Get-Content (Join-Path $Skill 'rules.md') -Raw -Encoding UTF8) + "`n`n" + (Get-Content $card -Raw -Encoding UTF8)
$transcript = Join-Path $RunDir 'transcript.jsonl'
Push-Location $Lab
try {
    $env:CLAUDE_CODE_USE_POWERSHELL_TOOL = '1'
    & .\act.ps1 shot | Out-Null
    $prompt | claude -p --setting-sources project --settings $settingsFile --strict-mcp-config `
        --permission-mode dontAsk --output-format stream-json --verbose 2>&1 |
        Out-File -Encoding utf8 $transcript
} finally {
    Pop-Location
}

$result = Get-Content $transcript -Encoding UTF8 | Where-Object { $_ -match '"type":"result"' } | Select-Object -Last 1 | ConvertFrom-Json
[IO.File]::WriteAllText((Join-Path $RunDir 'report.md'), [string]$result.result, $Utf8)
"RUN: $RunDir"
"turns=$($result.num_turns) seconds=$([int]($result.duration_ms / 1000)) cost_usd=$($result.total_cost_usd)"
