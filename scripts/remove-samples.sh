#!/usr/bin/env bash
# Removes the sample features (articles, registration, backgroundtasks, publishers, webpages, reports, reminders, privatenote, settings) and leaves an empty app shell that builds and passes check.
# Usage: scripts/remove-samples.sh [--keep-settings] [--allow-dirty]
# Run it on a clean git tree, from any directory. Then: ./gradlew ktlintFormat generateModuleGraph check. Guide: docs/NEW_PROJECT.md.
set -euo pipefail

usage() { sed -n '2,4p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
fail() { echo "error: $*" >&2; exit 1; }

keep_settings=false allow_dirty=false
while [ $# -gt 0 ]; do
  case "$1" in
    --keep-settings) keep_settings=true; shift ;;
    --allow-dirty) allow_dirty=true; shift ;;
    *) usage ;;
  esac
done

cd "$(git rev-parse --show-toplevel)"
[ -d feature/articles ] || fail "the samples are already removed (no feature/articles)"
$allow_dirty || [ -z "$(git status --porcelain)" ] || fail "commit or stash your changes first, so the removal is one reviewable diff"

# articles is the start route and links to the others, so it always goes with them; settings (the theme) may stay.
samples="articles registration backgroundtasks publishers webpages reports reminders privatenote"
$keep_settings || samples="$samples settings"
echo "Removing the samples: $samples"

PACKAGE="com.yandey.kmplate"
PACKAGE_PATH="${PACKAGE//.//}"

