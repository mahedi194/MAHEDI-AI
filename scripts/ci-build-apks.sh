#!/usr/bin/env bash
set -euo pipefail

GRADLE="${GRADLE_COMMAND:-gradle}"
PROJECTS_FILE="${RUNNER_TEMP:-${TMPDIR:-/tmp}}/gradle-projects.txt"

# Gradle's `projects` task prints included modules as tree lines, for example:
# `\\--- Project ':app'`. Match the Project token anywhere on the line;
# anchoring at the beginning misses modules because of the tree characters.
"$GRADLE" --no-daemon projects | tee "$PROJECTS_FILE"

mapfile -t projects < <(
  grep -Eo "Project '(:[^']+)'" "$PROJECTS_FILE" \
    | sed -E "s/^Project '(:[^']+)'$/\\1/" \
    | sort -u
)

if [[ ${#projects[@]} -eq 0 ]]; then
  echo "::error::Gradle reported no included projects. Check settings.gradle(.kts) and the Gradle project output above."
  exit 1
fi

built=0
for project in "${projects[@]}"; do
  echo "::group::Discover APK variants for $project"
  task_output="${RUNNER_TEMP:-${TMPDIR:-/tmp}}/tasks-${project//:/_}.txt"
  if ! "$GRADLE" --no-daemon "${project}:tasks" --all > "$task_output"; then
    echo "::warning::Could not list tasks for $project; skipping this project."
    echo "::endgroup::"
    continue
  fi

  mapfile -t variants < <(
    grep -Eo 'assemble[A-Za-z0-9]*(Debug|Release)' "$task_output" | sort -u || true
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
  echo "::error::No Debug or Release APK assemble tasks were found. Check Android application modules and build types."
  exit 1
fi

mapfile -t apks < <(find . -type f -path '*/build/outputs/apk/*' -name '*.apk' -print)
if [[ ${#apks[@]} -eq 0 ]]; then
  echo "::error::Gradle assemble tasks completed but no APK files were generated."
  exit 1
fi

echo "Generated APK files:"
printf ' - %s\n' "${apks[@]}"
