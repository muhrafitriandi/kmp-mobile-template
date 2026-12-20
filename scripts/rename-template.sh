#!/usr/bin/env bash
# Turns this template into a new app: package, application id, app name, project name and repository URL.
# Usage: scripts/rename-template.sh --package com.acme.shop --app-name "Acme Shop" --repo-url https://github.com/acme/shop [--remove-samples|--keep-samples]
# Run it once, on a clean git tree, from any directory. It asks whether to remove the sample features unless a flag says. Guide: docs/NEW_PROJECT.md.
set -euo pipefail

OLD_PACKAGE="com.yandey.kmplate"
OLD_APP_NAME="KMPlate"           # display name, xcscheme names
OLD_IDENTIFIER="Kmplate"         # class prefix (KmplateApplication, KmplateApp)
OLD_ROOT_PROJECT="Kmpmobiletemplate"
OLD_REPO_SLUG="muhrafitriandi/kmp-mobile-template"

usage() { sed -n '2,4p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
fail() { echo "error: $*" >&2; exit 1; }

package="" app_name="" repo_url="" samples="ask"
while [ $# -gt 0 ]; do
  case "$1" in
    --package) package="${2:-}"; shift 2 ;;
    --app-name) app_name="${2:-}"; shift 2 ;;
    --repo-url) repo_url="${2:-}"; shift 2 ;;
    --remove-samples) samples="remove"; shift ;;
    --keep-samples) samples="keep"; shift ;;
    *) usage ;;
  esac
done
[ -n "$package" ] && [ -n "$app_name" ] && [ -n "$repo_url" ] || usage

