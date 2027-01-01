#!/usr/bin/env node
// Checks .claude/skills (see .claude/skills/README.md, "Done means"). No dependencies.
//   node scripts/check-skills.mjs              frontmatter, links, live code, banned text
//   node scripts/check-skills.mjs --strict     also flags comments added inside live code
//   node scripts/check-skills.mjs --self-test  checks the heading slug rules
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const skillsDir = path.join(root, '.claude', 'skills');
const strict = process.argv.includes('--strict');
const MAX_DESCRIPTION = 1024; // Agent Skills limit: longer descriptions are cut or dropped from the skill listing
const SOURCE_FILES = /\.(kt|kts|toml|xcconfig|properties|yml|swift)$/;

// GitHub heading anchors: drop links, backticks and emphasis, lowercase, keep letters/digits/space/-/_, spaces become -.
const plain = (s) => s.replace(/\[([^\]]*)\]\([^)]*\)/g, '$1').replace(/[`*]/g, '').trim();
export const slugify = (s) => plain(s).toLowerCase().replace(/[^\p{L}\p{N}\s_-]/gu, '').replace(/\s/g, '-');

function anchors(file) {
  const seen = new Map();
  const out = new Set();
  let fence = false;
  for (const line of fs.readFileSync(file, 'utf8').split('\n')) {
    if (/^\s*```/.test(line)) fence = !fence;
    const m = !fence && /^#{1,6}\s+(.*?)\s*#*\s*$/.exec(line);
    if (!m) continue;
    const slug = slugify(m[1]);
    const n = seen.get(slug) ?? 0;
    seen.set(slug, n + 1);
    out.add(n ? `${slug}-${n}` : slug);
  }
  return out;
}

if (process.argv.includes('--self-test')) {
  const tmp = path.join(fs.mkdtempSync(path.join(process.env.TMPDIR ?? process.env.TEMP ?? '/tmp', 'skills-')), 'a.md');
  fs.writeFileSync(tmp, '# Synchronization — the v2 dispatcher rules\n## `Channel` for effects\n## Testing\n## Testing\n```\n# not a heading\n```\n');
  const got = [...anchors(tmp)];
  const want = ['synchronization--the-v2-dispatcher-rules', 'channel-for-effects', 'testing', 'testing-1'];
  if (JSON.stringify(got) !== JSON.stringify(want)) {
    console.error(`self-test failed:\n  got  ${got}\n  want ${want}`);
    process.exit(1);
  }
  console.log('self-test passed');
  process.exit(0);
}

// The project's identity: the root package from the version catalog, the class prefix from `<AppName>Application.kt`.
const catalog = fs.readFileSync(path.join(root, 'gradle', 'libs.versions.toml'), 'utf8');
const basePackage = /^project-namespace\s*=\s*"([^"]+)"/m.exec(catalog)?.[1] ?? fail('project-namespace not found in gradle/libs.versions.toml');
const applicationFile = walk(path.join(root, 'androidApp', 'src', 'main'), (n) => n.endsWith('Application.kt'))[0] ?? fail('no <AppName>Application.kt in androidApp');
const appName = path.basename(applicationFile).replace(/Application\.kt$/, '');
const banned = new RegExp([basePackage, basePackage.replaceAll('.', '/'), appName].map((s) => s.replace(/[.*+?^${}()|[\]\\/]/g, '\\$&')).join('|'), 'i');
// Only the template keeps its name out of the skills. A new app may be named after a word they use, like "Checkout".
const isTemplate = fs.existsSync(path.join(root, 'scripts', 'rename-template.sh'));
// Once a project deletes a reference feature, excerpts quoting it can't be verified any more and are skipped.
// Every sample of scripts/remove-samples.sh is listed; the scaffold check runs this script on an app without them.
const referenceFeatures = {
  articles: /article/i,
  backgroundtasks: /backgroundtasks|BackgroundTasks/,
  publishers: /publisher/i,
  registration: /registration|CreateProfile|ProfileRule/,
  privatenote: /[Pp]rivateNote|privatenote/,
  reminders: /[Rr]eminder/,
  reports: /feature\/reports|ReportDraft/,
  settings: /setting|ThemePreference/i,
  webpages: /webpages/i,
};
const goneReferences = Object.entries(referenceFeatures).filter(([name]) => !fs.existsSync(path.join(root, 'feature', name))).map(([, quotes]) => quotes);

function fail(message) {
  console.error(message);
  process.exit(1);
}

function walk(dir, keep) {
  return fs.readdirSync(dir, { withFileTypes: true }).flatMap((e) => {
    const p = path.join(dir, e.name);
    if (e.isDirectory()) return e.name === 'build' || e.name.startsWith('.') ? [] : walk(p, keep);
    return keep(e.name) ? [p] : [];
  });
}

const problems = [];
const report = (file, line, message) => problems.push(`${path.relative(root, file).replace(/\\/g, '/')}:${line}: ${message}`);

const mdFiles = walk(skillsDir, (n) => n.endsWith('.md'));

