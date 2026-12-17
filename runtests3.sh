#!/bin/bash
# زي runtests.sh بس بيقسّم على ٣ أجزاء عشان كل جزء يخلص في أقل من دقيقتين.
set -u
export JAVA_HOME=$HOME/jdk17
export ANDROID_HOME=$HOME/sdk
GRADLE=$HOME/gradle-8.7/bin/gradle
PART=${1:-1}
cd "$(dirname "$0")" || exit 1
mapfile -t CLASSES < <(ls app/src/test/java/com/moffr77/guardcam/*.java | sed 's#.*/##; s#\.java##' | sort)
N=${#CLASSES[@]}
STEP=$(( (N + 2) / 3 ))
START=$(( (PART - 1) * STEP ))
END=$(( START + STEP ))
[ "$END" -gt "$N" ] && END=$N
ARGS=()
for ((i=START; i<END; i++)); do ARGS+=(--tests "com.moffr77.guardcam.${CLASSES[$i]}"); done
echo "part $PART: ${#ARGS[@]} filters of $N classes ($START..$END)"
timeout 240 "$GRADLE" --no-daemon :app:testStoreReleaseUnitTest "${ARGS[@]}" > "/tmp/test-part-$PART.log" 2>&1
grep -E "error:|FAILED|BUILD" "/tmp/test-part-$PART.log" | head -8
