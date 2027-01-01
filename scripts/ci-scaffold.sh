#!/usr/bin/env bash
# Turns this checkout into the app a new project starts from, the way docs/NEW_PROJECT.md does it: renamed, samples removed,
# then from the generators: a feature with a form, a plain screen, a core module, three Room tables, a second database with
# two tables and two preference stores (one preloaded). CI runs `check` and the iOS build on the result (scaffold.yml,
# ios.yml), so a change that breaks rename-template.sh, remove-samples.sh or a generator fails there. It rewrites the
# working tree: it runs only in CI, or locally with --force on a copy (a worktree you can delete).
# Usage: scripts/ci-scaffold.sh [--force]
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root"
[ "${CI:-}" = true ] || [ "${1:-}" = "--force" ] || { echo "error: this rewrites the working tree; run it in CI or pass --force on a copy" >&2; exit 1; }

bash scripts/rename-template.sh --package com.acme.shop --app-name "Acme Shop" --repo-url https://github.com/acme/shop --remove-samples
SCAFFOLD_NO_FORMAT=1 bash scripts/new-feature.sh orders --with-form --with-background-task
SCAFFOLD_NO_FORMAT=1 bash scripts/new-screen.sh orders details
SCAFFOLD_NO_FORMAT=1 bash scripts/new-core-module.sh payments --for data
# The first table takes the placeholder's place at version 1; Room then exports it, as a developer's build would, and the
# second table bumps the version with an auto-migration and a migration test built from that export.
SCAFFOLD_NO_FORMAT=1 bash scripts/new-table.sh orders Order --rows replaced
# shellcheck disable=SC2086 # GRADLE may carry arguments
${GRADLE:-./gradlew} --quiet :core:database:kspAndroidMain
SCAFFOLD_NO_FORMAT=1 bash scripts/new-table.sh orders OrderLine --parent Order
# A second database (ADR 0026): its first table creates it at version 1, Room exports it, and the next table migrates it.
SCAFFOLD_NO_FORMAT=1 bash scripts/new-table.sh orders OrderSnapshot --rows too-old --keep-days 30 --database CacheDatabase --reason "a copy of the server's orders, safe to delete and fetch again."
# shellcheck disable=SC2086 # GRADLE may carry arguments
${GRADLE:-./gradlew} --quiet :core:database:kspAndroidMain
SCAFFOLD_NO_FORMAT=1 bash scripts/new-table.sh orders OrderSnapshotNote --rows user --database CacheDatabase
# A long list is written over several lines, as in the template's own database: a third table must still get its migration.
app_database="$(find core/database/src/commonMain -name AppDatabase.kt)"
perl -i -pe 's{^(\s*)autoMigrations = \[(.*)\],$}{$1autoMigrations = [\n$1    $2,\n$1],}' "$app_database"
SCAFFOLD_NO_FORMAT=1 bash scripts/new-table.sh orders OrderTag --rows sent,too-old --keep-days 90
grep -qF "AutoMigration(from = 2, to = 3)" "$app_database" || { echo "error: new-table.sh added no migration to version 3" >&2; exit 1; }
SCAFFOLD_NO_FORMAT=1 bash scripts/new-store.sh orders OrderFilters
SCAFFOLD_NO_FORMAT=1 bash scripts/new-store.sh orders Checkout --preload
SCAFFOLD_NO_FORMAT=1 bash scripts/new-store.sh orders CheckoutDraft --temporary
# One format pass for everything above (the new package changes the import order), build-logic included.
# --no-build-cache on both: a format task restored from the cache reports success without touching the files.
# shellcheck disable=SC2086 # GRADLE may carry arguments
${GRADLE:-./gradlew} --quiet --no-build-cache ktlintFormat generateModuleGraph
# shellcheck disable=SC2086
${GRADLE:-./gradlew} --quiet --no-build-cache -p build-logic ktlintFormat

# Nothing of the samples or the shell may be left in code (comments may still name them as examples).
# Word boundaries spelled out: \b in an extended regex is a GNU extension, and the iOS job runs on macOS.
b='([^A-Za-z0-9_]|$)'
a='(^|[^A-Za-z0-9_])'
pattern="feature\.(articles|registration|settings|backgroundtasks|publishers|webpages|reports|reminders|privatenote)$b|core\.database\.(articles|backgroundtasks|publishers)|$a(Articles|Registration|Settings|BackgroundTasks|Publishers|Webpages|Reports|Reminders|PrivateNote|Shell)Route$b|$a(articles|registration|settings|backgroundTasks|publishers|webpages|reports|reminders|privatenote|privateNote|shell)Entries$b"
left="$(git grep -n -E "$pattern" -- '*.kt' '*.kts' | grep -v -E '^[^:]+:[0-9]+:[[:space:]]*(\*|/\*|//)' || true)"
[ -z "$left" ] || { echo "error: sample or shell code left:" >&2; echo "$left" >&2; exit 1; }
echo "Scaffolded: com.acme.shop with feature 'orders' (home + create form + details), core:payments, the order, order_line and order_tag tables, a cache database and two stores."