// 1. Frontmatter
for (const dir of fs.readdirSync(skillsDir, { withFileTypes: true }).filter((e) => e.isDirectory())) {
  const file = path.join(skillsDir, dir.name, 'SKILL.md');
  if (!fs.existsSync(file)) continue;
  const fm = /^---\n([\s\S]*?)\n---/.exec(fs.readFileSync(file, 'utf8').replace(/\r\n/g, '\n'))?.[1];
  if (!fm) { report(file, 1, 'no frontmatter'); continue; }
  const name = /^name:\s*(.+)$/m.exec(fm)?.[1].trim();
  if (name !== dir.name) report(file, 2, `frontmatter name "${name}" differs from the folder "${dir.name}"`);
  const desc = /^description:\s*([\s\S]*?)(?=^\S|$(?![\s\S]))/m.exec(fm)?.[1]
    .replace(/^[|>][-+]?\s*\n/, '').split('\n').map((l) => l.trim()).filter(Boolean).join(' ').replace(/^["']|["']$/g, '');
  if (!desc) report(file, 3, 'no description');
  else if (desc.length > MAX_DESCRIPTION) report(file, 3, `description is ${desc.length} characters (max ${MAX_DESCRIPTION})`);
}

// 2. Links and 4. banned text (prose only: code spans and fences are examples)
const anchorCache = new Map();
const anchorsOf = (f) => anchorCache.get(f) ?? anchorCache.set(f, anchors(f)).get(f);
for (const file of mdFiles) {
  const isSkillTemplate = path.basename(file) === '_TEMPLATE.md';
  let fence = false;
  fs.readFileSync(file, 'utf8').split('\n').forEach((line, i) => {
    if (isTemplate && banned.test(line)) report(file, i + 1, `project identity in a skill: write <base package> / <AppName> instead`);
    if (/^\s*```/.test(line)) { fence = !fence; return; }
    if (fence) return;
    const prose = line.replace(/`[^`]*`/g, '');
    if (prose.includes('§')) report(file, i + 1, 'use a Markdown link instead of §');
    if (isSkillTemplate) return;
    for (const m of prose.matchAll(/\]\(([^)\s]*?)(?:#([^)\s]+))?\)/g)) {
      const [, target, anchor] = m;
      if (/^[a-z]+:/i.test(target)) continue;
      const f = target ? path.resolve(path.dirname(file), target) : file;
      if (!fs.existsSync(f)) { report(file, i + 1, `broken link: ${target}`); continue; }
      if (anchor && f.endsWith('.md') && !anchorsOf(f).has(anchor)) report(file, i + 1, `broken anchor #${anchor} in ${target || 'this file'}`);
    }
  });
}

// 3. Live code: every line of a block labelled "live code" exists in the sources
const stripComments = (s) => s.replace(/\s+\/\/(?!\/).*$/, '').replace(/\s*\/\*[^*]*\*\/\s*/g, ' ');
const squash = (s) => s.replace(/\s+/g, ' ').trim();
const corpus = new Set();
for (const f of walk(root, (n) => SOURCE_FILES.test(n))) {
  for (const l of fs.readFileSync(f, 'utf8').split('\n')) {
    corpus.add(squash(l));
    corpus.add(squash(stripComments(l)));
  }
}
const placeholders = (s) => s.replaceAll('<base package>', basePackage).replaceAll('<AppName>', appName);
const isLabelOrElision = (l) => /^\s*(\/\/|#).*(live code|abridged|[Ii]llustrative)/.test(l) || /^\s*(\/\/|#) …/.test(l);
let skippedReferenceBlocks = 0;
for (const file of mdFiles.filter((f) => path.basename(f) !== '_TEMPLATE.md' && path.basename(f) !== 'README.md')) {
  const lines = fs.readFileSync(file, 'utf8').split('\n');
  let inBlock = false;
  let live = false;
  lines.forEach((l, i) => {
    if (/^\s*```/.test(l)) {
      inBlock = !inBlock;
      live = inBlock && /live code/.test(lines[i + 1] ?? '');
      if (live && goneReferences.length) {
        const end = lines.findIndex((x, j) => j > i && /^\s*```/.test(x));
        const block = lines.slice(i, end).join('\n');
        if (goneReferences.some((quotes) => quotes.test(block))) {
          live = false;
          skippedReferenceBlocks++;
        }
      }
      return;
    }
    if (!live || isLabelOrElision(l)) return;
    const n = squash(strict ? placeholders(l) : stripComments(placeholders(l)));
    if (n && !['}', ')', '{', ']'].includes(n) && !corpus.has(n)) report(file, i + 1, `live code not found in the sources: ${n.slice(0, 100)}`);
  });
}

if (problems.length) {
  console.error(`${problems.join('\n')}\n\n${problems.length} problem(s) in .claude/skills`);
  process.exit(1);
}
console.log(skippedReferenceBlocks ? `skills OK (${skippedReferenceBlocks} live blocks quoting a deleted reference feature were not checked)` : 'skills OK');