# 1. The samples' own files: their modules, routes, Room tables and the schemas of those tables.
for sample in $samples; do
  git rm -rqf "feature/$sample"
  rm -rf "feature/$sample" # build output git doesn't track
  # A route is named in PascalCase (BackgroundTasksRoute for backgroundtasks): match it without case.
  route_dir="core/navigation/src/commonMain/kotlin/$PACKAGE_PATH/core/navigation/route"
  route="$(find "$route_dir" -maxdepth 1 -iname "${sample}Route.kt" | head -n 1)"
  [ -n "$route" ] || fail "no route file for $sample in $route_dir"
  git rm -qf "$route"
  for dir in core/database/src/*/kotlin/"$PACKAGE_PATH/core/database/$sample"; do
    [ -d "$dir" ] && git rm -rqf "$dir"
  done
done
git rm -rqf --ignore-unmatch core/database/schemas
rmdir feature 2>/dev/null || true

# 2. Markers in the shared code (a line ending in "// sample:<name>", a "// sample:start <names>" … "// sample:end" block,
#    "// shell:<name> <code>" lines that take their place, "// sample:file <name>" for a whole file), plus every import,
#    include and project dependency of a removed sample.
export REMOVED="$samples" PACKAGE
git ls-files '*.kt' '*.kts' | while read -r file; do
  if perl -ne 'BEGIN { %r = map { $_ => 1 } split " ", $ENV{REMOVED} } $found = 1 if m{^\s*// sample:file (\w+)} && $r{$1}; END { exit($found ? 0 : 1) }' "$file"; then
    git rm -qf "$file"
    continue
  fi
  perl -i -ne '
    BEGIN { %r = map { $_ => 1 } split " ", $ENV{REMOVED}; ($p = $ENV{PACKAGE}) =~ s/\./\\./g; $names = join "|", keys %r; $skip = 0 }
    if ($skip) { $skip = 0 if m{^\s*// sample:end\s*$}; next }
    if (m{^\s*// sample:start ([\w ]+?)\s*$}) { my @n = split " ", $1; if (grep { $r{$_} } @n) { $skip = 1; next } }
    next if m{// sample:(\w+)\s*$} && $r{$1};
    s{^(\s*)// shell:(\w+) (.*)$}{$r{$2} ? "$1$3" : $&}e;
    next if m{^import $p\.feature\.($names)\.};
    next if m{^import $p\.core\.database\.($names)\.};
    if (m{^import $p\.core\.navigation\.route\.(\w+)Route$}) { next if $r{lc $1} }
    next if $ARGV =~ /\.kts$/ && (m{projects\.feature\.($names)\.} || m{":feature:($names):});
    print;
  ' "$file"
  # Two blocks cut next to each other leave a run of blank lines, which ktlint won't always collapse in one pass.
  git diff --quiet -- "$file" || perl -0pi -e 's/\n{3,}/\n\n/g' "$file"
done

# The code that now names the shell's route and table needs their imports (a comment can't sit in an import list, so
# they aren't markers); ktlintFormat sorts them.
add_import() { grep -q "^import $2\$" "$1" || perl -0pi -e "s/^(package [^\n]+\n)/\$1\nimport $2\n/" "$1"; }
for file in $(git grep -l -E 'ShellRoute([^A-Za-z0-9_]|$)' -- '*.kt'); do add_import "$file" "$PACKAGE.core.navigation.route.ShellRoute"; done
for file in $(git grep -l -E 'PlaceholderEntity([^A-Za-z0-9_]|$)' -- '*.kt' ':!architecture-test'); do add_import "$file" "$PACKAGE.core.database.placeholder.PlaceholderEntity"; done

# 3. The empty shell: a start screen in :composeApp, its route, and the one table Room needs until a feature adds its own.
write() { mkdir -p "$(dirname "$1")"; cat > "$1"; }

write "core/navigation/src/commonMain/kotlin/$PACKAGE_PATH/core/navigation/route/ShellRoute.kt" <<EOF
package $PACKAGE.core.navigation.route

import $PACKAGE.core.navigation.NavRoute
import kotlinx.serialization.Serializable

/** The empty app's start screen (scripts/remove-samples.sh). Delete it when your first feature becomes the start route. */
@Serializable // on the group too: subclassesOfSealed needs the sealed serializer
sealed interface ShellRoute : NavRoute {
    /** A placeholder screen. */
    @Serializable
    data object Home : ShellRoute
}
EOF

write "composeApp/src/commonMain/kotlin/$PACKAGE_PATH/ShellHome.kt" <<EOF
package $PACKAGE

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.navigation3.runtime.EntryProviderScope
import $PACKAGE.composeapp.generated.resources.Res
import $PACKAGE.composeapp.generated.resources.shell_home_body
import $PACKAGE.composeapp.generated.resources.shell_home_title
import $PACKAGE.core.designsystem.component.EmptyState
import $PACKAGE.core.designsystem.preview.AppPreviewWrapper
import $PACKAGE.core.designsystem.preview.PreviewRtl
import $PACKAGE.core.navigation.NavRoute
import $PACKAGE.core.navigation.route.ShellRoute
import org.jetbrains.compose.resources.stringResource

/** The empty app's start screen, until the first feature (scripts/new-feature.sh) replaces [ShellRoute.Home] in App(). */
internal fun EntryProviderScope<NavRoute>.shellEntries() {
    entry<ShellRoute.Home> { ShellHomeScreen() }
}

@Composable
private fun ShellHomeScreen() {
    EmptyState(title = stringResource(Res.string.shell_home_title), body = stringResource(Res.string.shell_home_body), modifier = Modifier.fillMaxSize())
}

@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ShellHomeScreenPreview() {
    ShellHomeScreen()
}
EOF

for locale in values values-id; do
  case "$locale" in
    values) title="Your app starts here" body="Add your first feature with scripts/new-feature.sh." ;;
    *) title="Aplikasi Anda dimulai di sini" body="Tambahkan fitur pertama Anda dengan scripts/new-feature.sh." ;;
  esac
  TITLE="$title" BODY="$body" perl -0pi -e 's|</resources>|    <string name="shell_home_title">$ENV{TITLE}</string>\n    <string name="shell_home_body">$ENV{BODY}</string>\n</resources>|' \
    "composeApp/src/commonMain/composeResources/$locale/strings.xml"
done

write "core/database/src/commonMain/kotlin/$PACKAGE_PATH/core/database/placeholder/PlaceholderEntity.kt" <<EOF
package $PACKAGE.core.database.placeholder

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import $PACKAGE.core.database.RowEnd
import $PACKAGE.core.database.RowsLiveUntil

/**
 * Room needs at least one table. This one holds nothing: replace it with your first feature's entity in AppDatabase,
 * keep the version at 1 until the app ships, and delete this file (scripts/remove-samples.sh).
 *
 * @property id The row id.
 */
@RowsLiveUntil(RowEnd.REPLACED)
@Entity(tableName = "placeholder")
data class PlaceholderEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
) {
    /** The row id. */
    companion object {
        /** The id of the one row it could have. */
        const val SINGLE_ROW_ID: Int = 0
    }
}
EOF
# The project's Kotlin files have no final newline (ktlint).
for file in "core/navigation/src/commonMain/kotlin/$PACKAGE_PATH/core/navigation/route/ShellRoute.kt" \
  "composeApp/src/commonMain/kotlin/$PACKAGE_PATH/ShellHome.kt" \
  "core/database/src/commonMain/kotlin/$PACKAGE_PATH/core/database/placeholder/PlaceholderEntity.kt"; do
  perl -0pi -e 's/\n+\z//' "$file"
done
git add -A

# 4. Nothing of a removed sample may be left in the code.
left="$(git grep -n -E "sample:($(echo "$samples" | tr ' ' '|'))\b|shell:($(echo "$samples" | tr ' ' '|')) " -- '*.kt' '*.kts' || true)"
[ -z "$left" ] || fail "markers left behind, check by hand:
$left"

echo
echo "Done. Review with 'git status', then:"
echo "  ./gradlew ktlintFormat generateModuleGraph check   # ktlintFormat drops the imports the samples used"
echo "Docs that still mention the samples (examples in skills are skipped by check-skills): git grep -l -i -e articles -e registration -e backgroundtasks -e publishers -e webpages -e reports -e reminders -e privatenote -- '*.md'"
echo "Next: your first feature, bash scripts/new-feature.sh <name> (docs/NEW_PROJECT.md)."
