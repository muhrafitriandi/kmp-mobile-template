/*
 * The playground engine. Everything here is generated from spec.js: navigation, one control per parameter,
 * the live preview, the Kotlin call (only what differs from the defaults), the states strip and the API table.
 * Adding a parameter to the spec adds its control, its snippet argument and its API row with no change here.
 */
(function () {
  "use strict";

  const SPEC = window.DS_SPEC;
  const THEME = window.DS_THEME;
  const TYPE = window.DS_TYPOGRAPHY;
  const DS = window.DS_COMPONENTS;
  DS.init(SPEC);

  const byId = Object.fromEntries(SPEC.components.map((c) => [c.id, c]));
  const GROUP_ORDER = ["Buttons", "Text inputs", "Selection", "Containment", "Navigation", "Communication", "Identity", "Loading"];
  const FOUNDATIONS = [
    { id: "color", name: "Color" },
    { id: "typography", name: "Typography" },
    { id: "shape", name: "Shape" },
    { id: "elevation", name: "Elevation" },
    { id: "spacing", name: "Spacing & states" },
    { id: "motion", name: "Motion" },
  ];
  const STORAGE_KEY = "ds-playground";

  const $ = (selector, root = document) => root.querySelector(selector);
  const esc = (value) => String(value ?? "").replace(/[&<>"']/g, (ch) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[ch]);
  const pascal = (snake) => snake.split("_").map((part) => part.charAt(0).toUpperCase() + part.slice(1)).join("");
  const labelOf = (name) => name.replace(/([A-Z])/g, " $1").replace(/^./, (c) => c.toUpperCase());

  // ---------- state ----------
  const themeDefaults = () => Object.fromEntries(SPEC.theme.params.map((p) => [p.name, p.default]));
  const state = { themeMode: "System", theme: themeDefaults(), typography: TYPE.defaults(SPEC), values: {} };

  /** Keeps saved theme settings that are still valid; a seed saved by an older version becomes seedColor. */
  function restoreTheme(saved) {
    if (THEME.isHexColor(saved.seed)) state.theme.seedColor = saved.seed;
    if (!saved.theme || typeof saved.theme !== "object") return;
    for (const param of SPEC.theme.params) {
      const value = saved.theme[param.name];
      if (param.kind === "enum" && param.options.includes(value)) state.theme[param.name] = value;
      if (param.kind === "hex" && (THEME.isHexColor(value) || (param.nullable && value === null))) state.theme[param.name] = value;
    }
  }

  /** The color the toolbar edits: the seed in Seed mode, the brand primary in Brand mode. */
  const sourceParam = () => (state.theme.colorSource === "Brand" ? "brandPrimary" : "seedColor");

  /** Keeps only saved type settings that are still valid for the current spec. */
  function restoreTypography(saved) {
    if (!saved || typeof saved !== "object") return;
    for (const param of SPEC.typography.params) {
      const value = saved[param.name];
      if (param.kind === "font" && SPEC.typography.fonts.includes(value)) state.typography[param.name] = value;
      if (param.kind !== "font" && typeof value === "number" && value >= param.min && value <= param.max) state.typography[param.name] = value;
    }
    if (saved.overrides && typeof saved.overrides === "object") {
      for (const [roleName, fields] of Object.entries(saved.overrides)) {
        if (SPEC.typography.roles[roleName] && fields && typeof fields === "object") state.typography.overrides[roleName] = { ...fields };
      }
    }
  }

  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) || "{}");
    if (["System", "Light", "Dark"].includes(saved.themeMode)) state.themeMode = saved.themeMode;
    restoreTheme(saved);
    restoreTypography(saved.typography);
  } catch (_) { /* storage unavailable: defaults */ }

  function save() {
    try { localStorage.setItem(STORAGE_KEY, JSON.stringify({ themeMode: state.themeMode, theme: state.theme, typography: state.typography })); } catch (_) { /* ignore */ }
  }

  function valuesOf(component) {
    if (!state.values[component.id]) state.values[component.id] = DS.valuesFor(component, {});
    return state.values[component.id];
  }

  // ---------- theme ----------
  const darkQuery = window.matchMedia("(prefers-color-scheme: dark)");
  const isDark = () => state.themeMode === "Dark" || (state.themeMode === "System" && darkQuery.matches);

  function applyTheme() {
    const root = document.documentElement;
    if (state.themeMode === "System") root.removeAttribute("data-theme");
    else root.setAttribute("data-theme", state.themeMode.toLowerCase());
    THEME.apply(root, THEME.scheme(state.theme, isDark()));
    TYPE.apply(root, SPEC, state.typography);
    document.querySelectorAll("[data-scheme]").forEach((el) => THEME.apply(el, THEME.scheme(state.theme, el.dataset.scheme === "dark")));
    document.querySelectorAll("[data-theme-mode]").forEach((button) => button.setAttribute("aria-pressed", String(button.dataset.themeMode === state.themeMode)));
    const sourceColor = state.theme[sourceParam()];
    const seedInput = $("#seed-color");
    const seedText = $("#seed-hex");
    if (seedInput) seedInput.value = sourceColor.toLowerCase();
    if (seedText && document.activeElement !== seedText) seedText.value = sourceColor.toUpperCase();
    document.querySelectorAll("[data-color-source]").forEach((b) => b.setAttribute("aria-pressed", String(b.dataset.colorSource === state.theme.colorSource)));
    const reset = $("#seed-reset");
    if (reset) reset.textContent = state.theme.colorSource === "Brand" ? "Reset brand" : "Baseline";
  }

  // ---------- Kotlin snippet ----------
  function conditionHolds(condition, values) {
    if (!condition) return true;
    if (condition.notNull) return values[condition.notNull] !== null && values[condition.notNull] !== undefined && values[condition.notNull] !== "";
    if (condition.in) return Object.entries(condition.in).every(([key, list]) => list.includes(values[key]));
    if (condition.equals) return Object.entries(condition.equals).every(([key, value]) => values[key] === value);
    return true;
  }

  const kotlinString = (value) => '"' + String(value).replace(/\\/g, "\\\\").replace(/"/g, '\\"').replace(/\$/g, "\\$") + '"';
  const trimFloat = (n) => String(Math.round(n * 1000) / 1000);

  function placeholders(component, values) {
    const t = component.tokens || {};
    const count = values.optionCount ?? values.itemCount ?? values.tabCount ?? 0;
    return {
      labels: () => (t.labels || []).slice(0, count).map(kotlinString).join(", "),
      selected: () => {
        const index = Math.min(values.selectedIndex, count - 1);
        return values.selection === "Multi" ? [...new Set([0, index])].join(", ") : String(index);
      },
      items: () => {
        if (component.id === "popup-menu") return t.items.slice(0, count).map(([label, icon]) => "MenuItem(" + kotlinString(label) + ", AppIcons." + pascal(icon) + ")").join(", ");
        return t.items.slice(0, count).map(([label, icon], i) => "NavItem(" + kotlinString(label) + ", AppIcons." + pascal(icon) +
          (i === count - 1 && values.badgeCount >= 0 ? ", badgeCount = " + values.badgeCount : "") + ")").join(", ");
      },
      tabs: () => t.tabs.slice(0, count).map(([label, icon]) => "TabItem(" + kotlinString(label) + ", AppIcons." + pascal(icon) + ")").join(", "),
      avatars: () => t.initials.slice(0, values.count).map((initials) => "AvatarData(initials = " + kotlinString(initials) + ")").join(", "),
      steps: () => t.labels.slice(0, values.stepCount).map((label, i) => "StepItem(" + kotlinString(label) + ", AppIcons." + pascal(t.icons[i]) + ")").join(", "),
      date: (value) => String((values.firstDayOfWeek === "Sunday" ? t.mondayStart - 1 : t.mondayStart) + Number(value)),
      swatches: () => t.roles.slice(0, values.swatchCount).map(colorExpression).join(", "),
      actions: () => t.actions.slice(0, values.actionCount).map(([label, icon, roleName]) => "SwipeAction(" + kotlinString(label) + ", AppIcons." + pascal(icon) + ", " + colorExpression(roleName) + ")").join(", "),
      events: () => t.events.slice(0, values.eventCount).map(([title, time, description]) => "TimelineEvent(" + kotlinString(title) + ", time = " + kotlinString(time) + (description ? ", description = " + kotlinString(description) : "") + ")").join(", "),
      segments: () => t.segments.slice(0, values.segmentCount).map(([label, percent, roleName]) => "UsageSegment(" + kotlinString(label) + ", " + trimFloat(percent / 100) + "f, " + colorExpression(roleName) + ")").join(", "),
      lines: () => {
        const preset = SPEC.currencies[values.currency];
        return t.items.slice(0, values.itemCount).map(([label, usd]) => "ReceiptLine(" + kotlinString(label) + ", " + Math.round(usd * preset.sampleRate * 10 ** preset.fractionDigits) + "L)").join(", ");
      },
    };
  }

  function fillTemplate(template, value, component, values) {
    const resolvers = placeholders(component, values);
    return template
      .replace(/\{v\}/g, String(value))
      .replace(/\{f\}/g, trimFloat(Number(value) / 100))
      .replace(/\{t\}/g, trimFloat(Number(value) / 10))
      .replace(/\{(labels|selected|items|tabs|avatars|steps|date|swatches|actions|events|segments|lines)\}/g, (_, key) => resolvers[key](value));
  }

  /** Theme roles live in MaterialTheme.colorScheme; semantic roles (success, warning, info) in AppTheme.extendedColors. */
  const colorExpression = (roleName) => (THEME.isExtended(roleName) ? "AppTheme.extendedColors." : "MaterialTheme.colorScheme.") + roleName;

  /** The Kotlin expression for one parameter value. */
  function kotlinValue(param, value, component, values) {
    switch (param.kind) {
      case "text": return value === null || (value === "" && param.nullable) ? "null" : kotlinString(value);
      case "boolean":
        if (param.kotlinTrue !== undefined) return value ? param.kotlinTrue : param.kotlinFalse;
        return String(value);
      case "enum": return param.enum + "." + value;
      case "icon": return value ? "AppIcons." + pascal(value) : "null";
      case "color": return colorExpression(value);
      case "textStyle": return "MaterialTheme.typography." + value;
      case "dp": return fillTemplate(param.kotlin || "{v}.dp", value, component, values);
      case "int":
        if (param.zeroIsNull && value === 0) return "null";
        return param.kotlin ? fillTemplate(param.kotlin, value, component, values) : String(value);
      case "optionalBoolean": return String(value);
      case "optionalInt": return value === null ? "null" : String(value);
      case "slot": return (param.options.find((o) => o.id === value) || param.options[0]).kotlin;
      default: return String(value);
    }
  }

  function isDefault(param, value) {
    if (param.default === undefined) return false;
    if (param.kind === "text" && param.nullable && (value === "" || value === null)) return param.default === null || param.default === "";
    if (param.kind === "int" && param.zeroIsNull) return value === 0 && (param.default === 0 || param.default === null);
    return value === param.default;
  }

  /** The call a developer writes to get exactly what the preview shows. */
  function kotlinCall(component, values) {
    const required = [];
    const callbacks = component.callbacks.map((name) => name + " = {}");
    const modifier = [];
    const optional = [];
    const grouped = {};

    for (const param of component.params) {
      if (param.rangePart || param.inItems || param.previewOnly) continue;
      if (!conditionHolds(param.appliesWhen, values)) continue;
      const value = values[param.name];
      if (param.group) {
        // A grouped value at its default adds nothing (ShimmerEffect.Sweep() with every default is the plain call).
        if (value === null || value === undefined || isDefault(param, value)) continue;
        (grouped[param.group] = grouped[param.group] || []).push(param);
        continue;
      }
      const isRequired = param.required || param.default === undefined;
      if (!isRequired && isDefault(param, value)) continue;
      const name = param.kotlinName || param.name;
      let expression = kotlinValue(param, value, component, values);
      if (param.rangeEnd) expression = expression + ".." + kotlinValue(param, values[param.rangeEnd], component, values);
      const argument = param.kotlin && /^\w+ = /.test(param.kotlin) ? expression : name + " = " + expression;
      if (isRequired) required.push(argument);
      else if (name === "modifier") modifier.push(argument);
      else optional.push(argument);
    }

    for (const [groupName, params] of Object.entries(grouped)) {
      const group = component.groups[groupName];
      const members = component.params.filter((p) => p.group === groupName);
      const args = (group.complete ? members : params).map((param) => {
        const value = values[param.name];
        let expression;
        if (value !== null && value !== undefined) expression = kotlinValue(param, value, component, values);
        else if (param.kind === "color") expression = colorExpression(param.groupDefault || "outline");
        else expression = group.complete[param.arg];
        return (param.arg || param.name) + " = " + expression;
      });
      const argument = group.kotlinName + " = " + group.call + "(" + args.join(", ") + ")";
      if (group.kotlinName === "modifier") modifier.push(argument);
      else optional.push(argument);
    }

    const args = [...required, ...callbacks, ...modifier, ...optional];
    const oneLine = component.name + "(" + args.join(", ") + ")";
    if (oneLine.length <= 90) return oneLine;
    return component.name + "(\n" + args.map((a) => "    " + a + ",").join("\n") + "\n)";
  }

  function highlightKotlin(code) {
    return esc(code)
      .replace(/(&quot;(?:[^&]|&(?!quot;))*?&quot;)/g, '<span class="k-str">$1</span>')
      .replace(/\b(true|false|null)\b/g, '<span class="k-lit">$1</span>')
      .replace(/\b(\d+(?:\.\d+)?)(f|\.dp)?\b/g, '<span class="k-num">$1$2</span>')
      .replace(/^(\w+)\(/, '<span class="k-fn">$1</span>(');
  }

  // ---------- controls ----------
  function controlId(component, param) {
    return "ctl-" + component.id + "-" + param.name;
  }

  function effectHint(param) {
    if (!param.effectWhen) return "";
    const parts = Object.entries(param.effectWhen).map(([key, value]) => (key === "interaction" ? "when " + value : key + " = " + value));
    return '<span class="pg-hint">Visible ' + esc(parts.join(", ")) + "</span>";
  }

  function choiceGroup(id, options, current, name) {
    return '<div class="pg-choice" role="radiogroup" aria-labelledby="' + id + '-label">' + options.map((option) =>
      '<button type="button" role="radio" class="pg-choice-option" data-param="' + esc(name) + '" data-value="' + esc(JSON.stringify(option.value)) + '" aria-checked="' + (option.value === current) + '">' +
      esc(option.label) + "</button>").join("") + "</div>";
  }

  function selectControl(id, options, current, name) {
    return '<select id="' + id + '" class="pg-select" data-param="' + esc(name) + '">' + options.map((option) =>
      '<option value="' + esc(JSON.stringify(option.value)) + '"' + (option.value === current ? " selected" : "") + ">" + esc(option.label) + "</option>").join("") + "</select>";
  }

  function controlHtml(component, param, values) {
    const id = controlId(component, param);
    const value = values[param.name];
    const name = param.name;
    let field;
    switch (param.kind) {
      case "text":
        field = '<input id="' + id + '" class="pg-text" type="text" data-param="' + name + '" value="' + esc(value ?? "") + '"' + (param.nullable && !param.required ? ' placeholder="null"' : "") + ">";
        break;
      case "boolean":
        field = '<label class="pg-toggle"><input id="' + id + '" type="checkbox" data-param="' + name + '"' + (value ? " checked" : "") + '><span aria-hidden="true"></span><code>' + value + "</code></label>";
        break;
      case "enum": {
        const options = SPEC.enums[param.enum].map((entry) => ({ value: entry, label: entry }));
        field = options.length <= 5 ? choiceGroup(id, options, value, name) : selectControl(id, options, value, name);
        break;
      }
      case "optionalBoolean":
        field = choiceGroup(id, [null, false, true].map((v) => ({ value: v, label: String(v) })), value, name);
        break;
      case "slot":
        field = param.options.length <= 4
          ? choiceGroup(id, param.options.map((o) => ({ value: o.id, label: o.label })), value, name)
          : selectControl(id, param.options.map((o) => ({ value: o.id, label: o.label })), value, name);
        break;
      case "icon": {
        const options = (param.required ? [] : [{ value: null, label: "null" }]).concat(SPEC.icons.map((icon) => ({ value: icon, label: "AppIcons." + pascal(icon) })));
        field = '<div class="pg-with-swatch"><span class="ds-icon pg-icon-preview" aria-hidden="true">' + esc(value || "block") + "</span>" + selectControl(id, options, value, name) + "</div>";
        break;
      }
      case "color": {
        const options = [{ value: null, label: "Default" }].concat(THEME.ALL_ROLES.map((role) => ({ value: role, label: role + (THEME.isExtended(role) ? " (extended)" : "") })));
        field = '<div class="pg-with-swatch"><span class="pg-swatch" style="background:' + (value ? "var(--md-" + value + ")" : "transparent") + '"></span>' + selectControl(id, options, value, name) + "</div>";
        break;
      }
      case "textStyle": {
        const options = [{ value: null, label: "Default" }].concat(SPEC.textStyles.map((style) => ({ value: style, label: style })));
        field = selectControl(id, options, value, name);
        break;
      }
      case "dp": {
        const overridden = value !== null && value !== undefined;
        const shown = overridden ? value : param.initial;
        field = '<div class="pg-range"><label class="pg-override"><input type="checkbox" data-override="' + name + '"' + (overridden ? " checked" : "") + ">Override</label>" +
          '<input id="' + id + '" type="range" data-param="' + name + '" min="' + param.min + '" max="' + param.max + '" step="' + param.step + '" value="' + shown + '"' + (overridden ? "" : " disabled") + ">" +
          '<output for="' + id + '">' + (overridden ? shown + " dp" : "default") + "</output></div>";
        break;
      }
      case "int":
        field = '<div class="pg-range"><input id="' + id + '" type="range" data-param="' + name + '" min="' + param.min + '" max="' + param.max + '" step="' + (param.step || 1) + '" value="' + value + '">' +
          '<output for="' + id + '">' + value + "</output></div>";
        break;
      case "optionalInt": {
        const isNull = value === null;
        field = '<div class="pg-range"><label class="pg-override"><input type="checkbox" data-null="' + name + '"' + (isNull ? " checked" : "") + ">null</label>" +
          '<input id="' + id + '" type="range" data-param="' + name + '" min="' + param.min + '" max="' + param.max + '" value="' + (isNull ? param.sample ?? param.min : value) + '"' + (isNull ? " disabled" : "") + ">" +
          '<output for="' + id + '">' + (isNull ? "null" : value) + "</output></div>";
        break;
      }
      default:
        field = "";
    }
    const hidden = conditionHolds(param.appliesWhen, values) ? "" : " hidden";
    return '<div class="pg-control" data-control="' + name + '"' + hidden + '><div class="pg-control-head"><span class="pg-control-name" id="' + id + '-label">' +
      '<label for="' + id + '">' + esc(param.kotlinName && param.kotlinName !== "modifier" ? param.kotlinName : name) + "</label></span>" +
      '<span class="pg-control-type">' + esc(param.kotlinType) + "</span></div>" + field +
      (param.help ? '<span class="pg-hint">' + esc(param.help) + "</span>" : "") + effectHint(param) + "</div>";
  }

  function controlsHtml(component, values) {
    const sections = {};
    for (const param of component.params) (sections[param.section] = sections[param.section] || []).push(param);
    return Object.entries(sections).map(([section, params]) =>
      '<fieldset class="pg-section"><legend>' + esc(section) + "</legend>" + params.map((p) => controlHtml(component, p, values)).join("") + "</fieldset>").join("");
  }

  // ---------- component view ----------
  function apiTable(component) {
    const rows = component.params.filter((p) => !p.rangePart && !p.previewOnly).map((param) => {
      let options = "";
      if (param.kind === "enum") options = SPEC.enums[param.enum].join(" · ");
      else if (param.kind === "slot") options = param.options.map((o) => o.label).join(" · ");
      else if (param.kind === "dp" || param.kind === "int" || param.kind === "optionalInt") options = param.min + "…" + param.max + (param.kind === "dp" ? " dp" : "");
      else if (param.kind === "color") options = "any color role";
      else if (param.kind === "textStyle") options = "any type-scale role";
      else if (param.kind === "icon") options = "AppIcons";
      const fallback = param.default === undefined ? "required" : param.default === null ? (param.kind === "dp" || param.kind === "color" || param.kind === "textStyle" ? "token default" : "null") : JSON.stringify(param.default);
      const name = param.group ? component.groups[param.group].call + "(" + (param.arg || param.name) + ")" : param.kotlinName || param.name;
      return "<tr><td><code>" + esc(name) + "</code></td><td><code>" + esc(param.kotlinType) + "</code></td><td>" + esc(fallback) + "</td><td>" + esc(options) + "</td></tr>";
    }).join("") +
      // Kotlin-only parameters have no playground control (a range, a set of dates, a callback) but are part of the API.
      (component.kotlinOnly || []).map((param) => "<tr><td><code>" + esc(param.name) + "</code></td><td><code>" + esc(param.kotlinType) + "</code></td><td>" +
        esc(param.default) + "</td><td>" + esc(param.help) + "</td></tr>").join("");
    return '<div class="pg-table-wrap"><table class="pg-table"><thead><tr><th>Parameter</th><th>Kotlin type</th><th>Default</th><th>Options</th></tr></thead><tbody>' + rows + "</tbody></table></div>";
  }

  function componentView(component) {
    const values = valuesOf(component);
    return '<article class="pg-component">' +
      '<header class="pg-head"><p class="pg-kicker">' + esc(component.group) + (component.custom ? ' <span class="pg-custom-tag" title="Not in the Material 3 catalog">Custom</span>' : "") + "</p><h1>" + esc(component.name) + "</h1>" +
      '<p class="pg-lede">' + esc(component.description) + "</p>" +
      '<p class="pg-base"><span>Material 3 base</span><code>' + esc(component.m3) + "</code></p></header>" +
      '<div class="pg-workbench">' +
      '<section class="pg-stage-wrap" aria-label="Live preview"><div class="pg-stage-bar"><span>Preview</span><span id="preview-mode"></span></div>' +
      '<div class="pg-stage ds-scope" id="preview"></div>' +
      '<div class="pg-code"><div class="pg-code-bar"><span>Kotlin</span><button type="button" class="pg-copy" data-copy="snippet">Copy</button></div><pre id="snippet"></pre></div></section>' +
      '<form class="pg-controls" id="controls" aria-label="Parameters" autocomplete="off">' +
      '<div class="pg-controls-bar"><span>Parameters</span><button type="button" class="pg-reset" id="reset">Reset</button></div>' + controlsHtml(component, values) + "</form>" +
      "</div>" +
      '<section class="pg-block"><h2>States</h2><p class="pg-note">The current configuration in every interaction state, with M3 state-layer opacities (hover 8%, focus 10%, pressed 10%, disabled 12% / 38%).</p><div class="pg-states ds-scope" id="states"></div></section>' +
      '<section class="pg-block"><h2>API</h2><p class="pg-note">Every parameter of <code>' + esc(component.name) + "</code> in <code>core:designsystem</code>. Nothing outside this table exists in the Kotlin API, and nothing in it is missing there.</p>" + apiTable(component) + "</section>" +
      "</article>";
  }

  /** A live behaviour in the preview changed values (e.g. typing an amount): sync controls, snippet and states, keep the preview. */
  function applyBehaviorChanges(component, changes) {
    const values = valuesOf(component);
    Object.assign(values, changes);
    for (const [name, value] of Object.entries(changes)) {
      const param = component.params.find((p) => p.name === name);
      const control = param && document.getElementById(controlId(component, param));
      if (!control) continue;
      control.value = value;
      if (control.type === "range" && control.nextElementSibling) control.nextElementSibling.textContent = value;
    }
    refreshComponent(component, { keepPreview: true });
  }

  function refreshComponent(component, { keepPreview = false } = {}) {
    const values = valuesOf(component);
    if (!keepPreview) {
      $("#preview").innerHTML = DS.render(component.id, values);
      DS.bind(component.id, $("#preview"), values, (changes) => applyBehaviorChanges(component, changes));
    }
    $("#snippet").innerHTML = highlightKotlin(kotlinCall(component, values));
    $("#states").innerHTML = component.states.map((s) =>
      '<figure class="pg-state"><div class="pg-state-stage">' + DS.render(component.id, values, s === "Enabled" ? null : s) + "</div><figcaption>" + esc(s) + "</figcaption></figure>").join("");
    $("#preview-mode").textContent = (isDark() ? "Dark" : "Light") + " · " + THEME.describe(state.theme);
    // Inner previews are pictures of the component: keep them out of the tab order.
    document.querySelectorAll("#states button, #states input, #states textarea").forEach((el) => { el.tabIndex = -1; });
    for (const param of component.params) {
      const wrapper = document.querySelector('[data-control="' + param.name + '"]');
      if (wrapper) wrapper.hidden = !conditionHolds(param.appliesWhen, values);
    }
  }

  function bindControls(component) {
    const form = $("#controls");
    const values = valuesOf(component);
    const paramOf = (name) => component.params.find((p) => p.name === name);

    form.addEventListener("click", (event) => {
      const option = event.target.closest(".pg-choice-option");
      if (!option) return;
      values[option.dataset.param] = JSON.parse(option.dataset.value);
      option.parentElement.querySelectorAll(".pg-choice-option").forEach((b) => b.setAttribute("aria-checked", String(b === option)));
      refreshComponent(component);
    });

    form.addEventListener("input", (event) => {
      const target = event.target;
      if (target.dataset.override) {
        const name = target.dataset.override;
        const range = document.getElementById(controlId(component, paramOf(name)));
        range.disabled = !target.checked;
        values[name] = target.checked ? Number(range.value) : null;
        range.nextElementSibling.textContent = target.checked ? range.value + " dp" : "default";
      } else if (target.dataset.null) {
        const name = target.dataset.null;
        const range = document.getElementById(controlId(component, paramOf(name)));
        range.disabled = target.checked;
        values[name] = target.checked ? null : Number(range.value);
        range.nextElementSibling.textContent = target.checked ? "null" : range.value;
      } else if (target.dataset.param) {
        const param = paramOf(target.dataset.param);
        let value;
        if (target.type === "checkbox") {
          value = target.checked;
          target.nextElementSibling.nextElementSibling.textContent = String(value);
        } else if (target.type === "range") {
          value = Number(target.value);
          target.nextElementSibling.textContent = value + (param.kind === "dp" ? " dp" : "");
        } else if (target.tagName === "SELECT") {
          value = JSON.parse(target.value);
          const swatch = target.parentElement.querySelector(".pg-swatch");
          if (swatch) swatch.style.background = value ? "var(--md-" + value + ")" : "transparent";
          const glyph = target.parentElement.querySelector(".pg-icon-preview");
          if (glyph) glyph.textContent = value || "block";
        } else {
          value = target.value === "" && param.nullable && !param.required ? null : target.value;
        }
        values[param.name] = value;
      } else {
        return;
      }
      refreshComponent(component);
    });

    $("#reset").addEventListener("click", () => {
      state.values[component.id] = DS.valuesFor(component, {});
      route();
    });
  }

  // ---------- foundations ----------
  const COLOR_PAIRS = [
    ["primary", "onPrimary"], ["primaryContainer", "onPrimaryContainer"], ["secondary", "onSecondary"], ["secondaryContainer", "onSecondaryContainer"],
    ["tertiary", "onTertiary"], ["tertiaryContainer", "onTertiaryContainer"], ["error", "onError"], ["errorContainer", "onErrorContainer"],
    ["surfaceDim", "onSurface"], ["surface", "onSurface"], ["surfaceBright", "onSurface"], ["surfaceContainerLowest", "onSurface"],
    ["surfaceContainerLow", "onSurface"], ["surfaceContainer", "onSurface"], ["surfaceContainerHigh", "onSurface"], ["surfaceContainerHighest", "onSurface"],
    ["surfaceVariant", "onSurfaceVariant"], ["inverseSurface", "inverseOnSurface"], ["inversePrimary", "onPrimaryContainer"], ["outline", "surface"], ["outlineVariant", "onSurface"],
    ["success", "onSuccess"], ["successContainer", "onSuccessContainer"], ["warning", "onWarning"], ["warningContainer", "onWarningContainer"],
    ["info", "onInfo"], ["infoContainer", "onInfoContainer"],
  ];

  function colorView() {
    const swatches = (mode) => '<div class="pg-swatches ds-scope" data-scheme="' + mode + '"><h3>' + (mode === "dark" ? "Dark" : "Light") + "</h3><div class=\"pg-swatch-grid\">" +
      COLOR_PAIRS.map(([bg, fg]) => '<div class="pg-color" style="background:var(--md-' + bg + ");color:var(--md-" + fg + ')"><span>' + bg + (THEME.isExtended(bg) ? " · extended" : "") + '</span><code data-role="' + bg + '"></code></div>').join("") + "</div></div>";
    return '<article class="pg-component"><header class="pg-head"><p class="pg-kicker">Foundations</p><h1>Color</h1>' +
      '<p class="pg-lede">Every component color is one of these roles. They come from either a <strong>seed</strong> (M3 derives everything from one color) or your <strong>brand color</strong> (it becomes the primary, M3 builds the rest around it). ' +
      '<code>AppTheme</code> uses them when dynamic color is off or unavailable; on Android 12+ with <code>dynamicColor = true</code> the wallpaper picks the colors instead, which a browser can\'t show. ' +
      'The <em>extended</em> roles (success, warning, info) aren\'t in M3: each is a fixed hue harmonized toward your source color, read as <code>AppTheme.extendedColors</code>.</p></header>' +
      '<div class="pg-workbench">' +
      '<section class="pg-stage-wrap" aria-label="Theme result"><div class="pg-stage-bar"><span>Result</span><span id="theme-summary"></span></div>' +
      '<div class="pg-theme-result"><p class="pg-note" id="generator-status"></p><div id="brand-strip"></div><div id="theme-samples"></div><div id="contrast-report"></div></div></section>' +
      '<form class="pg-controls" id="theme-controls" aria-label="Theme parameters" autocomplete="off"><div class="pg-controls-bar"><span>Theme</span><button type="button" class="pg-reset" id="theme-reset">Reset</button></div>' +
      '<fieldset class="pg-section"><legend>Source</legend><div id="theme-fields"></div></fieldset></form>' +
      "</div>" +
      '<div class="pg-swatch-pair">' + swatches("light") + swatches("dark") + "</div>" +
      '<section class="pg-block"><h2>Export to Kotlin</h2><p class="pg-note">Paste into <code>core:designsystem</code> as <code>Color.kt</code>: the app then uses exactly these colors.</p>' +
      '<div class="pg-code"><div class="pg-code-bar"><span>Color.kt</span><button type="button" class="pg-copy" data-copy="kotlin-colors">Copy</button></div><pre id="kotlin-colors"></pre></div></section></article>';
  }

  /** One control per theme parameter in spec.js (theme.params); hidden when its appliesWhen doesn't hold. */
  function themeFieldsHtml() {
    return SPEC.theme.params.filter((param) => conditionHolds(param.appliesWhen, state.theme)).map((param) => {
      const id = "theme-" + param.name;
      const value = state.theme[param.name];
      const field = param.kind === "enum"
        ? '<div class="pg-choice" role="radiogroup">' + param.options.map((option) => '<button type="button" role="radio" class="pg-choice-option" data-theme-param="' + param.name + '" data-value="' + option + '" aria-checked="' + (option === value) + '">' + option + "</button>").join("") + "</div>"
        : '<div class="pg-hex-field"><input type="color" data-theme-color="' + param.name + '" value="' + (value || "#000000").toLowerCase() + '" aria-label="' + param.name + ' picker"' + (value ? "" : " disabled") + ">" +
          '<input id="' + id + '" class="pg-text" type="text" maxlength="7" spellcheck="false" data-theme-hex="' + param.name + '" value="' + (value || "") + '" placeholder="' + (param.nullable ? "derived" : "#RRGGBB") + '"></div>';
      return '<div class="pg-control"><div class="pg-control-head"><span class="pg-control-name"><label for="' + id + '">' + param.name + '</label></span><span class="pg-control-type">' + (param.kind === "hex" ? (param.nullable ? "Color?" : "Color") : "enum") + "</span></div>" +
        field + (param.help ? '<span class="pg-hint">' + esc(param.help) + "</span>" : "") + "</div>";
    }).join("");
  }

  /** [background, foreground]: surface / primary is the primary used as text and icons on the page (text buttons, links). */
  const CONTRAST_PAIRS = [["primary", "onPrimary"], ["surface", "primary"], ["primaryContainer", "onPrimaryContainer"], ["secondaryContainer", "onSecondaryContainer"], ["surface", "onSurface"], ["surface", "onSurfaceVariant"], ["error", "onError"]];

  /** WCAG ratio of each important pair, light and dark, marked against 4.5:1 (text) and 3:1 (large text / UI). */
  function contrastReportHtml() {
    const rows = CONTRAST_PAIRS.map(([bg, fg]) => {
      const cells = ["light", "dark"].map((mode) => {
        const scheme = THEME.scheme(state.theme, mode === "dark");
        const ratio = THEME.contrast(scheme[bg], scheme[fg]);
        const verdict = ratio >= 4.5 ? ["pass", "AA"] : ratio >= 3 ? ["warn", "Large only"] : ["fail", "Fails"];
        return '<td><span class="pg-contrast-sample" style="background:' + scheme[bg] + ";color:" + scheme[fg] + '">Aa</span> <span class="pg-mono">' + ratio.toFixed(2) + ':1</span> <span class="pg-badge is-' + verdict[0] + '">' + verdict[1] + "</span></td>";
      }).join("");
      return "<tr><td><code>" + bg + "</code> / <code>" + fg + "</code></td>" + cells + "</tr>";
    }).join("");
    return '<div class="pg-table-wrap"><table class="pg-table"><thead><tr><th>Pair</th><th>Light</th><th>Dark</th></tr></thead><tbody>' + rows + "</tbody></table></div>";
  }

  function brandStripHtml() {
    if (state.theme.colorSource !== "Brand") return "";
    const light = THEME.scheme(state.theme, false);
    const dark = THEME.scheme(state.theme, true);
    const chip = (label, background, text) => '<div class="pg-brand-chip" style="background:' + background + ";color:" + text + '"><span>' + label + '</span><code>' + background + "</code></div>";
    const fidelityNote = {
      Exact: "Exact: both schemes use your brand color itself as the primary.",
      Accessible: "Accessible: each scheme uses the tone of your brand closest to it that reads well as a fill with text and as text on that scheme's background, so light usually goes a little deeper and dark a little lighter.",
      Tonal: "Tonal: standard Material 3. Your brand drives the palette; light uses a deeper tone, dark a lighter one.",
    }[state.theme.brandFidelity];
    const short = (scheme, name) => {
      const issues = [];
      if (THEME.contrast(scheme.primary, scheme.onPrimary) < 4.5) issues.push("text on the primary");
      if (THEME.contrast(scheme.primary, scheme.surface) < 4.5) issues.push("the primary as text on the background");
      return issues.length ? name + ": " + issues.join(" and ") + " below 4.5:1" : null;
    };
    const warnings = [short(light, "Light"), short(dark, "Dark")].filter(Boolean);
    return '<div class="pg-brand-strip">' + chip("Your brand", state.theme.brandPrimary.toUpperCase(), THEME.contrast(state.theme.brandPrimary, "#FFFFFF") >= THEME.contrast(state.theme.brandPrimary, "#000000") ? "#FFFFFF" : "#000000") +
      chip("Light primary", light.primary, light.onPrimary) + chip("Dark primary", dark.primary, dark.onPrimary) + "</div>" +
      '<p class="pg-note">' + fidelityNote +
      (warnings.length ? " <strong>" + warnings.join(". ") + ".</strong> Use those spots for large text and icons only, pick another on-color, or switch to Accessible." : "") + "</p>";
  }

  /** The same components in light and dark, so the brand can be judged in both schemes at a glance. */
  function themeSamplesHtml() {
    const sample = () => '<div class="pg-sample-row">' +
      DS.render("pill-button", { text: "Book now", style: "Filled", size: "Small", leadingIcon: null }) +
      DS.render("pill-button", { text: "Save", style: "Tonal", size: "Small", leadingIcon: null }) +
      DS.render("pill-button", { text: "Share", style: "Outlined", size: "Small", leadingIcon: null }) +
      DS.render("pill-button", { text: "Details", style: "Text", size: "Small", leadingIcon: null }) + "</div>" +
      '<div class="pg-sample-row">' + DS.render("chip", { text: "Running", type: "Filter", selected: true }) +
      DS.render("status-tag", { text: "Booked", tone: "Brand", leading: "Dot" }) +
      DS.render("floating-button", { icon: "add", size: "Regular", color: "Primary", text: null }) + "</div>" +
      DS.render("labeled-switch", { label: "Trip reminders", checked: true }) +
      DS.render("progress-bar", { determinate: true, progress: 64 });
    return '<div class="pg-theme-samples">' + ["light", "dark"].map((mode) =>
      '<div class="pg-theme-sample ds-scope" data-scheme="' + mode + '"><span class="pg-theme-sample-label">' + (mode === "dark" ? "Dark" : "Light") + "</span>" + sample() + "</div>").join("") + "</div>";
  }

  function refreshColor() {
    document.querySelectorAll("[data-role]").forEach((code) => {
      const scheme = THEME.scheme(state.theme, code.closest("[data-scheme]").dataset.scheme === "dark");
      code.textContent = scheme[code.dataset.role];
    });
    $("#kotlin-colors").textContent = THEME.kotlinExport(state.theme);
    $("#theme-summary").textContent = THEME.describe(state.theme);
    $("#brand-strip").innerHTML = brandStripHtml();
    $("#theme-samples").innerHTML = themeSamplesHtml();
    $("#theme-samples").querySelectorAll("[data-scheme]").forEach((el) => THEME.apply(el, THEME.scheme(state.theme, el.dataset.scheme === "dark")));
    $("#theme-samples").querySelectorAll("button, input").forEach((el) => { el.tabIndex = -1; });
    $("#contrast-report").innerHTML = contrastReportHtml();
    const fields = $("#theme-fields");
    if (fields && !fields.contains(document.activeElement)) fields.innerHTML = themeFieldsHtml();
    const source = state.theme[sourceParam()].toUpperCase();
    $("#generator-status").textContent = THEME.isGeneratorLoaded() || (state.theme.colorSource === "Seed" && source === THEME.BASELINE_SEED)
      ? (state.theme.colorSource === "Brand" ? "Brand " : "Seed ") + source + ". Change it here or in the toolbar; every component follows."
      : "Offline: the color generator couldn't load, so the M3 baseline is shown. Connect to the internet for other seeds and brand mode.";
  }

  function themeChanged() {
    save();
    applyTheme();
    if (currentRefresh) currentRefresh();
  }

  function bindColor() {
    const form = $("#theme-controls");
    const redrawFields = () => { $("#theme-fields").innerHTML = themeFieldsHtml(); };
    form.addEventListener("click", (event) => {
      const option = event.target.closest("[data-theme-param]");
      if (!option) return;
      state.theme[option.dataset.themeParam] = option.dataset.value;
      themeChanged();
      redrawFields();
    });
    form.addEventListener("input", (event) => {
      const target = event.target;
      if (target.dataset.themeColor) {
        state.theme[target.dataset.themeColor] = target.value.toUpperCase();
        const text = form.querySelector('[data-theme-hex="' + target.dataset.themeColor + '"]');
        if (text) text.value = target.value.toUpperCase();
        themeChanged();
      }
    });
    form.addEventListener("change", (event) => {
      const target = event.target;
      if (!target.dataset.themeHex) return;
      const param = SPEC.theme.params.find((p) => p.name === target.dataset.themeHex);
      const raw = target.value.trim();
      const value = raw === "" ? null : raw.startsWith("#") ? raw.toUpperCase() : "#" + raw.toUpperCase();
      if (value === null && param.nullable) state.theme[param.name] = null;
      else if (THEME.isHexColor(value)) state.theme[param.name] = value;
      themeChanged();
      redrawFields();
    });
    $("#theme-reset").addEventListener("click", () => {
      state.theme = themeDefaults();
      themeChanged();
      redrawFields();
    });
  }

  // ---------- typography playground ----------
  const TYPE_SECTIONS = [
    ["Fonts", ["brandFont", "plainFont"]],
    ["Scale", ["scale", "lineHeightScale", "trackingOffset"]],
    ["Weights", ["regularWeight", "mediumWeight", "emphasizedWeightOffset"]],
  ];
  const OVERRIDE_FIELDS = [["size", "fontSize", "sp"], ["lineHeight", "lineHeight", "sp"], ["weight", "fontWeight", ""], ["tracking", "letterSpacing", "sp"]];
  let overrideRole = "titleLarge";

  const formatNumber = (value, step) => (step < 1 ? Number(value).toFixed(String(step).split(".")[1].length) : String(value));

  function typeControlHtml(param) {
    const id = "type-" + param.name;
    const value = state.typography[param.name];
    const field = param.kind === "font"
      ? '<select id="' + id + '" class="pg-select" data-type-param="' + param.name + '">' + SPEC.typography.fonts.map((f) => '<option' + (f === value ? " selected" : "") + ">" + esc(f) + "</option>").join("") + "</select>"
      : '<div class="pg-range"><input id="' + id + '" type="range" data-type-param="' + param.name + '" min="' + param.min + '" max="' + param.max + '" step="' + param.step + '" value="' + value + '"><output for="' + id + '">' + formatNumber(value, param.step) + "</output></div>";
    return '<div class="pg-control"><div class="pg-control-head"><span class="pg-control-name"><label for="' + id + '">' + param.name + '</label></span><span class="pg-control-type">' + param.kotlinType + "</span></div>" +
      field + (param.help ? '<span class="pg-hint">' + esc(param.help) + "</span>" : "") + "</div>";
  }

  function overrideEditorHtml() {
    const resolved = TYPE.resolve(SPEC, state.typography)[overrideRole];
    const overrides = state.typography.overrides[overrideRole] || {};
    const limits = SPEC.typography.override;
    const rows = OVERRIDE_FIELDS.map(([field, kotlinName, unit]) => {
      const overridden = overrides[field] !== undefined;
      const value = overridden ? overrides[field] : resolved[field];
      return '<div class="pg-control"><div class="pg-control-head"><span class="pg-control-name"><label for="type-o-' + field + '">' + kotlinName + "</label></span></div>" +
        '<div class="pg-range"><label class="pg-override"><input type="checkbox" data-type-override="' + field + '"' + (overridden ? " checked" : "") + ">Override</label>" +
        '<input id="type-o-' + field + '" type="range" data-type-field="' + field + '" min="' + limits[field].min + '" max="' + limits[field].max + '" step="' + limits[field].step + '" value="' + value + '"' + (overridden ? "" : " disabled") + ">" +
        "<output>" + formatNumber(value, limits[field].step) + (unit ? " " + unit : "") + "</output></div></div>";
    }).join("");
    return '<div class="pg-control"><div class="pg-control-head"><span class="pg-control-name"><label for="type-role">role</label></span><span class="pg-control-type">TextStyle</span></div>' +
      '<select id="type-role" class="pg-select">' + SPEC.textStyles.map((r) => "<option" + (r === overrideRole ? " selected" : "") + ">" + r + "</option>").join("") + "</select>" +
      '<span class="pg-hint">Overrides apply to this role only, on top of the scale and weights.</span></div>' + rows;
  }

  function typographyView() {
    const sections = TYPE_SECTIONS.map(([title, names]) => '<fieldset class="pg-section"><legend>' + title + "</legend>" +
      names.map((name) => typeControlHtml(SPEC.typography.params.find((p) => p.name === name))).join("") + "</fieldset>").join("");
    return '<article class="pg-component"><header class="pg-head"><p class="pg-kicker">Foundations</p><h1>Typography</h1>' +
      '<p class="pg-lede">The type scale behind every component: <code>MaterialTheme.typography.&lt;role&gt;</code>. Change the fonts, scale, weights or a single role, and every component on every page follows. The sample screen shows the result in context.</p></header>' +
      '<div class="pg-workbench">' +
      '<section class="pg-stage-wrap" aria-label="Sample screen"><div class="pg-stage-bar"><span>Sample screen</span><span id="type-summary"></span></div>' +
      '<div class="pg-stage ds-scope pg-type-stage"><div class="pg-sample-screen" id="type-sample"></div></div></section>' +
      '<form class="pg-controls" id="type-controls" aria-label="Type parameters" autocomplete="off"><div class="pg-controls-bar"><span>Parameters</span><button type="button" class="pg-reset" id="type-reset">Reset</button></div>' +
      sections + '<fieldset class="pg-section"><legend>Role override</legend><div id="type-override">' + overrideEditorHtml() + "</div></fieldset></form>" +
      "</div>" +
      '<section class="pg-block"><h2>Type scale</h2><p class="pg-note">Each role and its Expressive emphasized variant, with the values the Kotlin export uses.</p>' +
      '<div class="pg-table-wrap"><table class="pg-table"><thead><tr><th>Role</th><th>Regular</th><th>Emphasized</th><th>Size / line · weight · tracking</th></tr></thead><tbody id="type-specimen"></tbody></table></div></section>' +
      '<section class="pg-block"><h2>Export to Kotlin</h2><p class="pg-note">Paste into <code>core:designsystem</code> as <code>Type.kt</code> and pass <code>AppTypography</code> to <code>MaterialTheme</code> in <code>AppTheme</code>. Bundle the listed font files in <code>composeResources/font</code>.</p>' +
      '<div class="pg-code"><div class="pg-code-bar"><span>Type.kt</span><button type="button" class="pg-copy" data-copy="kotlin-type">Copy</button></div><pre id="kotlin-type"></pre></div></section></article>';
  }

  function sampleScreenHtml() {
    return DS.render("top-bar", { type: "Medium", title: "Trips", subtitle: "3 upcoming", navigationIcon: "menu", actions: "1" }) +
      DS.render("section-header", { title: "This weekend", overline: "Saturday 14 June", actionLabel: "See all" }) +
      DS.render("list-row", { headline: "Glacier hike", supportingText: "6.4 km loop · 3 h · moderate", leadingContent: "icon", trailingContent: "text" }) +
      DS.render("list-row", { headline: "Lake swim", supportingText: "1.2 km · water 17 °C", leadingContent: "icon", trailingContent: "text" }) +
      '<div class="pg-sample-pad">' + DS.render("content-card", { style: "Filled", media: "none", actions: "two" }) +
      '<div class="pg-sample-row">' + DS.render("status-tag", { text: "Booked", tone: "Success", leading: "Dot" }) + DS.render("chip", { text: "Running", type: "Filter", selected: true }) + "</div>" +
      DS.render("message-bar", { message: "Trip saved to your phone", actionLabel: "View" }) + "</div>";
  }

  function refreshTypography() {
    const resolved = TYPE.resolve(SPEC, state.typography);
    $("#type-sample").innerHTML = sampleScreenHtml();
    $("#type-sample").querySelectorAll("button, input").forEach((el) => { el.tabIndex = -1; });
    $("#type-specimen").innerHTML = SPEC.textStyles.map((name) => {
      const r = resolved[name];
      const sample = name.startsWith("display") ? "Glacier 4" : name.startsWith("headline") ? "Hike at dawn" : "Crampons from October, 6.4 km loop";
      const overridden = state.typography.overrides[name] && Object.keys(state.typography.overrides[name]).length ? ' <span class="pg-custom-tag">override</span>' : "";
      return "<tr><td><code>" + name + "</code>" + overridden + '</td><td class="pg-type-sample" style="font:var(--md-font-' + name + ");letter-spacing:var(--md-track-" + name + ')">' + sample +
        '</td><td class="pg-type-sample" style="font:var(--md-font-' + name + "Emphasized);letter-spacing:var(--md-track-" + name + ')">' + sample +
        '</td><td class="pg-mono">' + r.size + " / " + r.lineHeight + " · " + r.weight + " (" + r.emphasizedWeight + ") · " + r.tracking + "<br>" + esc(r.family) + "</td></tr>";
    }).join("");
    $("#kotlin-type").textContent = TYPE.kotlinExport(SPEC, state.typography);
    $("#type-summary").textContent = state.typography.brandFont + " / " + state.typography.plainFont + " · ×" + state.typography.scale;
  }

  function typographyChanged() {
    save();
    applyTheme();
    refreshTypography();
  }

  function bindTypography() {
    const form = $("#type-controls");
    form.addEventListener("input", (event) => {
      const target = event.target;
      if (target.dataset.typeParam) {
        const param = SPEC.typography.params.find((p) => p.name === target.dataset.typeParam);
        state.typography[param.name] = param.kind === "font" ? target.value : Number(target.value);
        if (target.type === "range") target.nextElementSibling.textContent = formatNumber(target.value, param.step);
      } else if (target.id === "type-role") {
        overrideRole = target.value;
      } else if (target.dataset.typeOverride || target.dataset.typeField) {
        const field = target.dataset.typeOverride || target.dataset.typeField;
        const range = document.getElementById("type-o-" + field);
        const checkbox = form.querySelector('[data-type-override="' + field + '"]');
        const overrides = (state.typography.overrides[overrideRole] = state.typography.overrides[overrideRole] || {});
        if (checkbox.checked) overrides[field] = Number(range.value); else delete overrides[field];
        if (!Object.keys(overrides).length) delete state.typography.overrides[overrideRole];
      } else {
        return;
      }
      typographyChanged();
      // Only the override editor shows derived values, so only it is redrawn (keeps focus in the other controls).
      if (!target.dataset.typeField) $("#type-override").innerHTML = overrideEditorHtml();
      else target.nextElementSibling.textContent = formatNumber(target.value, Number(target.step));
    });
    $("#type-reset").addEventListener("click", () => {
      state.typography = TYPE.defaults(SPEC);
      overrideRole = "titleLarge";
      save();
      route();
    });
  }

  const tokenList = (prefix, names) => names.map((name) => [name, getComputedStyle(document.documentElement).getPropertyValue("--md-" + prefix + "-" + name).trim()]);

  function shapeView() {
    const shapes = tokenList("shape", ["none", "extraSmall", "small", "medium", "large", "largeIncreased", "extraLarge", "extraLargeIncreased", "extraExtraLarge", "full"]);
    return '<article class="pg-component"><header class="pg-head"><p class="pg-kicker">Foundations</p><h1>Shape</h1>' +
      '<p class="pg-lede">Corner radii, smallest to fully round. Components take them from here; a <code>cornerRadius</code> override replaces the token for one instance.</p></header>' +
      '<div class="pg-tile-grid">' + shapes.map(([name, value]) => '<figure class="pg-tile"><div class="pg-shape ds-scope" style="border-radius:' + value + '"></div><figcaption><code>' + name + "</code><span>" + (name === "full" ? "50%" : value.replace("px", " dp")) + "</span></figcaption></figure>").join("") + "</div></article>";
  }

  function elevationView() {
    const levels = [[0, 0], [1, 1], [2, 3], [3, 6], [4, 8], [5, 12]];
    return '<article class="pg-component"><header class="pg-head"><p class="pg-kicker">Foundations</p><h1>Elevation</h1>' +
      '<p class="pg-lede">Six levels. An <code>elevation</code> parameter in dp snaps to the nearest level here.</p></header>' +
      '<div class="pg-tile-grid">' + levels.map(([level, dp]) => '<figure class="pg-tile"><div class="pg-shape ds-scope" style="background:var(--md-surfaceContainerLow);box-shadow:var(--md-elevation-' + level + ')"></div><figcaption><code>Level ' + level + "</code><span>" + dp + " dp</span></figcaption></figure>").join("") + "</div></article>";
  }

  function spacingView() {
    const spaces = tokenList("space", ["xxs", "xs", "s", "m", "l", "xl", "xxl", "xxxl"]);
    const states = [["Hover", "--md-state-hover"], ["Focus", "--md-state-focus"], ["Pressed", "--md-state-pressed"], ["Dragged", "--md-state-dragged"], ["Disabled container", "--md-disabled-container"], ["Disabled content", "--md-disabled-content"]];
    const root = getComputedStyle(document.documentElement);
    return '<article class="pg-component"><header class="pg-head"><p class="pg-kicker">Foundations</p><h1>Spacing &amp; states</h1>' +
      '<p class="pg-lede">The <code>Spacing</code> scale for padding and gaps between components, and the opacities every interactive component uses for its states.</p></header>' +
      '<section class="pg-block"><h2>Spacing</h2><div class="pg-spacing">' + spaces.map(([name, value]) => '<div class="pg-space-row"><code>Spacing.' + name + '</code><span class="pg-space-bar" style="width:' + value + '"></span><span class="pg-mono">' + value.replace("px", " dp") + "</span></div>").join("") + "</div></section>" +
      '<section class="pg-block"><h2>State layers</h2><div class="pg-tile-grid">' + states.map(([name, variable]) => '<figure class="pg-tile"><div class="pg-shape ds-scope" style="background:color-mix(in srgb, var(--md-primary) calc(' + root.getPropertyValue(variable).trim() + ' * 100%), var(--md-surface))"></div><figcaption><code>' + name + "</code><span>" + Math.round(parseFloat(root.getPropertyValue(variable)) * 100) + "%</span></figcaption></figure>").join("") + "</div></section></article>";
  }

  function motionView() {
    const items = [["fast", "Small components: switches, icon buttons, chips", "--md-motion-fast"], ["default", "Most components: buttons morphing shape, sheets", "--md-motion-default"], ["effects", "Color and opacity changes: state layers", "--md-motion-effects"]];
    return '<article class="pg-component"><header class="pg-head"><p class="pg-kicker">Foundations</p><h1>Motion</h1>' +
      '<p class="pg-lede">Expressive motion uses springs (<code>MotionScheme.expressive()</code>); the page shows CSS stand-ins. Hover or focus a track to play it. Reduced motion turns them off.</p></header>' +
      '<div class="pg-motion">' + items.map(([name, use, variable]) => '<div class="pg-motion-row" tabindex="0"><div><code>' + name + "</code><p class=\"pg-note\">" + use + '</p></div><div class="pg-motion-track ds-scope"><span style="transition:transform var(' + variable + ')"></span></div></div>').join("") + "</div></article>";
  }

  const FOUNDATION_VIEWS = {
    color: [colorView, refreshColor],
    typography: [typographyView, refreshTypography],
    shape: [shapeView],
    elevation: [elevationView],
    spacing: [spacingView],
    motion: [motionView],
  };

  // ---------- navigation and routing ----------
  function navHtml() {
    const groups = GROUP_ORDER.map((group) => [group, SPEC.components.filter((c) => c.group === group)]).filter(([, list]) => list.length);
    const link = (id, name, custom) => '<a href="#' + id + '" data-route="' + id + '">' + esc(name) + (custom ? '<span class="pg-nav-tag" title="Not in the Material 3 catalog">Custom</span>' : "") + "</a>";
    return '<p class="pg-nav-title">Foundations</p>' + FOUNDATIONS.map((f) => link(f.id, f.name)).join("") +
      groups.map(([group, list]) => '<p class="pg-nav-title">' + esc(group) + "</p>" + list.map((c) => link(c.id, c.name, c.custom)).join("")).join("");
  }

  function jumpHtml() {
    const options = FOUNDATIONS.map((f) => '<option value="' + f.id + '">' + esc(f.name) + "</option>").join("") +
      GROUP_ORDER.map((group) => '<optgroup label="' + esc(group) + '">' + SPEC.components.filter((c) => c.group === group).map((c) => '<option value="' + c.id + '">' + esc(c.name) + "</option>").join("") + "</optgroup>").join("");
    return options;
  }

  let currentRefresh = null;

  function route() {
    const id = (location.hash || "#pill-button").slice(1);
    const view = $("#view");
    const component = byId[id];
    const foundation = FOUNDATION_VIEWS[id];
    if (component) {
      view.innerHTML = componentView(component);
      bindControls(component);
      currentRefresh = () => refreshComponent(component);
    } else if (foundation) {
      view.innerHTML = foundation[0]();
      if (id === "typography") bindTypography();
      if (id === "color") bindColor();
      currentRefresh = foundation[1] || null;
    } else {
      location.hash = "#pill-button";
      return;
    }
    document.querySelectorAll("[data-route]").forEach((a) => a.setAttribute("aria-current", a.dataset.route === id ? "page" : "false"));
    $("#jump").value = id;
    const title = component ? component.name : FOUNDATIONS.find((f) => f.id === id).name;
    document.title = title + " · KMPlate Design System";
    applyTheme();
    if (currentRefresh) currentRefresh();
    view.scrollTop = 0;
  }

  function copyFrom(id, button) {
    const text = document.getElementById(id).textContent;
    const done = () => { button.textContent = "Copied"; setTimeout(() => { button.textContent = "Copy"; }, 1500); };
    const fallback = () => {
      const range = document.createRange();
      range.selectNodeContents(document.getElementById(id));
      const selection = window.getSelection();
      selection.removeAllRanges();
      selection.addRange(range);
      button.textContent = "Selected, press Ctrl+C";
    };
    try { navigator.clipboard.writeText(text).then(done, fallback); } catch (_) { fallback(); }
  }

  /** The toolbar color edits the active source: the seed, or the brand primary. */
  function setSourceColor(value) {
    if (!THEME.isHexColor(value)) return;
    state.theme[sourceParam()] = value.toUpperCase();
    themeChanged();
  }

  function start() {
    $("#nav").innerHTML = navHtml();
    $("#jump").innerHTML = jumpHtml();
    $("#jump").addEventListener("change", (event) => { location.hash = "#" + event.target.value; });

    document.querySelectorAll("[data-theme-mode]").forEach((button) => button.addEventListener("click", () => {
      state.themeMode = button.dataset.themeMode;
      save();
      applyTheme();
      if (currentRefresh) currentRefresh();
    }));
    darkQuery.addEventListener("change", () => { applyTheme(); if (currentRefresh) currentRefresh(); });

    document.querySelectorAll("[data-color-source]").forEach((button) => button.addEventListener("click", () => {
      state.theme.colorSource = button.dataset.colorSource;
      themeChanged();
    }));
    $("#seed-color").addEventListener("input", (event) => setSourceColor(event.target.value));
    $("#seed-hex").addEventListener("change", (event) => {
      const value = event.target.value.trim().startsWith("#") ? event.target.value.trim() : "#" + event.target.value.trim();
      if (THEME.isHexColor(value)) setSourceColor(value); else event.target.value = state.theme[sourceParam()].toUpperCase();
    });
    $("#seed-reset").addEventListener("click", () => setSourceColor(themeDefaults()[sourceParam()]));

    document.addEventListener("click", (event) => {
      const copy = event.target.closest("[data-copy]");
      if (copy) copyFrom(copy.dataset.copy, copy);
    });

    window.addEventListener("hashchange", route);
    route();
    THEME.load().then(() => { applyTheme(); if (currentRefresh) currentRefresh(); });
  }

  start();
})();