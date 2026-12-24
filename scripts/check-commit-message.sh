#!/bin/sh
# Checks that the first line of a commit message follows Conventional Commits.
# Usage: check-commit-message.sh <file>, or pass the message on stdin.
subject=$(head -n 1 "${1:-/dev/stdin}" | tr -d '\r')

# Git writes merge commit messages itself.
case "$subject" in "Merge "*) exit 0 ;; esac

types='feat|fix|docs|style|refactor|perf|test|build|ci|chore|revert'

fail() {
    echo "Bad commit message: $subject" >&2
    echo "$1" >&2
    echo "Expected: <type>(<optional scope>): <description>, for example: fix(player): stop on focus loss" >&2
    exit 1
}

printf '%s\n' "$subject" | LC_ALL=C grep -Eq "^($types)(\([a-z0-9._/-]+\))?!?: [^A-Z[:space:]]" ||
    fail "Allowed types: $types. The description starts in lower case."
if printf '%s\n' "$subject" | LC_ALL=C grep -q '[^ -~]'; then fail "Write the first line in English."; fi
case "$subject" in *.) fail "Remove the final period." ;; esac
[ "${#subject}" -le 72 ] || fail "The first line is ${#subject} characters long, the limit is 72."
