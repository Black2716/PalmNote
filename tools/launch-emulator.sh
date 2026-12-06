#!/usr/bin/env bash
# PalmNote 健身模块真机验证 —— 模拟器启动脚本（可复用）
# 用法: bash tools/launch-emulator.sh [AVD_NAME] [WAIT_SECONDS]
# 默认: palmnote_wt / 240
set -uo pipefail

SDK_ROOT="E:/code/REA/Android/toolchain/android-sdk"
EMULATOR="$SDK_ROOT/emulator/emulator.exe"
ADB="E:/code/REA/Android/toolchain/platform-tools/adb.exe"
# emulator.exe 只认 ANDROID_EMULATOR_HOME，不认 ANDROID_USER_HOME
export ANDROID_HOME="$SDK_ROOT"
export ANDROID_SDK_ROOT="$SDK_ROOT"
export ANDROID_EMULATOR_HOME="E:/code/REA/Android/cache/android-home"
export ANDROID_AVD_HOME="E:/code/REA/Android/cache/android-home/avd"
export ANDROID_USER_HOME="E:/code/REA/Android/cache/android-home"

AVD="${1:-palmnote_wt}"
WAIT="${2:-240}"
SERIAL="emulator-5554"
LOGDIR="${TMPDIR:-/tmp}/palmnote-emu"
mkdir -p "$LOGDIR"
LOG="$LOGDIR/emulator-$AVD.log"

pid_alive() { # $1 = pid
  [ -n "${1:-}" ] || return 1
  powershell -NoProfile -Command "if (Get-Process -Id $1 -ErrorAction SilentlyContinue) { exit 0 } else { exit 1 }" >/dev/null 2>&1
}

# --- 1. 清理残留锁（仅当持有的 pid 已死，或为 0 字节空锁） ---
clean_stale_locks() {
  local avd_dir="$ANDROID_EMULATOR_HOME/avd/$AVD.avd"
  local mi="$avd_dir/multiinstance.lock"
  local hq="$avd_dir/hardware-qemu.ini.lock"

  if [ -e "$mi" ]; then
    if rm -f "$mi" 2>/dev/null && [ ! -e "$mi" ]; then
      echo "[locks] 已删除残留 multiinstance.lock（未被任何进程占用）"
    else
      echo "[locks] multiinstance.lock 删除失败：仍被占用（模拟器可能真的在运行）" >&2
    fi
  fi

  if [ -e "$hq" ]; then
    local pidfile=""
    [ -f "$hq" ] && pidfile="$hq"
    [ -f "$hq/pid" ] && pidfile="$hq/pid"
    local lpid=""
    [ -n "$pidfile" ] && lpid="$(tr -dc '0-9' < "$pidfile" 2>/dev/null)"
    if [ -z "$lpid" ] || ! pid_alive "$lpid"; then
      if rm -rf "$hq" 2>/dev/null && [ ! -e "$hq" ]; then
        echo "[locks] 已删除残留 hardware-qemu.ini.lock（pid=${lpid:-无} 不存活）"
      else
        echo "[locks] hardware-qemu.ini.lock 删除失败：仍被占用" >&2
      fi
    else
      echo "[locks] hardware-qemu.ini.lock 的 pid=$lpid 仍存活，保留不删" >&2
    fi
  fi
}

# --- 2. 已经连着就直接复用 ---
if "$ADB" devices 2>/dev/null | grep -q "^${SERIAL}[[:space:]]*device"; then
  echo "[serial] $SERIAL （已连接，跳过启动）"
  "$ADB" -s "$SERIAL" shell getprop ro.boot.qemu.avd_name 2>/dev/null | tr -d '\r' | sed 's/^/[avd] /'
  exit 0
fi

# --- 3. 启动 ---
clean_stale_locks
echo "[start] $EMULATOR -avd $AVD -feature -Wifi -no-snapshot-load"
# -feature -Wifi 绕开 netsim 硬编码 C:\Users\<user>\AppData\Local\Temp\netsim.ini.lock 的无害告警
"$EMULATOR" -avd "$AVD" -feature -Wifi -no-snapshot-load >"$LOG" 2>&1 &
EMU_PID=$!
echo "[start] emulator pid=$EMU_PID log=$LOG"

# --- 4. 等设备上线并完成开机 ---
deadline=$(( $(date +%s) + WAIT ))
until "$ADB" devices 2>/dev/null | grep -q "^${SERIAL}[[:space:]]*device"; do
  if [ "$(date +%s)" -ge "$deadline" ]; then
    echo "[fail] ${WAIT}s 内 $SERIAL 未上线；emulator 输出：" >&2
    tail -40 "$LOG" >&2
    exit 1
  fi
  sleep 2
done

"$ADB" -s "$SERIAL" wait-for-device
until [ "$("$ADB" -s "$SERIAL" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; do
  if [ "$(date +%s)" -ge "$deadline" ]; then
    echo "[fail] $SERIAL 已连接但 ${WAIT}s 内未完成开机（sys.boot_completed != 1）" >&2
    tail -40 "$LOG" >&2
    exit 1
  fi
  sleep 3
done

echo "[serial] $SERIAL"
echo "[ok] boot_completed=1  avd=$("$ADB" -s "$SERIAL" shell getprop ro.boot.qemu.avd_name 2>/dev/null | tr -d '\r')"
