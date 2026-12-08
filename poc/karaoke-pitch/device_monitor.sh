#!/usr/bin/env bash
# 기기 분석 중 2초마다 기록: 프로세스 CPU%, 코어별 주파수(스로틀링), GPU 사용률·클럭, 배터리 온도
#   ./device_monitor.sh <adb serial> <out.csv>   (Ctrl+C 로 멈춤)
# SoC 온도 센서는 루트가 없으면 읽을 수 없어 배터리 온도로 대신한다.
set -u
export MSYS_NO_PATHCONV=1
D=$1
OUT=$2
PKG=com.kintmin.jellytube.pitchpoc
echo "time,proc_cpu_pct,$(seq -s, -f 'cpu%g_khz' 0 7),gpu_util,gpu_clock_mhz,battery_temp_c" > "$OUT"
while true; do
  adb -s "$D" shell "
    pid=\$(pidof $PKG)
    cpu=\$(top -b -n 1 -p \$pid 2>/dev/null | awk -v p=\$pid '\$1==p {print \$9}')
    f=''; for c in 0 1 2 3 4 5 6 7; do f=\"\$f,\$(cat /sys/devices/system/cpu/cpu\$c/cpufreq/scaling_cur_freq 2>/dev/null)\"; done
    g=\$(cat /sys/class/misc/mali0/device/utilization 2>/dev/null)
    gc=\$(cat /sys/class/misc/mali0/device/clock 2>/dev/null)
    t=\$(dumpsys battery | awk '/temperature/ {print \$2/10}')
    echo \"\$(date +%H:%M:%S),\${cpu:-0}\$f,\$g,\$gc,\$t\"
  " | tr -d '\r' >> "$OUT"
  sleep 2
done
