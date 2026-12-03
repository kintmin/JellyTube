param(
    [string]$D = '192.168.2.196:45597',
    [int]$Warmup = 20,
    [int]$Measure = 90,
    [string]$Out = "$PSScriptRoot\results.csv",
    [string[]]$Names = @()
)
$pkg = 'com.kintmin.jellytube.dev'
$act = "$pkg/com.kintmin.jellytube.poc.ShaderPocActivity"

$configs = @(
    @{ n = 'static_a';     a = '--es mode static' },
    @{ n = 'agsl_30';      a = '--es mode agsl --ei fps 30' },
    @{ n = 'agsl_15';      a = '--es mode agsl --ei fps 15' },
    @{ n = 'static_b';     a = '--es mode static' },
    @{ n = 'wgpu_30_100'; a = '--es mode wgpu --ei fps 30 --ef scale 1.0' },
    @{ n = 'wgpu_30_050'; a = '--es mode wgpu --ei fps 30 --ef scale 0.5' },
    @{ n = 'wgpu_15_100'; a = '--es mode wgpu --ei fps 15 --ef scale 1.0' },
    @{ n = 'wgpu_15_050'; a = '--es mode wgpu --ei fps 15 --ef scale 0.5' },
    @{ n = 'wgpu_30_100_hint'; a = '--es mode wgpu --ei fps 30 --ef scale 1.0 --ez hint true' },
    @{ n = 'wgpu_30_100_timer'; a = '--es mode wgpu --ei fps 30 --ef scale 1.0 --ez timer true' }
)
if ($Names.Count) { $configs = $configs | Where-Object { $Names -contains $_.n } }

$oldB = (adb -s $D shell settings get system screen_brightness).Trim()
$oldM = (adb -s $D shell settings get system screen_brightness_mode).Trim()
adb -s $D shell settings put system screen_brightness_mode 0 | Out-Null
adb -s $D shell settings put system screen_brightness 100 | Out-Null

"name,current_raw_mean,current_samples,gpu_busy_pct,app_cpu_pct,sf_cpu_pct,charge_first,charge_last" | Out-File $Out -Encoding utf8

foreach ($c in $configs) {
    adb -s $D shell am force-stop $pkg | Out-Null
    adb -s $D shell input keyevent KEYCODE_WAKEUP | Out-Null
    adb -s $D shell wm dismiss-keyguard | Out-Null
    adb -s $D logcat -c
    $args2 = @('-s', $D, 'shell', 'am', 'start', '-n', $act) + ($c.a -split ' ')
    & adb @args2 | Out-Null
    Start-Sleep -Seconds $Warmup
    adb -s $D logcat -c

    $gpu = @(); $appCpu = @(); $sfCpu = @()
    $end = (Get-Date).AddSeconds($Measure)
    $nextTop = Get-Date
    while ((Get-Date) -lt $end) {
        $g = (adb -s $D shell "cat /sys/class/kgsl/kgsl-3d0/gpubusy").Trim() -split '\s+'
        if ($g.Count -eq 2 -and [double]$g[1] -gt 0) { $gpu += 100.0 * [double]$g[0] / [double]$g[1] }
        if ((Get-Date) -ge $nextTop) {
            $top = adb -s $D shell "top -b -n 2 -d 1 -m 8"
            $a = $top | Where-Object { $_ -match [regex]::Escape($pkg) } | Select-Object -Last 1
            $s = $top | Where-Object { $_ -match 'surfaceflinger' } | Select-Object -Last 1
            if ($a) { $appCpu += [double](($a.Trim() -split '\s+')[8]) }
            if ($s) { $sfCpu += [double](($s.Trim() -split '\s+')[8]) }
            $nextTop = (Get-Date).AddSeconds(10)
        }
        Start-Sleep -Milliseconds 1500
    }
    $log = adb -s $D logcat -d -s ShaderPoc:I
    $cur = @(); $chg = @()
    foreach ($l in $log) {
        if ($l -match 'current_raw_avg10s=(-?[\d\.]+) charge_uAh=(\d+)') { $cur += [double]$Matches[1]; $chg += [long]$Matches[2] }
    }
    function Mean($x) { if ($x.Count) { [math]::Round(($x | Measure-Object -Average).Average, 2) } else { 'NA' } }
    $row = "{0},{1},{2},{3},{4},{5},{6},{7}" -f $c.n, (Mean $cur), $cur.Count, (Mean $gpu), (Mean $appCpu), (Mean $sfCpu), ($chg | Select-Object -First 1), ($chg | Select-Object -Last 1)
    $row | Out-File $Out -Append -Encoding utf8
    Write-Output $row
}

adb -s $D shell am force-stop $pkg | Out-Null
adb -s $D shell settings put system screen_brightness $oldB | Out-Null
adb -s $D shell settings put system screen_brightness_mode $oldM | Out-Null
Write-Output "done"
