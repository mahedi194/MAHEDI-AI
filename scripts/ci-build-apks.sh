#!/usr/bin/env bash
set -euo pipefail

GRADLE="${GRADLE_COMMAND:-gradle}"
"$GRADLE" --no-daemon projects | tee "$RUNNER_TEMP/gradle-projects.txt"

mapfile -t projects < <(
  sed -nE "s/^[[:space:]]*Project '(:[^']*)'.*/\1/p" "$RUNNER_TEMP/gradle-projects.txt" | sort -u
)

if [[ ${#projects[@]} -eq 0 ]]; then
  echo "::error::No Gradle projects were discovered from settings.gradle(.kts)."
  exit 1
fi

built=0
for project in "${projects[@]}"; do
  echo "::group::Discover APK variants for $project"
  task_output="$RUNNER_TEMP/tasks-${project//:/_}.txt"
  if ! "$GRADLE" --no-daemon "${project}:tasks" --all > "$task_output"; then
    echo "::warning::Could not list tasks for $project; skipping this project."
    echo "::endgroup::"
    continue
  fi

  mapfile -t variants < <(
    grep -Eo 'assemble[A-Za-z0-9]*(Debug|Release)' "$task_output" \
      | sort -u
  )
  echo "Detected variants: ${variants[*]:-(none)}"
  echo "::endgroup::"

  for variant in "${variants[@]}"; do
    echo "::group::Build ${project}:${variant}"
    "$GRADLE" --no-daemon "${project}:${variant}" --stacktrace
    built=$((built + 1))
    echo "::endgroup::"
  done
done

if [[ $built -eq 0 ]]; then
  echo "::error::No Debug or Release APK assemble tasks were found. Check that an Android application module is included."
  exit 1
fi

mapfile -t apks < <(find . -type f -path '*/build/outputs/apk/*' -name '*.apk' -print)
if [[ ${#apks[@]} -eq 0 ]]; then
  echo "::error::Gradle tasks completed but no APK files were generated."
  exit 1
fi

echo "Generated APK files:"
printf ' - %s\n' "${apks[@]}"
