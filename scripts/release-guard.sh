#!/usr/bin/env bash
# Reads the app's version, and guards releases: a change to the app's sources must bump the version and add its
# changelog, or say why not in a `No-Release:` git trailer, because CI publishes a release only for a new version.
#
#   scripts/release-guard.sh version-name [REV]   prints versionName at REV (default HEAD)
#   scripts/release-guard.sh check BASE           fails if BASE..HEAD changes app/src/main without a release
#
# BASE is the pull request's base commit, or the commit a push to main started from; the diff and the commits are
# taken from its merge base with HEAD, so a base that moved on since the branch started counts only this branch.
set -euo pipefail

gradle_file=app/build.gradle.kts
changelogs=fastlane/metadata/android/en-US/changelogs

# The literal `name = value` in the module's defaultConfig, quoted or not. F-Droid reads the same literals.
version_field() {
  local rev=$1 name=$2 value
  value=$(git show "$rev:$gradle_file" | sed -n "s/^ *$name = \"\{0,1\}\([^\"]*\)\"\{0,1\}\$/\1/p")
  if [ -z "$value" ]; then
    echo "error: no $name literal in $gradle_file at $rev" >&2
    exit 1
  fi
  printf '%s\n' "$value"
}

check() {
  local base start
  base=$1
  # A push that creates a branch has no previous commit; GitHub sends all zeros.
  if [[ $base =~ ^0+$ ]]; then
    echo "A new branch: no earlier commit to check against."
    return
  fi
  if ! start=$(git merge-base "$base" HEAD); then
    echo "error: can't find a merge base of $base and HEAD; is the history fetched?" >&2
    exit 1
  fi
  if git diff --quiet "$start" HEAD -- app/src/main; then
    echo "No change under app/src/main; no release needed."
    return
  fi
  local reasons
  reasons=$(git log --format='%(trailers:key=No-Release,valueonly)' "$start..HEAD" | sed '/^[[:space:]]*$/d')
  if [ -n "$reasons" ]; then
    echo "app/src/main changed without a release, as a No-Release trailer says:"
    printf '  %s\n' "$reasons"
    return
  fi
  local old_name new_name old_code new_code changelog
  old_name=$(version_field "$start" versionName)
  new_name=$(version_field HEAD versionName)
  old_code=$(version_field "$start" versionCode)
  new_code=$(version_field HEAD versionCode)
  changelog=$changelogs/$new_code.txt
  if [ "$new_name" = "$old_name" ] || [ "$new_code" -le "$old_code" ]; then
    echo "error: app/src/main changed, but the version is still $old_name ($old_code). Bump versionName and" \
      "versionCode in $gradle_file and add $changelogs/<versionCode>.txt, or add a 'No-Release: <reason>'" \
      "trailer to a commit." >&2
    exit 1
  fi
  if ! git cat-file -e "HEAD:$changelog" 2> /dev/null; then
    echo "error: the version is bumped to $new_name ($new_code), but $changelog is missing." >&2
    exit 1
  fi
  echo "Version bumped from $old_name ($old_code) to $new_name ($new_code), with $changelog."
}

case "${1:-}" in
  version-name) version_field "${2:-HEAD}" versionName ;;
  check)
    if [ $# -ne 2 ]; then
      echo "usage: $0 check BASE" >&2
      exit 2
    fi
    check "$2"
    ;;
  *)
    echo "usage: $0 version-name [REV] | check BASE" >&2
    exit 2
    ;;
esac
