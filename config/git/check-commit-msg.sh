#!/bin/sh
# Conventional Commits check for the commit-msg hook (lefthook.yml). Usage: check-commit-msg.sh <commit message file>
# Allowed: "<type>(<optional scope>)<optional !>: <description>", plus git's own merge, revert, fixup and squash messages.

message_file="$1"
if [ ! -f "$message_file" ]; then
  echo "check-commit-msg: no commit message file given" >&2
  exit 2
fi

# The first line that is not a comment is the subject.
subject=$(grep -v '^#' "$message_file" | head -n 1)

case "$subject" in
  "Merge "* | "Revert \""* | "fixup! "* | "squash! "* | "amend! "*) exit 0 ;;
esac

pattern='^(feat|fix|docs|style|refactor|perf|test|build|ci|chore|revert)(\([a-z0-9._/-]+\))?!?: [^ ].*$'
if printf '%s\n' "$subject" | grep -Eq "$pattern"; then
  exit 0
fi

cat >&2 <<EOF
Commit message doesn't follow Conventional Commits:
  $subject

Use: <type>(<scope>)!: <description>
  type: feat, fix, docs, style, refactor, perf, test, build, ci, chore, revert
  e.g. feat(articles): load the next page on scroll
EOF
exit 1