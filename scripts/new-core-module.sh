#!/usr/bin/env bash
# Generates a core module, core/<name>, and registers it everywhere kmp-module-structure asks for.
# Usage: scripts/new-core-module.sh <name> --for data|presentation
#   <name>                one lowercase word, e.g. payments -> :core:payments, CorePaymentsModule
#   --for data            a data-side capability: feature and shared data modules may use it (CoreModules.FOR_DATA)
#   --for presentation    a UI-side capability: feature presentation modules may use it (CoreModules.FOR_PRESENTATION)
# A core module is for a self-contained concern with real surface area; a helper goes into an existing module. The
# generated ADR starts as Proposed: fill it in and get it accepted before the module is used (docs/adr/README.md).
set -euo pipefail

usage() { sed -n '2,8p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
root="$(cd "$(dirname "$0")/.." && pwd)"
# shellcheck source=lib/scaffold.sh
. "$root/scripts/lib/scaffold.sh"

[ $# -eq 3 ] && [ "$2" = "--for" ] || usage
name="$1" side="$3"
[[ "$name" =~ ^[a-z][a-z0-9]*$ ]] || fail "<name> must be one lowercase word (letters and digits), e.g. payments"
case "$side" in
  data) set_name="FOR_DATA" other_layer="presentation" ;;
  presentation) set_name="FOR_PRESENTATION" other_layer="data" ;;
  *) usage ;;
esac

cd "$root"
[ ! -e "core/$name" ] || fail "core/$name already exists"
read_base_package
module_kind="$(find build-logic/convention/src/main -name ModuleKind.kt | head -n 1)"
rules_test="$(find build-logic/convention/src/test -name DependencyRulesTest.kt | head -n 1)"
[ -n "$module_kind" ] || fail "build-logic has no ModuleKind.kt"
[ -n "$rules_test" ] || fail "build-logic has no DependencyRulesTest.kt"
if grep -q "= \"$name\"" "$module_kind"; then fail "CoreModules already has \"$name\""; fi
grep -q "val $set_name = setOf(" "$module_kind" || fail "$module_kind has no $set_name"

Name="$(pascal "$name")"
CONST="$(printf '%s' "$name" | tr '[:lower:]' '[:upper:]')"
pkg="$base.core.$name"
src="core/$name/src/commonMain/kotlin/$(printf '%s' "$pkg" | tr . /)"

echo "Generating core module '$name' ($pkg, $side side)"

# --- The module --------------------------------------------------------------------------------------------------------
write "core/$name/build.gradle.kts" <<EOF
plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.koin)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}
EOF
write "$src/di/Core${Name}Module.kt" <<EOF
package $pkg.di

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/**
 * The bindings of \`core:$name\`. Keep the public API small: an interface and its factory, \`public\` and with KDoc on
 * each (explicit-API mode and Detekt require both, ADR 0018); implementations are \`internal\`. Platform
 * implementations go in androidMain / iosMain with a binding there (kmp-di-koin).
 */
@Module
@ComponentScan("$pkg")
@Configuration
public class Core${Name}Module
EOF

# --- Registration: dependency rules, settings, the app, coverage -------------------------------------------------------
insert_after "$module_kind" '    const val DESIGNSYSTEM = "designsystem"' "    const val $CONST = \"$name\""
CONST="$CONST" SET="$set_name" perl -pi -e 's/^(\s*val $ENV{SET} = setOf\(.*)\)$/$1, $ENV{CONST})/' "$module_kind"
grep -qE "val $set_name = setOf\(.*[( ]$CONST\)" "$module_kind" || fail "could not add $CONST to $set_name in $module_kind"
insert_before_closing_brace "$rules_test" <<EOF

    @Test
    fun \`core $name is a $side capability\`() {
        assertAllowed(":feature:auth:$side", ":core:$name")
        assertForbidden(":feature:auth:$other_layer", ":core:$name")
        assertAllowed(":core:$name", ":core:common")
        assertForbidden(":core:$name", ":core:network")
    }
EOF
insert_after_last settings.gradle.kts 'include(":core:' "include(\":core:$name\")"
insert_after composeApp/build.gradle.kts "implementation(projects.core.designsystem)" "            implementation(projects.core.$name)"
insert_after_last coverage/build.gradle.kts "kover(projects.core." "    kover(projects.core.$name)"

# --- The ADR (Proposed) ------------------------------------------------------------------------------------------------
last="$(find docs/adr -name '[0-9][0-9][0-9][0-9]-*.md' | sed 's|.*/\([0-9]*\)-.*|\1|' | sort -n | tail -n 1)"
number="$(printf '%04d' $((10#${last:-0} + 1)))"
adr="docs/adr/$number-core-$name.md"
today="$(date +%Y-%m-%d)"
write "$adr" <<EOF
# $number. \`core:$name\`

- Status: Proposed
- Date: $today

## Context and problem statement

What concern does \`core:$name\` own, which features need it, and why can't it live in an existing core module
(\`kmp-module-structure\`, "When to create a new \`core:*\` module")?

## Decision

\`core:$name\` is a $side-side core module: $side modules may depend on it (\`CoreModules.$set_name\`), $other_layer modules may
not, and it depends only on \`core:common\`. Its public API is: (list it).

## Consequences

- Good: (what gets simpler)
- Bad: (what it costs: a module to maintain, build time, a dependency)
EOF
insert_after_last docs/adr/README.md "| [$last](" "| [$number]($number-core-$name.md) | \`core:$name\` | Proposed |"

format_sources

cat <<EOF

Generated core/$name and registered it: CoreModules.$CONST in $set_name (build-logic), DependencyRulesTest,
settings.gradle.kts, :composeApp (Koin finds Core${Name}Module) and :coverage. The module graph is regenerated.
Next:
  - Fill in $adr and get it accepted before a feature uses the module
  - Update the dependency matrix in .claude/skills/kmp-module-structure/SKILL.md, then run node scripts/check-skills.mjs
  - Run ./gradlew check, and ./gradlew -p build-logic test for the rules test
EOF