# Validate before touching anything: a bad value would end up in hundreds of files.
[[ "$package" =~ ^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$ ]] || fail "--package must look like com.acme.shop (lowercase, at least two segments)"
[ "$package" != "$OLD_PACKAGE" ] || fail "--package is still $OLD_PACKAGE"
[[ "$app_name" =~ ^[A-Za-z][A-Za-z0-9\ ]*$ ]] || fail "--app-name must start with a letter and use only letters, digits and spaces"
[[ "$repo_url" =~ ^https://github\.com/([^/]+/[^/]+)$ ]] || fail "--repo-url must look like https://github.com/owner/repo"
repo_slug="${BASH_REMATCH[1]%.git}"

cd "$(git rev-parse --show-toplevel)"
git grep -q "$OLD_PACKAGE" -- settings.gradle.kts gradle/libs.versions.toml || fail "this tree is already renamed (no $OLD_PACKAGE in the version catalog)"
[ -z "$(git status --porcelain)" ] || fail "commit or stash your changes first, so the rename is one reviewable diff"

# "Acme Shop" → AcmeShop (classes, project name), ACMESHOP (xcconfig keys), acmeshop (storage names).
identifier="$(printf '%s' "$app_name" | perl -pe 's/(\w+)/\u$1/g; s/[^A-Za-z0-9]//g')"
upper="$(printf '%s' "$identifier" | tr '[:lower:]' '[:upper:]')"
lower="$(printf '%s' "$identifier" | tr '[:upper:]' '[:lower:]')"
old_path="${OLD_PACKAGE//.//}"
new_path="${package//.//}"

echo "Renaming $OLD_PACKAGE → $package, \"$OLD_APP_NAME\" → \"$app_name\", $OLD_IDENTIFIER → $identifier, $OLD_REPO_SLUG → $repo_slug"

# 0. Strip what only the template repo needs: its roadmap and release history, the scaffold CI (scripts/ci-scaffold.sh),
#    the template-only blocks in the docs and workflows,
#    and its version (a new app starts at 0.1.0). This script removes itself at the very end.
git rm -q --ignore-unmatch docs/ROADMAP.md CHANGELOG.md scripts/ci-scaffold.sh .github/workflows/scaffold.yml
perl -0pi -e 's{\n  # template-only .*?  # /template-only\n}{\n}gs' .github/workflows/ios.yml
perl -0pi -e 's{<!-- template-only -->.*?<!-- /template-only -->\r?\n(?:\r?\n)?}{}gs' README.md CLAUDE.md docs/ARCHITECTURE.md
perl -pi -e 's/("\.":\s*)"[^"]+"/${1}"0.1.0"/' .release-please-manifest.json
perl -pi -e 's/^(project-version-name = )"[^"]+"/${1}"0.1.0"/' gradle/libs.versions.toml
perl -pi -e 's/^MARKETING_VERSION=[^ ]+/MARKETING_VERSION=0.1.0/; s/^CURRENT_PROJECT_VERSION=.*/CURRENT_PROJECT_VERSION=1/' iosApp/Configuration/Config.xcconfig

# 1. Move every source folder of the old package (all modules and build-logic).
git ls-files | grep "/$old_path/" | sed "s#/$old_path/.*#/$old_path#" | sort -u | while read -r dir; do
  target="${dir%"$old_path"}$new_path"
  mkdir -p "$(dirname "$target")"
  git mv "$dir" "$target"
  rmdir -p "$(dirname "$dir")" 2>/dev/null || true
done

# 2. Files and folders named after the template (Room schema folder, Xcode schemes, KmplateApplication.kt).
git ls-files | grep -F -e "$OLD_PACKAGE" -e "$OLD_APP_NAME" -e "$OLD_IDENTIFIER" | while read -r file; do
  renamed="$(printf '%s' "$file" | perl -pe "s/\Q$OLD_PACKAGE\E/$package/g; s/\Q$OLD_APP_NAME\E/$app_name/g; s/\Q$OLD_IDENTIFIER\E/$identifier/g")"
  mkdir -p "$(dirname "$renamed")"
  git mv "$file" "$renamed"
  rmdir -p "$(dirname "$file")" 2>/dev/null || true
done
git ls-files | grep -i kmplate && fail "these paths still contain the template name"

# 3. Text replacement in tracked text files (-I skips binaries). CHANGELOG.md keeps the template's history.
export OLD_PACKAGE OLD_APP_NAME OLD_IDENTIFIER OLD_ROOT_PROJECT OLD_REPO_SLUG package app_name identifier upper lower repo_slug old_path new_path
git grep -Il -i -e kmplate -e "$OLD_ROOT_PROJECT" -e "$OLD_REPO_SLUG" -- . ':!CHANGELOG.md' | while read -r file; do
  perl -pi -e '
    BEGIN { ($oe = $ENV{OLD_PACKAGE}) =~ s/\./\\./g; ($ne = $ENV{package}) =~ s/\./\\./g; }
    s/\Q$oe\E/$ne/g;                                  # escaped in regexes: com\.yandey\.kmplate
    s/\Q$ENV{OLD_PACKAGE}\E/$ENV{package}/g;
    s/\Q$ENV{old_path}\E/$ENV{new_path}/g;
    s/\Q$ENV{OLD_REPO_SLUG}\E/$ENV{repo_slug}/g;
    s/\Q$ENV{OLD_ROOT_PROJECT}\E/$ENV{identifier}/g;
    s/\Q$ENV{OLD_APP_NAME}\E/$ENV{app_name}/g;
    s/KMPLATE/$ENV{upper}/g;
    s/\Q$ENV{OLD_IDENTIFIER}\E/$ENV{identifier}/g;
    s/kmplate/$ENV{lower}/g;
  ' "$file"
done

left="$(git grep -I -i -l kmplate -- . ':!CHANGELOG.md' ':!scripts/rename-template.sh' || true)"
[ -z "$left" ] || fail "still mentions the template name, check by hand: $left"

# 4. The sample features (articles, settings, registration): remove them now, in the same diff, or keep them as examples.
if [ "$samples" = "ask" ]; then
  if [ -t 0 ]; then
    read -r -p "Remove the sample features (articles, settings, registration) now? You can run scripts/remove-samples.sh later. [y/N] " answer
    case "$answer" in [yY]*) samples="remove" ;; *) samples="keep" ;; esac
  else
    samples="keep"
  fi
fi
if [ "$samples" = "remove" ]; then
  git add -A
  bash scripts/remove-samples.sh --allow-dirty
fi

echo
echo "Done. Review with 'git status' and 'git diff --stat', then:"
echo "  ./gradlew ktlintFormat generateModuleGraph && ./gradlew -p build-logic ktlintFormat   # the new package changes the import order"
echo "  ./gradlew :androidApp:assembleDevDebug check"
if [ "$samples" = "keep" ]; then
  echo "Next steps (your first feature, the samples, CI setup): docs/NEW_PROJECT.md. Remove the samples later with scripts/remove-samples.sh."
else
  echo "Next steps (your first feature, CI setup): docs/NEW_PROJECT.md"
fi

# A one-shot tool: remove it last (bash already holds the open file).
git rm -qf scripts/rename-template.sh