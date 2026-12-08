param([Parameter(Position=0)][string]$Verb, [Parameter(ValueFromRemainingArguments=$true)][string[]]$Rest)

# ASCII only: Windows PowerShell 5.1 misreads BOM-less UTF-8 scripts.
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.Encoding]::UTF8
$SmallW = 720
$Root = $PSScriptRoot
$Serial = (Get-Content (Join-Path $Root 'device.txt') -Raw).Trim()
$Run = (Get-Content (Join-Path $Root 'current-run.txt') -Raw).Trim()
$Shots = Join-Path $Root "runs\$Run\shots"
New-Item -ItemType Directory -Force $Shots | Out-Null
$Log = Join-Path $Root "runs\$Run\log.md"

function Invoke-Adb { & adb -s $Serial @args }

function Write-Log([string]$line) {
    [IO.File]::AppendAllText($Log, "$line`n", (New-Object Text.UTF8Encoding($false)))
}

function Get-Scale {
    $f = Join-Path $Root 'scale.txt'
    if (Test-Path $f) { return [double](Get-Content $f) } else { return 2.0 }
}

function Take-Shot([string]$label) {
    Add-Type -AssemblyName System.Drawing
    $n = (Get-ChildItem $Shots -Filter '*.png').Count + 1
    $name = '{0:D3}.png' -f $n
    $full = Join-Path $env:TEMP "ux-persona-full.png"
    & cmd /c "adb -s $Serial exec-out screencap -p > `"$full`""
    $img = [Drawing.Image]::FromFile($full)
    $scale = $img.Width / $SmallW
    $h = [int]($img.Height / $scale)
    $bmp = New-Object Drawing.Bitmap $SmallW, $h
    $g = [Drawing.Graphics]::FromImage($bmp)
    $g.InterpolationMode = 'HighQualityBicubic'
    $g.DrawImage($img, 0, 0, $SmallW, $h)
    $bmp.Save((Join-Path $Shots $name), [Drawing.Imaging.ImageFormat]::Png)
    $g.Dispose(); $bmp.Dispose(); $img.Dispose()
    Set-Content (Join-Path $Root 'scale.txt') $scale
    Write-Log "- shot $name $label"
    "${label}SCREENSHOT: runs/$Run/shots/$name  (${SmallW}x$h)"
}

function To-Device([string]$v) { [int]([double]$v * (Get-Scale)) }

switch ($Verb) {
    'shot'      { Take-Shot ''; return }
    'note'      { Write-Log ("  - " + ($Rest -join ' ')); 'noted'; return }
    'tap'       { Invoke-Adb shell input tap (To-Device $Rest[0]) (To-Device $Rest[1]) }
    'longpress' { $x = To-Device $Rest[0]; $y = To-Device $Rest[1]; Invoke-Adb shell input swipe $x $y $x $y 900 }
    'swipe'     {
        $ms = if ($Rest.Count -ge 5) { $Rest[4] } else { 300 }
        Invoke-Adb shell input swipe (To-Device $Rest[0]) (To-Device $Rest[1]) (To-Device $Rest[2]) (To-Device $Rest[3]) $ms
    }
    'drag'      { Invoke-Adb shell input swipe (To-Device $Rest[0]) (To-Device $Rest[1]) (To-Device $Rest[2]) (To-Device $Rest[3]) 2000 }
    'type'      {
        $t = $Rest -join ' '
        if ($t -match '[^\x20-\x7E]') { 'ERROR: only English letters/numbers can be typed.'; return }
        $esc = ($t -replace '([\\"''`$&|;<>()])', '\$1') -replace ' ', '%s'
        Invoke-Adb shell input text "$esc"
    }
    'enter'     { Invoke-Adb shell input keyevent 66 }
    'back'      { Invoke-Adb shell input keyevent 4 }
    'home'      { Invoke-Adb shell input keyevent 3 }
    'wait'      { Start-Sleep -Seconds ([int]$Rest[0]); Take-Shot ''; return }
    default     { 'ERROR: unknown action. Use: shot, tap, longpress, swipe, drag, type, enter, back, home, wait, note'; return }
}
Write-Log ("- $Verb " + ($Rest -join ' '))
# Snackbars and toasts can vanish before the screen settles, so catch the moment right after too.
Start-Sleep -Milliseconds 300
Take-Shot 'JUST-AFTER '
Start-Sleep -Milliseconds 1200
Take-Shot 'SETTLED '
