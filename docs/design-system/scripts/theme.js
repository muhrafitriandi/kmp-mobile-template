/*
 * Color: seed color + ThemeMode -> every Material 3 color role, as --md-<role> custom properties.
 * Mirrors AppTheme(themeMode, dynamicColor) in core:designsystem; "Export Kotlin" produces its LightColors / DarkColors.
 * The M3 baseline scheme is built in, so the page renders offline; any other seed needs material-color-utilities (jsDelivr).
 */
(function () {
  "use strict";

  /** Every role of Compose's ColorScheme, in its constructor order. */
  const ROLES = [
    "primary", "onPrimary", "primaryContainer", "onPrimaryContainer", "inversePrimary",
    "secondary", "onSecondary", "secondaryContainer", "onSecondaryContainer",
    "tertiary", "onTertiary", "tertiaryContainer", "onTertiaryContainer",
    "background", "onBackground", "surface", "onSurface", "surfaceVariant", "onSurfaceVariant",
    "surfaceTint", "inverseSurface", "inverseOnSurface",
    "error", "onError", "errorContainer", "onErrorContainer",
    "outline", "outlineVariant", "scrim",
    "surfaceBright", "surfaceContainer", "surfaceContainerHigh", "surfaceContainerHighest",
    "surfaceContainerLow", "surfaceContainerLowest", "surfaceDim",
  ];

  /**
   * Semantic roles M3 doesn't have (AppTheme.extendedColors): a fixed hue per role, harmonized toward the seed,
   * at the M3 custom-color tones (light 40/100/90/10, dark 80/20/30/90).
   */
  const EXTENDED_SOURCES = { success: "#2E7D32", warning: "#F59E0B", info: "#0B57D0" };
  const EXTENDED_ROLES = Object.keys(EXTENDED_SOURCES).flatMap((name) => {
    const cap = name.charAt(0).toUpperCase() + name.slice(1);
    return [name, "on" + cap, name + "Container", "on" + cap + "Container"];
  });
  const EXTENDED_TONES = { light: [40, 100, 90, 10], dark: [80, 20, 30, 90] };

  const BASELINE_SEED = "#6750A4";

  /** The published M3 baseline scheme (seed #6750A4). */
  const BASELINE = {
    light: {
      primary: "#6750A4", onPrimary: "#FFFFFF", primaryContainer: "#EADDFF", onPrimaryContainer: "#4F378B", inversePrimary: "#D0BCFF",
      secondary: "#625B71", onSecondary: "#FFFFFF", secondaryContainer: "#E8DEF8", onSecondaryContainer: "#4A4458",
      tertiary: "#7D5260", onTertiary: "#FFFFFF", tertiaryContainer: "#FFD8E4", onTertiaryContainer: "#633B48",
      background: "#FEF7FF", onBackground: "#1D1B20", surface: "#FEF7FF", onSurface: "#1D1B20",
      surfaceVariant: "#E7E0EC", onSurfaceVariant: "#49454F", surfaceTint: "#6750A4",
      inverseSurface: "#322F35", inverseOnSurface: "#F5EFF7",
      error: "#B3261E", onError: "#FFFFFF", errorContainer: "#F9DEDC", onErrorContainer: "#8C1D18",
      outline: "#79747E", outlineVariant: "#CAC4D0", scrim: "#000000",
      surfaceBright: "#FEF7FF", surfaceContainer: "#F3EDF7", surfaceContainerHigh: "#ECE6F0", surfaceContainerHighest: "#E6E0E9",
      surfaceContainerLow: "#F7F2FA", surfaceContainerLowest: "#FFFFFF", surfaceDim: "#DED8E1",
      success: "#006D43", onSuccess: "#FFFFFF", successContainer: "#92F7BC", onSuccessContainer: "#002111",
      warning: "#934B00", onWarning: "#FFFFFF", warningContainer: "#FFDCC5", onWarningContainer: "#301400",
      info: "#4A4DCF", onInfo: "#FFFFFF", infoContainer: "#E1E0FF", onInfoContainer: "#06006C",
    },
    dark: {
      primary: "#D0BCFF", onPrimary: "#381E72", primaryContainer: "#4F378B", onPrimaryContainer: "#EADDFF", inversePrimary: "#6750A4",
      secondary: "#CCC2DC", onSecondary: "#332D41", secondaryContainer: "#4A4458", onSecondaryContainer: "#E8DEF8",
      tertiary: "#EFB8C8", onTertiary: "#492532", tertiaryContainer: "#633B48", onTertiaryContainer: "#FFD8E4",
      background: "#141218", onBackground: "#E6E0E9", surface: "#141218", onSurface: "#E6E0E9",
      surfaceVariant: "#49454F", onSurfaceVariant: "#CAC4D0", surfaceTint: "#D0BCFF",
      inverseSurface: "#E6E0E9", inverseOnSurface: "#322F35",
      error: "#F2B8B5", onError: "#601410", errorContainer: "#8C1D18", onErrorContainer: "#F9DEDC",
      outline: "#938F99", outlineVariant: "#49454F", scrim: "#000000",
      surfaceBright: "#3B383E", surfaceContainer: "#211F26", surfaceContainerHigh: "#2B2930", surfaceContainerHighest: "#36343B",
      surfaceContainerLow: "#1D1B20", surfaceContainerLowest: "#0F0D13", surfaceDim: "#141218",
      success: "#76DAA1", onSuccess: "#003920", successContainer: "#005231", onSuccessContainer: "#92F7BC",
      warning: "#FFB782", onWarning: "#4F2500", warningContainer: "#703800", onWarningContainer: "#FFDCC5",
      info: "#C0C1FF", onInfo: "#130BA2", infoContainer: "#3031B7", onInfoContainer: "#E1E0FF",
    },
  };

  const COLOR_UTILITIES_URL = "https://cdn.jsdelivr.net/npm/@material/material-color-utilities@0.3.0/+esm";
  let colorUtilities = null;

  /** Loads the color library once. Resolves false offline: only the baseline seed is available then. */
  function load() {
    return import(COLOR_UTILITIES_URL)
      .then((module) => { colorUtilities = module; return true; })
      .catch(() => false);
  }

  function isHexColor(value) {
    return /^#[0-9a-fA-F]{6}$/.test(value);
  }

  // ---------- theme configuration: Seed or Brand ----------
  /** M3 contrast levels (DynamicScheme contrastLevel), and the text contrast Accessible brand mode must reach at each. */
  const CONTRAST_LEVELS = { Standard: 0, Medium: 0.5, High: 1 };
  const MIN_TEXT_CONTRAST = { Standard: 4.5, Medium: 4.5, High: 7 };
  const DEFAULT_CONFIG = {
    colorSource: "Seed", seedColor: BASELINE_SEED, brandPrimary: "#E84E15", brandSecondary: null, brandTertiary: null,
    brandFidelity: "Exact", onBrandColor: "Auto", contrastLevel: "Standard",
  };

  /** Accepts a theme config, or a bare seed hex (older callers). Missing fields take the defaults. */
  const normalize = (config) => (typeof config === "string" ? { ...DEFAULT_CONFIG, seedColor: config } : { ...DEFAULT_CONFIG, ...config });

  /** WCAG 2 contrast ratio of two hex colors (1 to 21). Same math as any contrast checker, no library needed. */
  function contrast(a, b) {
    const luminance = (hexColor) => {
      const [r, g, bl] = [1, 3, 5].map((i) => parseInt(hexColor.slice(i, i + 2), 16) / 255)
        .map((c) => (c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4));
      return 0.2126 * r + 0.7152 * g + 0.0722 * bl;
    };
    const [light, dark] = [luminance(a), luminance(b)].sort((x, y) => y - x);
    return (light + 0.05) / (dark + 0.05);
  }

  /** The source color the scheme (and the harmonized extended colors) is built around. */
  const sourceOf = (config) => (config.colorSource === "Brand" ? config.brandPrimary : config.seedColor);

  function dynamicScheme(config, dark) {
    const { Hct, SchemeTonalSpot, SchemeFidelity, DynamicScheme, TonalPalette, argbFromHex } = colorUtilities;
    const level = CONTRAST_LEVELS[config.contrastLevel] ?? 0;
    if (config.colorSource !== "Brand") return new SchemeTonalSpot(Hct.fromInt(argbFromHex(config.seedColor)), dark, level);
    // Fidelity keeps the brand's chroma (tonal-spot would mute it); optional brand secondary / tertiary replace its palettes.
    const fidelity = new SchemeFidelity(Hct.fromInt(argbFromHex(config.brandPrimary)), dark, level);
    return new DynamicScheme({
      sourceColorArgb: fidelity.sourceColorArgb,
      variant: fidelity.variant,
      contrastLevel: level,
      isDark: dark,
      primaryPalette: fidelity.primaryPalette,
      secondaryPalette: isHexColor(config.brandSecondary) ? TonalPalette.fromInt(argbFromHex(config.brandSecondary)) : fidelity.secondaryPalette,
      tertiaryPalette: isHexColor(config.brandTertiary) ? TonalPalette.fromInt(argbFromHex(config.brandTertiary)) : fidelity.tertiaryPalette,
      neutralPalette: fidelity.neutralPalette,
      neutralVariantPalette: fidelity.neutralVariantPalette,
    });
  }

  /**
   * The brand primary for Exact and Accessible fidelity, in either scheme ([surface] is that scheme's background).
   * Exact: the brand hex itself, with the on-color asked for (Auto = whichever of white/black reads better).
   * Accessible: the tone of the brand's hue nearest to the brand (either direction) that reaches the contrast level's text
   * target both for text on the primary and for the primary used as text on [surface]. Light lands deeper, dark lighter.
   * Returns null when no tone qualifies; the M3 tonal roles stay then.
   */
  function brandPrimary(config, surface) {
    const brand = config.brandPrimary.toUpperCase();
    const white = "#FFFFFF";
    const black = "#000000";
    if (config.brandFidelity === "Exact") {
      const on = config.onBrandColor === "White" ? white : config.onBrandColor === "Black" ? black : contrast(brand, white) >= contrast(brand, black) ? white : black;
      return { primary: brand, onPrimary: on };
    }
    const { Hct, TonalPalette, argbFromHex, hexFromArgb } = colorUtilities;
    const hct = Hct.fromInt(argbFromHex(brand));
    const palette = TonalPalette.fromHueAndChroma(hct.hue, hct.chroma);
    const target = MIN_TEXT_CONTRAST[config.contrastLevel] || 4.5;
    const onColors = config.onBrandColor === "White" ? [white] : config.onBrandColor === "Black" ? [black] : [white, black];
    // Walk outwards from the brand's own tone; the first tone that passes for some allowed on-color is the closest one.
    for (let shift = 0; shift <= 100; shift += 0.5) {
      for (const tone of shift === 0 ? [hct.tone] : [hct.tone - shift, hct.tone + shift]) {
        if (tone < 0 || tone > 100) continue;
        const candidate = hexFromArgb(palette.tone(tone)).toUpperCase();
        if (contrast(candidate, surface) < target) continue;
        const on = onColors.filter((c) => contrast(candidate, c) >= target).sort((a, b) => contrast(candidate, b) - contrast(candidate, a))[0];
        if (on) return { primary: candidate, onPrimary: on };
      }
    }
    return null;
  }

  /**
   * Every color role for [config] in light or dark. Seed: M3 tonal-spot from the seed. Brand: M3 fidelity from the brand
   * color, with the primary per brandFidelity in both schemes (Exact: the brand hex; Accessible: the nearest tone passing
   * text contrast on that scheme; Tonal: plain M3). Offline, only the baseline seed is available.
   */
  function scheme(rawConfig, dark) {
    const config = normalize(rawConfig);
    const base = BASELINE[dark ? "dark" : "light"];
    const source = sourceOf(config);
    const isBaseline = config.colorSource === "Seed" && String(source).toUpperCase() === BASELINE_SEED && config.contrastLevel === "Standard";
    if (!colorUtilities || !isHexColor(source) || isBaseline) return base;
    const { MaterialDynamicColors, argbFromHex, hexFromArgb } = colorUtilities;
    const generated = dynamicScheme(config, dark);
    const result = {};
    for (const role of ROLES) {
      const dynamicColor = MaterialDynamicColors[role];
      result[role] = dynamicColor ? hexFromArgb(dynamicColor.getArgb(generated)).toUpperCase() : base[role];
    }
    if (config.colorSource === "Brand" && config.brandFidelity !== "Tonal") {
      const brand = brandPrimary(config, result.surface);
      if (brand) {
        result.primary = brand.primary;
        result.onPrimary = brand.onPrimary;
        result.surfaceTint = brand.primary;
      }
      // inversePrimary is the primary as the opposite scheme would show it (e.g. on an inverse-surface snackbar).
      const opposite = dynamicScheme(config, !dark);
      const inverse = brandPrimary(config, hexFromArgb(MaterialDynamicColors.surface.getArgb(opposite)).toUpperCase());
      if (inverse) result.inversePrimary = inverse.primary;
    }
    const { Blend, TonalPalette } = colorUtilities;
    const [color, on, container, onContainer] = EXTENDED_TONES[dark ? "dark" : "light"];
    for (const [name, extendedSource] of Object.entries(EXTENDED_SOURCES)) {
      const palette = TonalPalette.fromInt(Blend.harmonize(argbFromHex(extendedSource), argbFromHex(source)));
      const cap = name.charAt(0).toUpperCase() + name.slice(1);
      result[name] = hexFromArgb(palette.tone(color)).toUpperCase();
      result["on" + cap] = hexFromArgb(palette.tone(on)).toUpperCase();
      result[name + "Container"] = hexFromArgb(palette.tone(container)).toUpperCase();
      result["on" + cap + "Container"] = hexFromArgb(palette.tone(onContainer)).toUpperCase();
    }
    return result;
  }

  /** Writes the scheme onto [element] as --md-<role>; components inside read only these. */
  function apply(element, colors) {
    for (const role of ROLES.concat(EXTENDED_ROLES)) element.style.setProperty("--md-" + role, colors[role]);
  }

  const hex = (colors, role) => "Color(0xFF" + colors[role].slice(1).toUpperCase() + ")";

  function kotlinScheme(name, builder, colors) {
    const lines = ROLES.map((role) => "    " + role + " = " + hex(colors, role) + ",");
    return "/** The " + (builder.startsWith("dark") ? "dark" : "light") + " color scheme from the spec. */\npublic val " + name + ": ColorScheme = " + builder + "(\n" + lines.join("\n") + "\n)";
  }

  function kotlinExtended(name, colors) {
    const lines = EXTENDED_ROLES.map((role) => "    " + role + " = " + hex(colors, role) + ",");
    return "/** The " + (name.startsWith("Dark") ? "dark" : "light") + " extended colors from the spec. */\npublic val " + name + ": ExtendedColors = ExtendedColors(\n" + lines.join("\n") + "\n)";
  }

  /** True for roles outside MaterialTheme.colorScheme; Kotlin reads them from AppTheme.extendedColors. */
  const isExtended = (role) => EXTENDED_ROLES.includes(role);

  /** One line describing the configuration, for the export header and the page. */
  function describe(rawConfig) {
    const c = normalize(rawConfig);
    const contrastNote = c.contrastLevel === "Standard" ? "" : ", " + c.contrastLevel.toLowerCase() + " contrast";
    if (c.colorSource !== "Brand") return "seed " + c.seedColor.toUpperCase() + contrastNote;
    return "brand " + c.brandPrimary.toUpperCase() + " (" + c.brandFidelity.toLowerCase() + (c.brandFidelity === "Tonal" ? "" : ", on-color " + c.onBrandColor.toLowerCase()) + ")" +
      (isHexColor(c.brandSecondary) ? ", secondary " + c.brandSecondary.toUpperCase() : "") + (isHexColor(c.brandTertiary) ? ", tertiary " + c.brandTertiary.toUpperCase() : "") + contrastNote;
  }

  /** core:designsystem's Color.kt for this theme configuration: paste it in to make code colors equal playground colors. */
  function kotlinExport(rawConfig) {
    const config = normalize(rawConfig);

    return [
      "// Generated by docs/design-system from " + describe(config) + ". Used by AppTheme when dynamic color is off or unavailable.",
      "import androidx.compose.runtime.Immutable",
      "import androidx.compose.material3.ColorScheme",
      "import androidx.compose.material3.darkColorScheme",
      "import androidx.compose.material3.lightColorScheme",
      "import androidx.compose.ui.graphics.Color",
      "",
      kotlinScheme("LightColors", "lightColorScheme", scheme(config, false)),
      "",
      kotlinScheme("DarkColors", "darkColorScheme", scheme(config, true)),
      "",
      "/** Semantic roles M3 doesn't have; AppTheme provides them as AppTheme.extendedColors. */",
      "@Immutable",
      "public data class ExtendedColors(",
      EXTENDED_ROLES.map((role) => "    /** The " + role + " role. */\n    public val " + role + ": Color,").join("\n"),
      ")",
      "",
      kotlinExtended("LightExtendedColors", scheme(config, false)),
      "",
      kotlinExtended("DarkExtendedColors", scheme(config, true)),
    ].join("\n");
  }

  const api = {
    ROLES, EXTENDED_ROLES, ALL_ROLES: ROLES.concat(EXTENDED_ROLES), BASELINE_SEED, DEFAULT_CONFIG,
    load, scheme, apply, contrast, describe, kotlinExport, isExtended, isHexColor, isGeneratorLoaded: () => colorUtilities !== null,
  };
  if (typeof window !== "undefined") window.DS_THEME = api;
  if (typeof module !== "undefined") module.exports = api;
})();