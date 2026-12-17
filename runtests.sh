#!/bin/bash
set -u
export JAVA_HOME=$HOME/jdk17
export ANDROID_HOME=$HOME/sdk
GRADLE=$HOME/gradle-8.7/bin/gradle
HALF=${1:-1}
cd "$(dirname "$0")" || exit 1
mapfile -t CLASSES < <(ls app/src/test/java/com/moffr77/guardcam/*.java | sed 's#.*/##; s#\.java##' | sort)
N=${#CLASSES[@]}
MID=$(( (N + 1) / 2 ))
ARGS=()
if [ "$HALF" = "1" ]; then
  for ((i=0; i<MID; i++)); do ARGS+=(--tests "com.moffr77.guardcam.${CLASSES[$i]}"); done
else
  for ((i=MID; i<N; i++)); do ARGS+=(--tests "com.moffr77.guardcam.${CLASSES[$i]}"); done
fi
echo "half $HALF: ${#ARGS[@]} filters of $N classes"
timeout 300 "$GRADLE" --no-daemon :app:testStoreReleaseUnitTest "${ARGS[@]}" > "/tmp/test-half-$HALF.log" 2>&1
grep -E "error:|FAILED|BUILD" "/tmp/test-half-$HALF.log" | head -8
