#!/bin/sh
set -eu

if [ -n "${FIREBASE_SERVICE_ACCOUNT_JSON:-}" ]; then
  umask 077
  printf '%s' "$FIREBASE_SERVICE_ACCOUNT_JSON" > /tmp/firebase-service-account.json
  export FIREBASE_CREDENTIALS_PATH=/tmp/firebase-service-account.json
fi

exec java -Duser.timezone=Asia/Ho_Chi_Minh -jar /app/app.jar
