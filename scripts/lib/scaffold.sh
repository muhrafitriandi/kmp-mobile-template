# Shared helpers of the generators (new-feature.sh, new-screen.sh, new-core-module.sh, new-table.sh, new-store.sh). Source it; it needs no arguments.
# Every helper fails loudly: a silent miss would leave generated code unwired.

fail() { echo "error: $*" >&2; exit 1; }

# Pascal case of one lowercase word: orders -> Orders. bash 3.2 (macOS) has no ${name^}.
pascal() { printf '%s%s' "$(printf '%s' "${1:0:1}" | tr '[:lower:]' '[:upper:]')" "${1:1}"; }

# The app's base package, read from the code, so the generators still work after scripts/rename-template.sh.
# Sets: nav_route (NavRoute.kt), base (com.example.app), nav (base.core.navigation), route_dir.
read_base_package() {
  nav_route="$(find core/navigation/src/commonMain -name NavRoute.kt | head -n 1)"
  [ -n "$nav_route" ] || fail "core/navigation has no NavRoute.kt"
  base="$(sed -n 's/^package \(.*\)\.core\.navigation$/\1/p' "$nav_route")"
  [ -n "$base" ] || fail "could not read the base package from $nav_route"
  nav="$base.core.navigation"
  route_dir="$(dirname "$nav_route")/route"
}

# Writes stdin to a file without a final newline (the repository's style; ktlint keeps it that way).
write() { mkdir -p "$(dirname "$1")"; printf '%s' "$(cat)" > "$1"; }

# Text reaches awk through ENVIRON, never -v: macOS awk refuses a -v value with a newline, and -v turns \n into one.

# Keeps a file's own ending after awk rewrote it (awk always ends with a newline).
replace_keeping_ending() {
  local file="$1" tmp="$2"
  if [ -n "$(tail -c 1 "$file")" ]; then printf '%s' "$(cat "$tmp")" > "$file"; else cat "$tmp" > "$file"; fi
  rm -f "$tmp"
}

# Inserts a line after the first line matching a fixed string.
insert_after() {
  local file="$1" anchor="$2" line="$3" tmp
  grep -qF -- "$anchor" "$file" || fail "$file has no line \"$anchor\" to add \"$line\" after"
  tmp="$(mktemp)"
  a="$anchor" l="$line" awk '{ print } !done && index($0, ENVIRON["a"]) { print ENVIRON["l"]; done = 1 }' "$file" > "$tmp"
  replace_keeping_ending "$file" "$tmp"
}

# Inserts after the last line that contains a fixed string (keeps lists such as includes in order).
insert_after_last() {
  local file="$1" anchor="$2" line="$3" last
  last="$(grep -nF -- "$anchor" "$file" | tail -n 1 | cut -d: -f2-)"
  [ -n "$last" ] || fail "$file has no line containing \"$anchor\""
  insert_after "$file" "$last" "$line"
}

# insert_after_last with a fallback anchor, for lists that may still be empty (the app after remove-samples.sh).
insert_after_last_or() {
  local file="$1" anchor="$2" fallback="$3" line="$4"
  if grep -qF -- "$anchor" "$file"; then insert_after_last "$file" "$anchor" "$line"; else insert_after_last "$file" "$fallback" "$line"; fi
}

# Inserts lines (stdin) before the last line of a file that is exactly "}": the end of the file's main declaration.
insert_before_closing_brace() {
  local file="$1" tmp
  grep -qx '}' "$file" || fail "$file has no closing \"}\" line to add to"
  tmp="$(mktemp)"
  block="$(cat)" awk '{ lines[NR] = $0 } $0 == "}" { last = NR } END { for (i = 1; i <= NR; i++) { if (i == last) print ENVIRON["block"]; print lines[i] } }' "$file" > "$tmp"
  replace_keeping_ending "$file" "$tmp"
}

