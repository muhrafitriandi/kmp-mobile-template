<!--
SKILL TEMPLATE
How to use: copy this file to `.claude/skills/<skill-name>/SKILL.md`, fill every <placeholder>, delete every
HTML guidance comment (including this one: the finished file must start with the `---` frontmatter line), and
delete the optional sections you don't need (never leave one empty).
The rules behind this template are in `.claude/skills/README.md` [Adding or changing a skill](README.md#adding-or-changing-a-skill).
There are two variants: the KNOWLEDGE SKILL (most skills, below) and the WORKFLOW SKILL (at the end of this file).
This file is not a skill: Claude Code loads only `<folder>/SKILL.md`.
-->
---
name: <skill-name>
description: |
  <Topic> for this <stack, e.g. Kotlin Multiplatform (Android + iOS)> template - <the owned topics as a comma-separated list of concrete names: APIs, classes, files, rules, e.g. "Result<D, E> with Success/Failure, DataError, safeApiCall, …">. Use this skill whenever <the actions that need it: creating, reviewing, fixing, deciding X>. <Optional: Do NOT use this skill for <neighbour topic> (see <owner-skill>).> Trigger on phrases like "<phrase>", "<API name>", "<class name>", "<error message>", "<name used by other styles that people will type>", or "<phrase>".
---
<!--
description: says WHEN to load the skill, not how to do the work. 1 paragraph.
- Topics: concrete names a reader would search for, not adjectives.
- Trigger phrases: 15–30, quoted; include the names other codebases use (onAction, NavHost, …) so porting requests trigger it.
- name: kebab-case, identical to the folder name.
-->

# <Title>

<One paragraph: what this skill covers, where the code lives (modules, source sets such as `commonMain` / `androidMain` / `iosMain`), and which platforms it runs on. State the hard platform constraint, if any, e.g. "no Android-only APIs in `commonMain`".>

> For <neighbour topic>, see **<owner-skill>**; for <topic>, **<owner-skill>**; for <topic>, **<owner-skill>**.

<!-- Link to the owner of every neighbouring topic instead of copying it ([Ownership rules](README.md#ownership-rules)). -->

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[<Domain>]** | General <domain, e.g. Compose / Kotlin / DI / Testing> practice: true in any codebase |
| **[<Platform>]** | What changes because the code must run on <platforms, e.g. Android **and** iOS> |
| **[Project]** | A mandatory rule of this template, often enforced by the build (<enforcers, e.g. Konsist in `:architecture-test`, a convention plugin, a parity test>) |

<!-- Use [Project] plus one or two general tags. Every rule bullet below starts with one tag. -->

This skill applies to the template and to every project created from it (<new-project doc, e.g. `docs/NEW_PROJECT.md`>). How to read its examples:
- **`(live code)`** marks code in <modules every project keeps>, which every project keeps.
- **`<reference feature>`** examples come from the template's reference feature. A new project copies it into its first feature and then deletes it ([<doc section>](<doc path>#<anchor>)). The pattern holds for every feature; the names are the reference feature's.
- Every other name (<a few example names>) is **illustrative**.

Versions the template had when this skill was last checked: <Library x.y.z, Library x.y.z>. Your project's `<version catalog path>` is authoritative; never trust a version number from this text.

<!-- OPTIONAL: skills that name no library drop the versions line. -->

| API | Artifact (`<source set>`) | Added by |
| --- | --- | --- |
| `<ApiName>`, `<ApiName>` | `<group:artifact>` | `<convention plugin or build file>` |

<!-- OPTIONAL: only for skills that use libraries. "Added by" names who puts the artifact on the classpath, so nobody adds it by hand. -->

---

## Principles

<!-- OPTIONAL: 3–6 rules that hold across every section below. -->

- **[Project] <Rule in one sentence>.** <Why, and what enforces it.>
- **[<Domain>] <Rule>.** <Why.>

---

## <Topic>

<!--
One section per thing the reader builds or decides. Repeat this block as many times as needed.
Order sections the way the reader meets them while doing the task (structure → details → edge cases).
-->

<One or two sentences: what this is for and when you need it.>

```kotlin
// <module/path/File.kt> (live code)            ← or: // Illustrative
<the shortest example that shows the rule; copied word for word when it is live code>
```

- **[Project] <Rule>.** <Why. What enforces it (test name, plugin, lint rule), or "not enforced".>
- **[<Platform>] <What differs on a platform and what to do about it>.**
- **[<Domain>] <General rule>.** <Why.>

<!--
Example rules:
- Live code is copied exactly, with its path. If the code changes, the excerpt must change in the same commit.
- Illustrative code still follows every project rule (naming, tokens, error types, source set).
- Show a ✗ Bad / ✓ Good pair only when the mistake is likely.
- Names in backticks must exist in the code or be marked illustrative.
-->

---

## Coming from another style

<!-- OPTIONAL: for the patterns people bring from other codebases, older skill versions or tutorials. -->

| Elsewhere | Here |
| --- | --- |
| `<their name or pattern>` | `<this project's name or pattern>` ([<section>](#<anchor>)) |

---

## Naming

<!-- OPTIONAL: only for skills that introduce named things. -->

| Thing | Pattern | Example |
| --- | --- | --- |
| <thing> | `<Pattern>` | `<Example>` |

---

## Anti-patterns

<!-- OPTIONAL: mistakes worth a table because they are common. Don't repeat the Coming-from table. -->

| Don't | Do instead | Why |
| --- | --- | --- |
| <mistake> | <fix> ([<section>](#<anchor>)) | <consequence> |

---

## Checklist: <the task this skill is used for, e.g. "a new screen">

<!-- Every item verifiable by reading the change; in the order the work is done; one line each; link the section. -->

- [ ] <Verifiable step> ([<section>](#<anchor>)).
- [ ] <Verifiable step>.
- [ ] Tests: <which tests, where they run> (**<testing skill>**).

<!--
====================================================================================================
WORKFLOW SKILL VARIANT
For skills that run a procedure instead of teaching code (e.g. git-commit). Use this whole shape instead of
the knowledge-skill file above. No rule tags, versions line or live-code markers.
====================================================================================================

---
name: <skill-name>
description: |
  <What the procedure does, in one sentence>. Use when <the user's request or situation>. <Hard limits, e.g. "Never pushes.">. Trigger on phrases like "<phrase>", "/<command>", or "<phrase>".
---

# <Title>

## Overview
<What it does and what it never does, 2–4 lines.>

## When to use / when not
- Use when <…>.
- Don't use when <…>; use <other skill or action> instead.

## Workflow
1. <Step: what to run or read, and what to decide from it.>
2. <Step.>
3. <Step: how to report the result to the user.>

## Rules
<The format or conventions the procedure must produce, with one short example.>

## Safety and red flags
- Stop and ask when <…>.
- Never <irreversible action> unless the user asked for it.

## Edge cases
| Situation | Do |
| --- | --- |
| <situation> | <action> |
-->
