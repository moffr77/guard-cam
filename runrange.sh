#!/bin/bash
# ./runrange.sh START END — يشغّل كلاسات الاختبار بالفهرس (0-based, END مش شامل)
set -u
export JAVA_HOME=$HOME/jdk17
export ANDROID_HOME=$HOME/sdk
GRADLE=$HOME/gradle-8.7/bin/gradle
START=${1:-0}; END=${2:-0}
cd "$(dirname "$0")" || exit 1
mapfile -t CLASSES < <(ls app/src/test/java/com/moffr77/guardcam/*.java | sed 's#.*/##; s#\.java##' | sort)
N=${#CLASSES[@]}
[ "$END" -gt "$N" ] && END=$N
ARGS=()
for ((i=START; i<END; i++)); do ARGS+=(--tests "com.moffr77.guardcam.${CLASSES[$i]}"); done
echo "range $START..$END of $N: ${#ARGS[@]} classes"
timeout 240 "$GRADLE" --no-daemon :app:testStoreReleaseUnitTest "${ARGS[@]}" > "/tmp/test-range-$START-$END.log" 2>&1
grep -E "error:|FAILED|BUILD" "/tmp/test-range-$START-$END.log" | head -8
