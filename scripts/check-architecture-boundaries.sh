#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

errors=0

fail() {
  echo "ERROR: $1" >&2
  errors=$((errors + 1))
}

check_absent() {
  local description="$1"
  local pattern="$2"
  shift 2
  local matches
  if matches="$(grep -rnE "$pattern" "$@" 2>/dev/null)"; then
    echo "$matches" >&2
    fail "$description"
  fi
}

echo "Checking architecture boundaries..."

# 1. artisan-core must stay pure JVM and decoupled from device/UI/storage implementations.
check_absent \
  "artisan-core/src/main must not import Android, AndroidX, Bluetooth, Modbus, Room, SQLite, or OLOMO" \
  "^\s*import\s+.*(android\.|androidx\.|bluetooth|modbus|room|sqlite|olomo|OLOMO)" \
  artisan-core/src/main

check_absent \
  "artisan-core/src/main must not reference OLOMO, Bluetooth, Modbus, Room, or SQLite APIs" \
  "OLOMO|Olomo|BluetoothSocket|BluetoothDevice|BluetoothAdapter|ModbusRtu|SQLiteDatabase|RoomDatabase|androidx\.room" \
  artisan-core/src/main

check_absent \
  "artisan-core/build.gradle.kts must remain pure JVM without Android or AndroidX plugins/dependencies" \
  "com\.android\.|androidx\." \
  artisan-core/build.gradle.kts

# 2. Transport and protocol layers must not hardcode device vendor names.
check_absent \
  "transport and protocol layers must not reference OLOMO" \
  "OLOMO|Olomo" \
  artisan-android/src/main/java/uk/dystopiaowo/artisanmobile/transport \
  artisan-android/src/main/java/uk/dystopiaowo/artisanmobile/protocol

# 3. Forbid global OlomoRepository anti-pattern across all main source sets.
check_absent \
  "OlomoRepository is forbidden; keep device specifics inside Device Profile/Driver" \
  "OlomoRepository" \
  artisan-core/src/main \
  artisan-android/src/main \
  app/src/main

# 4. Scope control: forbid unapproved Firebase / Generative UI dependencies in Gradle build scripts.
check_absent \
  "Unapproved Firebase or Generative UI dependencies found in Gradle build scripts" \
  "com\.google\.firebase|openui|OUI-1" \
  build.gradle.kts \
  artisan-core/build.gradle.kts \
  artisan-android/build.gradle.kts \
  app/build.gradle.kts

if [ "$errors" -gt 0 ]; then
  echo "Architecture boundary check failed with $errors violation(s)." >&2
  exit 1
fi

echo "All architecture boundary checks passed."