# Adds lines (stdin) at the end of a class's body, and gives the class a body when it has none (ktlint removes an empty
# one, as in the shell's AppDatabase). The class header is one line: "[modifiers] class <Name>[ : …][ {]".
add_to_class_body() {
  local file="$1" class="$2" tmp
  grep -qE "^[a-z ]*class $class([^A-Za-z0-9_]|\$)" "$file" || fail "$file has no class $class to add to"
  tmp="$(mktemp)"
  # Blank lines inside the body wait until a member follows; an empty body gets the block without its leading blank line.
  block="$(cat)" class="$class" awk '
    function body(   b) { b = ENVIRON["block"]; if (!members) sub(/^\n+/, "", b); return b }
    !found && $0 ~ ("^[a-z ]*class " ENVIRON["class"] "([^A-Za-z0-9_]|$)") {
      found = 1
      if ($0 ~ /\{[[:space:]]*$/) { inside = 1; print; next }
      print $0 " {"; print body(); print "}"; next
    }
    inside && $0 == "}" { print body(); print; inside = 0; next }
    inside && $0 == "" { blanks++; next }
    inside { for (; blanks > 0; blanks--) print ""; members = 1 }
    { print }' "$file" > "$tmp"
  replace_keeping_ending "$file" "$tmp"
}

# Adds an import after the package line unless the file has it; ktlintFormat sorts it afterwards.
add_import() {
  local file="$1" import="$2"
  grep -qx "import $import" "$file" || insert_after "$file" "package " "import $import"
}

# The list of every screen, which the tests that go through all of them use (core:testing).
app_routes() { find core/testing/src/commonMain -name AppRoutes.kt | head -n 1; }

# Adds a route to that list. Usage: add_app_route <Feature> <Screen>
add_app_route() {
  local file
  file="$(app_routes)"
  [ -n "$file" ] || fail "core/testing has no AppRoutes.kt"
  add_import "$file" "$nav.route.$1Route"
  insert_after "$file" "val appRoutes: List<NavRoute> = listOf(" "    $1Route.$2,"
}

# The app's languages, read from AppLanguages.supported (the first is the default, in values/). Sets: languages.
read_languages() {
  local file
  file="$(find core/common/src/commonMain -name AppLanguages.kt | head -n 1)"
  [ -n "$file" ] || fail "core/common has no AppLanguages.kt"
  languages="$(sed -n 's/.*val supported: List<String> = listOf(\(.*\)).*/\1/p' "$file" | tr -d '" ' | tr , ' ')"
  [ -n "$languages" ] || fail "could not read AppLanguages.supported from $file"
}

# Adds <string> lines (stdin) to a module's strings in every app language: values/ gets them as they are, every other
# language a copy to translate (LocalizationTest: the same keys in every locale). Creates the files when missing. The
# build adds the old language codes Android still reports (values-in from values-id), so they are never written here.
# Usage: add_strings <composeResources dir> <generator name> <<< '    <string name="a">A</string>'
add_strings() {
  local dir="$1" generator="$2" lines file language
  lines="$(cat)"
  read_languages
  for language in $languages; do
    if [ "$language" = "$(printf '%s\n' $languages | head -n 1)" ]; then file="$dir/values/strings.xml"; else file="$dir/values-$language/strings.xml"; fi
    if [ ! -e "$file" ]; then
      if [ "$file" = "$dir/values/strings.xml" ]; then
        printf '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n</resources>' | write "$file"
      else
        printf '<?xml version="1.0" encoding="utf-8"?>\n<!-- Copied from values/ by %s: translate before release. -->\n<resources>\n</resources>' "$generator" | write "$file"
      fi
    fi
    local tmp
    tmp="$(mktemp)"
    block="$lines" awk '$0 == "</resources>" { print ENVIRON["block"] } { print }' "$file" > "$tmp"
    replace_keeping_ending "$file" "$tmp"
  done
}

# Sorts the imports the generator added and regenerates the module graph in docs/ARCHITECTURE.md. GRADLE overrides the
# command (split on spaces); SCAFFOLD_NO_FORMAT=1 skips it (a generator calling another formats once at the end).
# No build cache: a cached format task restores its report without formatting the files again.
format_sources() {
  [ "${SCAFFOLD_NO_FORMAT:-}" = 1 ] && return 0
  # shellcheck disable=SC2086 # GRADLE may carry arguments, e.g. an init script
  ${GRADLE:-./gradlew} --quiet --no-build-cache ktlintFormat generateModuleGraph
}