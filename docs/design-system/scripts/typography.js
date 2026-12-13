/*
 * Typography: a type configuration (fonts, scale, weights, per-role overrides) -> the --md-font-* / --md-track-* variables
 * every component reads, so one change restyles the whole design system. Mirrors AppTypography in core:designsystem;
 * "Export to Kotlin" produces its Type.kt. The configuration's fields and ranges live in spec.js (typography).
 */
(function () {
  "use strict";

  /** Google Fonts axes per family; static families list their weights. */
  const FONT_AXES = {
    "Roboto Flex": "opsz,wght@8..144,100..900",
    "Inter": "wght@100..900",
    "Manrope": "wght@200..800",
    "DM Sans": "opsz,wght@9..40,100..1000",
    "Plus Jakarta Sans": "wght@200..800",
    "Space Grotesk": "wght@300..700",
    "IBM Plex Sans": "wght@100;200;300;400;500;600;700",
    "Nunito": "wght@200..1000",
    "Lora": "wght@400..700",
    "Noto Serif": "wght@100..900",
  };
  const SERIF = ["Lora", "Noto Serif"];
  const loaded = new Set(["Roboto Flex"]);

  function defaults(spec) {
    const config = { overrides: {} };
    for (const param of spec.typography.params) config[param.name] = param.default;
    return config;
  }

  const stack = (family) => '"' + family + '", ' + (SERIF.includes(family) ? 'Georgia, "Times New Roman", serif' : '"Segoe UI", system-ui, -apple-system, sans-serif');
  const round = (n, step) => Math.round(n / step) * step;
  const clampWeight = (w) => Math.max(100, Math.min(1000, w));

  /** Every role's final values: family, size, line height, weight, tracking, and the emphasized weight. */
  function resolve(spec, config) {
    const result = {};
    for (const [name, base] of Object.entries(spec.typography.roles)) {
      const o = config.overrides[name] || {};
      const brand = spec.typography.brandRoles.includes(name);
      const weight = o.weight ?? (base.weight === "medium" ? config.mediumWeight : config.regularWeight);
      result[name] = {
        family: brand ? config.brandFont : config.plainFont,
        brand,
        size: o.size ?? round(base.size * config.scale, 0.5),
        lineHeight: o.lineHeight ?? Math.round(base.lineHeight * config.scale * config.lineHeightScale),
        weight,
        emphasizedWeight: clampWeight(weight + config.emphasizedWeightOffset),
        tracking: o.tracking ?? Math.round((base.tracking + config.trackingOffset) * 100) / 100,
      };
    }
    return result;
  }

  /** CSS custom properties for [config]; pure, so the self-check can compare outputs. */
  function variables(spec, config) {
    const vars = { "--md-font-family": stack(config.plainFont) };
    for (const [name, r] of Object.entries(resolve(spec, config))) {
      vars["--md-font-" + name] = r.weight + " " + r.size + "px/" + r.lineHeight + "px " + stack(r.family);
      vars["--md-track-" + name] = r.tracking + "px";
      vars["--md-font-" + name + "Emphasized"] = r.emphasizedWeight + " " + r.size + "px/" + r.lineHeight + "px " + stack(r.family);
    }
    return vars;
  }

  function loadFont(family) {
    if (loaded.has(family) || typeof document === "undefined" || !FONT_AXES[family]) return;
    loaded.add(family);
    const link = document.createElement("link");
    link.rel = "stylesheet";
    link.href = "https://fonts.googleapis.com/css2?family=" + family.replace(/ /g, "+") + ":" + FONT_AXES[family] + "&display=swap";
    document.head.appendChild(link);
  }

  function apply(element, spec, config) {
    loadFont(config.brandFont);
    loadFont(config.plainFont);
    for (const [name, value] of Object.entries(variables(spec, config))) element.style.setProperty(name, value);
  }

  // ---------- Kotlin ----------
  const identifier = (family) => family.replace(/[^A-Za-z0-9]/g, "");
  const resourceName = (family, weight) => family.toLowerCase().replace(/[^a-z0-9]+/g, "_") + "_" + weight;
  const sp = (n) => (n < 0 ? "(" + n + ")" : String(n)) + ".sp";

  function fontFamilyKotlin(family, weights) {
    if (family === "Roboto Flex") return "/** " + family + ": the platform default (Roboto on Android); bundle Roboto Flex for the same look on iOS. */\npublic val " + identifier(family) + ": FontFamily = FontFamily.Default";
    const fonts = [...weights].sort((a, b) => a - b).map((w) => "    Font(Res.font." + resourceName(family, w) + ", FontWeight.W" + w + "),");
    return "/** " + family + ", bundled in composeResources/font. */\npublic val " + identifier(family) + ": FontFamily = FontFamily(\n" + fonts.join("\n") + "\n)";
  }

  /** core:designsystem's Type.kt for [config]: font families (bundled in composeResources/font) and AppTypography. */
  function kotlinExport(spec, config) {
    const resolved = resolve(spec, config);
    const weightsByFamily = {};
    for (const r of Object.values(resolved)) {
      (weightsByFamily[r.family] = weightsByFamily[r.family] || new Set()).add(r.weight);
      weightsByFamily[r.family].add(r.emphasizedWeight);
    }
    const style = (r, weight) => "TextStyle(fontFamily = " + identifier(r.family) + ", fontWeight = FontWeight.W" + weight + ", fontSize = " + sp(r.size) +
      ", lineHeight = " + sp(r.lineHeight) + ", letterSpacing = " + sp(r.tracking) + ")";
    const roles = Object.entries(resolved);
    // Bundled families need Font(Res.font.x); Roboto Flex maps to FontFamily.Default and needs no file.
    const resourcePackage = "com.yandey.kmplate.core.designsystem.generated.resources";
    const bundled = Object.entries(weightsByFamily).filter(([family]) => family !== "Roboto Flex");
    const fontImports = bundled.length
      ? ["import " + resourcePackage + ".Res"]
        .concat(bundled.flatMap(([family, weights]) => [...weights].sort((a, b) => a - b).map((w) => "import " + resourcePackage + "." + resourceName(family, w))))
        .concat(["import org.jetbrains.compose.resources.Font"])
      : [];
    return [
      "// Generated by docs/design-system (Typography). Font files go in core:designsystem/src/commonMain/composeResources/font.",
      "import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
      "import androidx.compose.material3.Typography",
      "import androidx.compose.ui.text.TextStyle",
      "import androidx.compose.ui.text.font.FontFamily",
      "import androidx.compose.ui.text.font.FontWeight",
      "import androidx.compose.ui.unit.sp",
      ...fontImports,
      "",
      ...Object.entries(weightsByFamily).map(([family, weights]) => fontFamilyKotlin(family, weights) + "\n"),
      "// Brand font: " + config.brandFont + " (display, headline, title). Plain font: " + config.plainFont + " (body, label).",
      "// Scale " + config.scale + ", line height ×" + config.lineHeightScale + ", tracking " + (config.trackingOffset >= 0 ? "+" : "") + config.trackingOffset + " sp.",
      "/** The app's type scale, with the Expressive emphasized variants. */",
      "@OptIn(ExperimentalMaterial3ExpressiveApi::class)",
      "public val AppTypography: Typography = Typography(",
      roles.map(([name, r]) => "    " + name + " = " + style(r, r.weight) + ",").join("\n"),
      roles.map(([name, r]) => "    " + name + "Emphasized = " + style(r, r.emphasizedWeight) + ",").join("\n"),
      ")",
    ].join("\n");
  }

  const api = { defaults, resolve, variables, apply, kotlinExport, FONT_AXES };
  if (typeof window !== "undefined") window.DS_TYPOGRAPHY = api;
  if (typeof module !== "undefined") module.exports = api;
})();