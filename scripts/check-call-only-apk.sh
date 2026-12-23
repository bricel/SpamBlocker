#!/usr/bin/env bash
# Fail if a built APK still declares Play Protect internet-sideload triggers
# or other SMS/MMS permissions/services.
set -euo pipefail

APK="${1:-}"
if [ -z "$APK" ] || [ ! -f "$APK" ]; then
  echo "Usage: $0 path/to/app.apk"
  exit 1
fi

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
AAPT=""
if [ -n "$SDK" ]; then
  AAPT="$(ls -d "$SDK"/build-tools/*/aapt 2>/dev/null | sort | tail -1 || true)"
fi
if [ -z "$AAPT" ]; then
  AAPT="$(command -v aapt || true)"
fi
if [ -z "$AAPT" ]; then
  echo "aapt not found; set ANDROID_HOME to an Android SDK with build-tools."
  exit 1
fi

DUMP="$("$AAPT" dump xmltree "$APK" AndroidManifest.xml)"
PERMS="$("$AAPT" dump permissions "$APK")"

FORBIDDEN=(
  "android.permission.READ_SMS"
  "android.permission.RECEIVE_SMS"
  "android.permission.SEND_SMS"
  "android.permission.RECEIVE_MMS"
  "android.permission.BROADCAST_SMS"
  "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"
  "android.permission.BIND_ACCESSIBILITY_SERVICE"
  "android.service.notification.NotificationListenerService"
  "android.accessibilityservice.AccessibilityService"
  "android.provider.Telephony.SMS_RECEIVED"
  "android.provider.Telephony.WAP_PUSH_RECEIVED"
)

failed=0
for item in "${FORBIDDEN[@]}"; do
  if printf '%s\n%s\n' "$DUMP" "$PERMS" | grep -F -q "$item"; then
    echo "Forbidden call-only manifest entry found: $item"
    failed=1
  fi
done

if [ "$failed" -ne 0 ]; then
  echo "Call-only APK check failed for $APK"
  echo "----- permissions -----"
  printf '%s\n' "$PERMS"
  exit 1
fi

echo "Call-only APK check passed for $APK"
printf '%s\n' "$PERMS"
