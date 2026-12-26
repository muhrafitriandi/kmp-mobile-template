/*
 * One renderer per component in spec.js: (component spec, parameter values) -> HTML string.
 * Pure functions (no DOM access), built only from tokens: color roles (--md-*), type, shape, elevation, state layers.
 * Every parameter in the spec changes the output; the self-check renders each one to prove it.
 */
(function () {
  "use strict";

  // ---------- helpers ----------
  const esc = (value) => String(value ?? "").replace(/[&<>"']/g, (ch) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[ch]);
  const role = (name) => (name ? "var(--md-" + name + ")" : "transparent");
  const alpha = (roleName, opacity) => "color-mix(in srgb, " + role(roleName) + " " + Math.round(opacity * 100) + "%, transparent)";
  const font = (styleName) => "font:var(--md-font-" + styleName + ");letter-spacing:var(--md-track-" + styleName + ");";
  const has = (value) => value !== null && value !== undefined && value !== "";
  const pick = (override, fallback) => (has(override) ? override : fallback);
  const px = (value) => value + "px";
  const shadow = (dp) => "var(--md-elevation-" + (dp <= 0 ? 0 : dp <= 1 ? 1 : dp <= 3 ? 2 : dp <= 6 ? 3 : dp <= 8 ? 4 : 5) + ")";
  const icon = (name, size, extra = "") => (name ? '<span class="ds-icon" aria-hidden="true" style="font-size:' + px(size) + ";" + extra + '">' + esc(name) + "</span>" : "");
  const stateClass = (state) => (state && state !== "Enabled" ? " is-" + state.toLowerCase() : "");
  /** Disabled colors: container onSurface 12%, content onSurface 38%. */
  const disabledContainer = (container) => (container ? alpha("onSurface", 0.12) : "transparent");
  const disabledContent = () => alpha("onSurface", 0.38);

  // ---------- buttons ----------
  function toggleColors(styleTokens, checked) {
    if (checked === true) return [pick(styleTokens.checkedContainer, styleTokens.container), pick(styleTokens.checkedContent, styleTokens.content)];
    if (checked === false) return [pick(styleTokens.uncheckedContainer, styleTokens.container), pick(styleTokens.uncheckedContent, styleTokens.content)];
    return [styleTokens.container, styleTokens.content];
  }

  function textButton(spec, v, state, boxShaped) {
    const size = spec.tokens.sizes[v.size];
    const styleTokens = spec.tokens.styles[v.style];
    let [container, content] = toggleColors(styleTokens, v.checked);
    container = pick(v.containerColor, container);
    content = pick(v.contentColor, content);
    // Expressive toggles: a round button turns square when checked, a square one turns round.
    const roundRadius = size.height / 2;
    let radius = boxShaped ? size.boxRadius : roundRadius;
    if (v.checked === true) radius = boxShaped ? roundRadius : size.boxRadius;
    radius = boxShaped ? pick(v.cornerRadius, radius) : radius;
    const borderWidth = pick(v.borderWidth, styleTokens.border ? 1 : 0);
    const borderColor = pick(v.borderColor, "outlineVariant");
    const elevation = pick(v.elevation, styleTokens.elevation);
    const iconSize = pick(v.iconSize, size.iconSize);
    const enabled = v.enabled !== false;
    const css = [
      "--h:" + px(Math.max(size.height, pick(v.minHeight, 0))), "--min-w:" + px(pick(v.minWidth, 48)),
      "--pad:" + px(pick(v.contentPadding, size.padding)), "--gap:" + px(pick(v.iconSpacing, size.gap)),
      "--radius:" + px(radius), "--radius-pressed:" + px(size.pressedRadius),
      "--container:" + (enabled ? role(container) : disabledContainer(container)),
      "--content:" + (enabled ? role(content) : disabledContent()),
      "--border:" + (borderWidth > 0 ? px(borderWidth) + " solid " + (enabled ? role(borderColor) : alpha("onSurface", 0.12)) : "0 solid transparent"),
      "box-shadow:" + (enabled ? shadow(elevation) : "none"),
      font(pick(v.textStyle, size.textStyle)),
    ].join(";");
    const label = '<span class="ds-label">' + esc(v.text) + "</span>";
    return '<button type="button" class="ds-btn ds-state' + stateClass(state) + (enabled ? "" : " is-disabled") + '" style="' + css + '"' +
      (v.checked === null || v.checked === undefined ? "" : ' aria-pressed="' + v.checked + '"') + (enabled ? "" : " disabled") + ">" +
      icon(v.leadingIcon, iconSize) + label + icon(v.trailingIcon, iconSize) + "</button>";
  }

  function iconButton(spec, v, state, boxShaped) {
    const size = spec.tokens.sizes[v.size];
    const styleTokens = spec.tokens.styles[v.style];
    let [container, content] = toggleColors(styleTokens, v.checked);
    container = pick(v.containerColor, container);
    content = pick(v.contentColor, content);
    const width = size.widths[v.width];
    const roundRadius = size.height / 2;
    let radius = boxShaped ? size.boxRadius : roundRadius;
    if (v.checked === true) radius = boxShaped ? roundRadius : size.boxRadius;
    radius = boxShaped ? pick(v.cornerRadius, radius) : radius;
    const borderWidth = pick(v.borderWidth, styleTokens.border ? 1 : 0);
    const enabled = v.enabled !== false;
    const filledIcon = v.checked === true ? "font-variation-settings:'FILL' 1;" : "";
    const css = [
      "--h:" + px(size.height), "--min-w:" + px(width), "--pad:0px", "--gap:0px", "width:" + px(width),
      "--radius:" + px(radius), "--radius-pressed:" + px(Math.max(8, Math.round(size.boxRadius * 0.6))),
      "--container:" + (enabled ? role(container) : disabledContainer(container)),
      "--content:" + (enabled ? role(content) : disabledContent()),
      "--border:" + (borderWidth > 0 ? px(borderWidth) + " solid " + (enabled ? role(pick(v.borderColor, "outlineVariant")) : alpha("onSurface", 0.12)) : "0 solid transparent"),
    ].join(";");
    return '<button type="button" class="ds-btn ds-state' + stateClass(state) + (enabled ? "" : " is-disabled") + '" style="' + css + '" aria-label="' + esc(v.contentDescription) + '"' +
      (has(v.checked) ? ' aria-pressed="' + v.checked + '"' : "") + (enabled ? "" : " disabled") + ">" + icon(v.icon, pick(v.iconSize, size.iconSize), filledIcon) + "</button>";
  }

  function segmentedControl(spec, v, state) {
    const t = spec.tokens;
    const count = v.optionCount;
    const enabled = v.enabled !== false;
    const selected = new Set(v.selection === "Multi" ? [0, v.selectedIndex] : [v.selectedIndex]);
    const border = pick(v.borderColor, "outline");
    const segments = Array.from({ length: count }, (_, i) => {
      const isSelected = selected.has(i);
      const container = isSelected ? pick(v.activeContainerColor, "secondaryContainer") : null;
      const content = isSelected ? pick(v.activeContentColor, "onSecondaryContainer") : pick(v.inactiveContentColor, "onSurface");
      const leading = isSelected ? "check" : v.showIcons ? t.icons[i] : null;
      const css = [
        "--container:" + (enabled ? role(container) : disabledContainer(container)), "--content:" + (enabled ? role(content) : disabledContent()),
        "border-left:" + (i === 0 ? "0" : "1px solid " + (enabled ? role(border) : alpha("onSurface", 0.12))),
        font(pick(v.textStyle, "labelLarge")),
      ].join(";");
      return '<button type="button" class="ds-segment ds-state' + (i === 0 ? stateClass(state) : "") + '" style="' + css + '" aria-pressed="' + isSelected + '"' + (enabled ? "" : " disabled") + ">" +
        icon(leading, 18) + "<span>" + esc(t.labels[i]) + "</span></button>";
    }).join("");
    return '<div class="ds-segmented" role="group" style="height:' + px(Math.max(t.height, pick(v.minHeight, 0))) + ";border:1px solid " + (enabled ? role(border) : alpha("onSurface", 0.12)) + '">' + segments + "</div>";
  }

  function floatingButton(spec, v, state) {
    const size = spec.tokens.sizes[v.size];
    const [defaultContainer, defaultContent] = spec.tokens.colors[v.color];
    const extended = has(v.text);
    const expanded = extended && v.expanded !== false;
    const css = [
      "--h:" + px(size.height), "--min-w:" + px(size.height), "--pad:" + px(expanded ? size.padding : 0), "--gap:" + px(expanded ? 12 : 0),
      "--radius:" + px(pick(v.cornerRadius, size.radius)), "--radius-pressed:" + px(pick(v.cornerRadius, size.radius)),
      "--container:" + role(pick(v.containerColor, defaultContainer)), "--content:" + role(pick(v.contentColor, defaultContent)),
      "--border:0 solid transparent", "box-shadow:" + shadow(pick(v.elevation, 6)),
      expanded ? "" : "width:" + px(size.height), font(v.size === "Regular" ? "labelLarge" : "titleMedium"),
    ].join(";");
    return '<button type="button" class="ds-btn ds-state' + stateClass(state) + '" style="' + css + '" aria-label="' + esc(v.contentDescription) + '">' +
      icon(v.icon, pick(v.iconSize, size.iconSize)) + (expanded ? '<span class="ds-label">' + esc(v.text) + "</span>" : "") + "</button>";
  }

  // ---------- text inputs ----------
  function inputField(spec, v, state, password) {
    const outlined = v.style === "Outlined";
    const enabled = v.enabled !== false;
    const focused = state === "Focused";
    const error = v.isError === true;
    const accent = error ? "error" : pick(v.focusedIndicatorColor, "primary");
    const labelColor = !enabled ? disabledContent() : error ? role("error") : focused ? role(accent) : role("onSurfaceVariant");
    const lineColor = !enabled ? alpha("onSurface", 0.38) : error || focused ? role(accent) : role(outlined ? "outline" : "onSurfaceVariant");
    const lineWidth = focused || error ? 2 : 1;
    const radius = pick(v.cornerRadius, 4);
    const container = outlined ? null : pick(v.containerColor, "surfaceContainerHighest");
    const textColor = enabled ? role(pick(v.textColor, "onSurface")) : disabledContent();
    const iconColor = enabled ? (error ? role("error") : role("onSurfaceVariant")) : disabledContent();
    const visible = password ? v.visible === true : true;
    const trailing = password ? (visible ? "visibility_off" : "visibility") : v.trailingIcon;
    const multi = !password && v.singleLine === false;
    const value = esc(v.value);
    const field = multi
      ? '<textarea class="ds-input-control" rows="3"' + (v.readOnly ? " readonly" : "") + (enabled ? "" : " disabled") + ' style="color:' + textColor + ";" + font(pick(v.textStyle, "bodyLarge")) + '" placeholder="' + esc(v.placeholder) + '">' + value + "</textarea>"
      : '<input class="ds-input-control" type="' + (visible ? "text" : "password") + '" value="' + value + '"' + (v.readOnly ? " readonly" : "") + (enabled ? "" : " disabled") +
        ' placeholder="' + esc(v.placeholder) + '" style="color:' + textColor + ";" + font(pick(v.textStyle, "bodyLarge")) + '">';
    const frame = outlined
      ? "border:" + px(lineWidth) + " solid " + lineColor + ";border-radius:" + px(radius) + ";background:" + role(pick(v.containerColor, null))
      : "border-bottom:" + px(lineWidth) + " solid " + lineColor + ";border-radius:" + px(radius) + " " + px(radius) + " 0 0;background:" + (enabled ? role(container) : alpha("onSurface", 0.04));
    const label = has(v.label) ? '<span class="ds-input-label" style="color:' + labelColor + ";" + font("bodySmall") + (outlined ? "background:var(--md-surface);" : "") + '">' + esc(v.label) + "</span>" : "";
    const supporting = has(v.supportingText) || (!password && v.maxLength > 0)
      ? '<div class="ds-input-support" style="color:' + (error ? role("error") : enabled ? role("onSurfaceVariant") : disabledContent()) + ";" + font("bodySmall") + '"><span>' + esc(v.supportingText) + "</span>" +
        (!password && v.maxLength > 0 ? "<span>" + String(v.value ?? "").length + "/" + v.maxLength + "</span>" : "") + "</div>"
      : "";
    return '<div class="ds-input' + (outlined ? " is-outlined" : "") + stateClass(state) + '">' +
      '<label class="ds-input-frame" style="' + frame + '">' +
      icon(v.leadingIcon, 24, "color:" + iconColor) +
      '<span class="ds-input-body">' + label + '<span class="ds-input-row">' +
      (has(v.prefix) ? '<span style="color:' + role("onSurfaceVariant") + ";" + font("bodyLarge") + '">' + esc(v.prefix) + "</span>" : "") + field +
      (has(v.suffix) ? '<span style="color:' + role("onSurfaceVariant") + ";" + font("bodyLarge") + '">' + esc(v.suffix) + "</span>" : "") +
      "</span></span>" + (error && !password && !trailing ? icon("info", 24, "color:" + role("error")) : icon(trailing, 24, "color:" + iconColor)) +
      "</label>" + supporting + "</div>";
  }

  // ---------- selection ----------
  function chip(spec, v, state) {
    const enabled = v.enabled !== false;
    const selectable = v.type === "Filter" || v.type === "Input";
    const selected = selectable && v.selected === true;
    const container = selected ? pick(v.selectedContainerColor, "secondaryContainer") : v.elevated ? pick(v.containerColor, "surfaceContainerLow") : pick(v.containerColor, null);
    const labelColor = selected ? "onSecondaryContainer" : pick(v.labelColor, "onSurfaceVariant");
    const showBorder = !selected && !v.elevated;
    const borderWidth = showBorder ? pick(v.borderWidth, 1) : 0;
    const leading = selected && v.type === "Filter" ? "check" : v.leadingIcon;
    const leadingColor = selected ? "onSecondaryContainer" : "primary";
    const css = [
      "--h:32px", "--min-w:0px", "--pad:" + (leading ? "8px 16px 8px 8px" : "0 16px"), "--gap:8px",
      "--radius:" + px(pick(v.cornerRadius, 8)), "--radius-pressed:" + px(pick(v.cornerRadius, 8)),
      "--container:" + (enabled ? role(container) : disabledContainer(container)), "--content:" + (enabled ? role(labelColor) : disabledContent()),
      "--border:" + (borderWidth > 0 ? px(borderWidth) + " solid " + (enabled ? role(pick(v.borderColor, "outlineVariant")) : alpha("onSurface", 0.12)) : "0 solid transparent"),
      "box-shadow:" + (v.elevated && enabled ? shadow(1) : "none"), font(pick(v.textStyle, "labelLarge")),
    ].join(";");
    return '<button type="button" class="ds-btn ds-chip ds-state' + stateClass(state) + '" style="' + css + '"' + (selectable ? ' aria-pressed="' + selected + '"' : "") + (enabled ? "" : " disabled") + ">" +
      icon(leading, 18, enabled ? "color:" + role(leadingColor) : "") + '<span class="ds-label">' + esc(v.text) + "</span>" +
      (v.type === "Input" && v.removable ? icon("close", 18) : "") + "</button>";
  }

  function checkboxBox(stateValue, enabled, error, colors) {
    const on = stateValue === "On";
    const mixed = stateValue === "Indeterminate";
    const filled = on || mixed;
    const checkedColor = error ? "error" : pick(colors.checked, "primary");
    const boxColor = !enabled ? alpha("onSurface", 0.38) : filled ? role(checkedColor) : error ? role("error") : role(pick(colors.unchecked, "onSurfaceVariant"));
    const mark = on ? "check" : mixed ? "remove" : null;
    return '<span class="ds-checkbox" style="border-color:' + boxColor + ";background:" + (filled ? boxColor : "transparent") + '">' +
      icon(mark, 16, "color:" + (enabled ? role(error ? "onError" : pick(colors.checkmark, "onPrimary")) : role("surface")) + ";font-variation-settings:'wght' 700") + "</span>";
  }

  function labeledRow(control, label, v, state, labelFirst = false) {
    const enabled = v.enabled !== false;
    const text = '<span style="color:' + (enabled ? role("onSurface") : disabledContent()) + ";" + font(pick(v.labelStyle, "bodyLarge")) + '">' + esc(label) + "</span>";
    return '<label class="ds-labeled' + stateClass(state) + (labelFirst ? " is-spread" : "") + '" style="gap:' + px(pick(v.spacing, labelFirst ? 16 : 4)) + '">' +
      (labelFirst ? text + control : control + text) + "</label>";
  }

  function labeledCheckbox(spec, v, state) {
    const box = '<span class="ds-touch ds-state' + stateClass(state) + '" style="--content:' + role(v.isError ? "error" : "primary") + '">' +
      checkboxBox(v.state, v.enabled !== false, v.isError === true, { checked: v.checkedColor, unchecked: v.uncheckedColor, checkmark: v.checkmarkColor }) + "</span>";
    return labeledRow(box, v.label, v, null);
  }

  function labeledRadioButton(spec, v, state) {
    const enabled = v.enabled !== false;
    const color = !enabled ? alpha("onSurface", 0.38) : v.selected ? role(pick(v.selectedColor, "primary")) : role(pick(v.unselectedColor, "onSurfaceVariant"));
    const radio = '<span class="ds-touch ds-state' + stateClass(state) + '" style="--content:' + role("primary") + '"><span class="ds-radio" style="border-color:' + color + '">' +
      (v.selected ? '<span class="ds-radio-dot" style="background:' + color + '"></span>' : "") + "</span></span>";
    return labeledRow(radio, v.label, v, null);
  }

  function switchTrack(checked, enabled, thumbIcon, colors, state) {
    const track = checked ? (enabled ? role(pick(colors.checkedTrack, "primary")) : alpha("onSurface", 0.12)) : enabled ? role(pick(colors.uncheckedTrack, "surfaceContainerHighest")) : alpha("surfaceContainerHighest", 0.12);
    const thumb = checked ? (enabled ? role(pick(colors.checkedThumb, "onPrimary")) : role("surface")) : enabled ? role("outline") : alpha("onSurface", 0.38);
    const pressed = state === "Pressed";
    const thumbSize = pressed ? 28 : checked || thumbIcon ? 24 : 16;
    const border = checked ? "transparent" : enabled ? role("outline") : alpha("onSurface", 0.12);
    return '<span class="ds-switch ds-state' + stateClass(state) + '" style="background:' + track + ";border-color:" + border + ";--content:" + role(checked ? "primary" : "onSurface") + '">' +
      '<span class="ds-switch-thumb" style="width:' + px(thumbSize) + ";height:" + px(thumbSize) + ";background:" + thumb + ";" + (checked ? "right:" + px((32 - thumbSize) / 2 - 2) : "left:" + px((32 - thumbSize) / 2 - 2)) + '">' +
      icon(thumbIcon && (checked || thumbIcon !== "check") ? thumbIcon : thumbIcon ? "close" : null, 16, "color:" + role(checked ? "onPrimaryContainer" : "surfaceContainerHighest")) + "</span></span>";
  }

  function labeledSwitch(spec, v, state) {
    const control = switchTrack(v.checked === true, v.enabled !== false, v.thumbIcon, { checkedTrack: v.checkedTrackColor, checkedThumb: v.checkedThumbColor, uncheckedTrack: v.uncheckedTrackColor }, state);
    return labeledRow(control, v.label, v, null, v.labelPosition !== "End");
  }

  function slider(spec, v, state, range) {
    const t = spec.tokens;
    const enabled = v.enabled !== false;
    const track = t.trackHeights[v.trackSize];
    const handleHeight = Math.max(44, track + 16);
    const startValue = range ? Math.min(v.start, v.end) : 0;
    const endValue = range ? Math.max(v.start, v.end) : v.value;
    const active = enabled ? role(pick(v.activeTrackColor, "primary")) : alpha("onSurface", 0.38);
    const inactive = enabled ? role(pick(v.inactiveTrackColor, "secondaryContainer")) : alpha("onSurface", 0.12);
    const thumb = enabled ? role(pick(v.thumbColor, "primary")) : alpha("onSurface", 0.38);
    const radius = Math.min(track / 2, 12);
    const pct = (n) => ((n - t.min) / (t.max - t.min)) * 100;
    const stops = v.steps > 0
      ? Array.from({ length: v.steps + 2 }, (_, i) => {
          const at = (i / (v.steps + 1)) * 100;
          const onActive = at >= pct(startValue) && at <= pct(endValue);
          return '<span class="ds-slider-stop" style="left:' + at + "%;background:" + (onActive ? role("onPrimary") : role("onSecondaryContainer")) + '"></span>';
        }).join("")
      : "";
    const handle = (value) => '<span class="ds-slider-handle ds-state' + stateClass(state) + '" style="left:' + pct(value) + "%;height:" + px(handleHeight) + ";background:" + thumb + ";--content:" + thumb + '">' +
      (v.showValueLabel ? '<span class="ds-slider-label" style="' + font("labelLarge") + '">' + Math.round(value) + "</span>" : "") + "</span>";
    const segments = range
      ? '<span class="ds-slider-track" style="left:0;width:calc(' + pct(startValue) + '% - 6px);background:' + inactive + ";border-radius:" + px(radius) + '"></span>' +
        '<span class="ds-slider-track" style="left:calc(' + pct(startValue) + "% + 6px);width:calc(" + (pct(endValue) - pct(startValue)) + "% - 12px);background:" + active + ";border-radius:" + px(radius) + '"></span>' +
        '<span class="ds-slider-track" style="left:calc(' + pct(endValue) + "% + 6px);right:0;background:" + inactive + ";border-radius:" + px(radius) + '"></span>'
      : '<span class="ds-slider-track" style="left:0;width:calc(' + pct(endValue) + "% - 6px);background:" + active + ";border-radius:" + px(radius) + '"></span>' +
        '<span class="ds-slider-track" style="left:calc(' + pct(endValue) + "% + 6px);right:0;background:" + inactive + ";border-radius:" + px(radius) + '"></span>';
    return '<div class="ds-slider" style="height:' + px(handleHeight) + ";--track:" + px(track) + '">' + segments + stops + (range ? handle(startValue) : "") + handle(endValue) + "</div>";
  }

  // ---------- containment ----------
  function contentCard(spec, v, state) {
    const enabled = v.enabled !== false;
    const defaults = { Elevated: ["surfaceContainerLow", 1, 0], Filled: ["surfaceContainerHighest", 0, 0], Outlined: ["surface", 0, 1] }[v.style];
    const container = pick(v.containerColor, defaults[0]);
    const borderWidth = pick(v.borderWidth, defaults[2]);
    const radius = pick(v.cornerRadius, 12);
    const padding = pick(v.contentPadding, 16);
    const media = v.media === "image"
      ? '<div class="ds-media" style="border-radius:' + px(radius) + " " + px(radius) + ' 0 0">' + icon("image", 40, "color:" + role("onPrimaryContainer")) + "</div>"
      : "";
    const actions = v.actions === "two"
      ? '<div class="ds-actions">' +
        render("box-button", { leadingIcon: null, text: "Details", style: "Text", size: "Small", enabled }) +
        render("box-button", { leadingIcon: null, text: "Book", style: "Filled", size: "Small", enabled }) + "</div>"
      : "";
    const css = [
      "background:" + (enabled ? role(container) : alpha("surfaceVariant", 0.38)), "color:" + role(pick(v.contentColor, "onSurface")),
      "border-radius:" + px(radius), "box-shadow:" + (enabled ? shadow(pick(v.elevation, defaults[1])) : "none"),
      "border:" + (borderWidth > 0 ? px(borderWidth) + " solid " + role(pick(v.borderColor, "outlineVariant")) : "0"),
      "--content:" + role("onSurface"), enabled ? "" : "opacity:.6",
    ].join(";");
    return '<article class="ds-card' + (v.clickable ? " ds-state" + stateClass(state) : "") + '" style="' + css + '">' + media +
      '<div class="ds-card-body" style="padding:' + px(padding) + '">' +
      (has(v.title) ? '<h3 style="margin:0;' + font("titleLarge") + '">' + esc(v.title) + "</h3>" : "") +
      (has(v.body) ? '<p style="margin:0;color:' + role("onSurfaceVariant") + ";" + font("bodyMedium") + '">' + esc(v.body) + "</p>" : "") +
      actions + "</div></article>";
  }

  function listRow(spec, v, state) {
    const enabled = v.enabled !== false;
    const lines = 1 + (has(v.overline) ? 1 : 0) + (has(v.supportingText) ? 1 : 0);
    const minHeight = lines === 1 ? 56 : lines === 2 ? 72 : 88;
    const muted = enabled ? role(pick(v.supportingColor, "onSurfaceVariant")) : disabledContent();
    const leading = {
      none: "",
      icon: icon("directions_run", 24, "color:" + muted),
      avatar: '<span class="ds-avatar" style="' + font("titleMedium") + '">AL</span>',
      image: '<span class="ds-media ds-thumb">' + icon("image", 24, "color:" + role("onPrimaryContainer")) + "</span>",
      checkbox: checkboxBox("On", enabled, false, {}),
    }[v.leadingContent];
    const trailing = {
      none: "",
      icon: icon("more_vert", 24, "color:" + muted),
      text: '<span style="color:' + muted + ";" + font("labelSmall") + '">7:05</span>',
      switch: switchTrack(true, enabled, null, {}, null),
    }[v.trailingContent];
    // Placeholder: each line of a text becomes a shimmer line (an inline background cloned per line), like ListRow(shimmer).
    const text = (t) => v.placeholder ? '<span class="ds-shimmer-text" style="' + shimmerFill({}) + '">' + esc(t) + "</span>" : esc(t);
    return '<div class="ds-list-row' + (v.clickable && !v.placeholder ? " ds-state" + stateClass(state) : "") + '"' + (v.placeholder ? ' aria-busy="true"' : "") + ' style="min-height:' + px(minHeight) + ";padding:8px " + px(pick(v.contentPadding, 16)) +
      ";background:" + (has(v.containerColor) ? role(v.containerColor) : "transparent") + ";--content:" + role("onSurface") + ";" + (v.showDivider ? "border-bottom:1px solid " + role("outlineVariant") + ";" : "") + (lines === 3 ? "align-items:flex-start;" : "") + '">' +
      leading + '<div class="ds-list-text">' +
      (has(v.overline) ? '<span style="color:' + muted + ";" + font("labelSmall") + '">' + text(v.overline) + "</span>" : "") +
      '<span style="color:' + (enabled ? role(pick(v.headlineColor, "onSurface")) : disabledContent()) + ";" + font("bodyLarge") + '">' + text(v.headline) + "</span>" +
      (has(v.supportingText) ? '<span style="color:' + muted + ";" + font("bodyMedium") + '">' + text(v.supportingText) + "</span>" : "") +
      "</div>" + trailing + "</div>";
  }

  function confirmDialog(spec, v) {
    const centered = has(v.icon);
    const confirmColor = v.destructive ? "error" : "primary";
    return '<div class="ds-scrim-stage"><div class="ds-scrim" style="background:' + alpha("scrim", 0.32) + '"></div>' +
      '<div class="ds-dialog" role="dialog" style="background:' + role(pick(v.containerColor, "surfaceContainerHigh")) + ";border-radius:" + px(pick(v.cornerRadius, 28)) + ";text-align:" + (centered ? "center" : "left") + '">' +
      (centered ? icon(v.icon, 24, "color:" + role(v.destructive ? "error" : "secondary")) : "") +
      '<h3 style="margin:0;color:' + role(pick(v.titleColor, "onSurface")) + ";" + font(pick(v.titleStyle, "headlineSmall")) + '">' + esc(v.title) + "</h3>" +
      (has(v.text) ? '<p style="margin:0;text-align:left;color:' + role(pick(v.textColor, "onSurfaceVariant")) + ";" + font("bodyMedium") + '">' + esc(v.text) + "</p>" : "") +
      '<div class="ds-actions">' +
      (has(v.dismissText) ? render("pill-button", { leadingIcon: null, text: v.dismissText, style: "Text", size: "Small" }) : "") +
      render("pill-button", { leadingIcon: null, text: v.confirmText, style: "Text", size: "Small", contentColor: confirmColor }) +
      "</div></div></div>";
  }

  function bottomSheet(spec, v) {
    const content = v.content === "form"
      ? '<div class="ds-sheet-form">' + render("input-field", { value: "Weekend in Lisbon", label: "Trip name", style: "Outlined" }) +
        render("pill-button", { leadingIcon: null, text: "Create trip", style: "Filled", size: "Medium" }) + "</div>"
      : [["share", "Share"], ["link", "Copy link"], ["edit", "Rename"], ["delete", "Delete"]]
          .map(([name, label]) => '<div class="ds-list-row" style="min-height:56px;padding:8px 24px;--content:' + role("onSurface") + '">' + icon(name, 24, "color:" + role("onSurfaceVariant")) +
            '<span style="' + font("bodyLarge") + '">' + label + "</span></div>").join("");
    const radius = pick(v.cornerRadius, 28);
    return '<div class="ds-scrim-stage is-bottom"><div class="ds-scrim" style="background:color-mix(in srgb, ' + role(pick(v.scrimColor, "scrim")) + " " + pick(v.scrimOpacity, 32) + '%, transparent)"></div>' +
      '<div class="ds-sheet" style="background:' + role(pick(v.containerColor, "surfaceContainerLow")) + ";border-radius:" + px(radius) + " " + px(radius) + ' 0 0">' +
      (v.showDragHandle && v.dismissible !== false ? '<span class="ds-drag-handle" style="background:' + role("onSurfaceVariant") + '"></span>' : '<span style="height:16px;display:block"></span>') +
      content + "</div></div>";
  }

  function messageSheet(spec, v) {
    const button = (name) => {
      const style = v[name + "Style"];
      const enabled = v[name + "Enabled"] !== false && !v[name + "Loading"];
      const destructive = v[name + "Destructive"];
      const container = !destructive ? null : style === "Filled" ? "error" : style === "Tonal" ? "errorContainer" : null;
      const content = !destructive ? null : style === "Filled" ? "onError" : style === "Tonal" ? "onErrorContainer" : "error";
      return '<div class="ds-sheet-action">' + render("pill-button", { leadingIcon: null, text: v[name + "Text"], style, size: "Small", enabled, containerColor: container, contentColor: content }) +
        (v[name + "Loading"] ? '<span class="ds-sheet-spinner">' + render("progress-ring", { determinate: false, size: 20, thickness: 2, color: "onSurfaceVariant" }) + "</span>" : "") + "</div>";
    };
    const secondary = has(v.secondaryText) ? button("secondary") : "";
    const sideBySide = v.actionLayout === "SideBySide";
    return '<div class="ds-scrim-stage is-bottom"><div class="ds-scrim" style="background:' + alpha("scrim", 0.32) + '"></div>' +
      '<div class="ds-sheet" style="background:' + role(pick(v.containerColor, "surfaceContainerLow")) + ';border-radius:28px 28px 0 0">' +
      (v.dismissible ? '<span class="ds-drag-handle" style="background:' + role("onSurfaceVariant") + '"></span>' : '<span style="height:24px;display:block"></span>') +
      '<div class="ds-sheet-message">' +
      (has(v.icon) ? '<span class="ds-empty-art" style="width:72px;height:72px;background:' + role(pick(v.iconContainerColor, "secondaryContainer")) + '">' + icon(v.icon, 32, "color:" + role(pick(v.iconColor, "onSecondaryContainer"))) + "</span>" : "") +
      '<h3 style="margin:0;color:' + role("onSurface") + ";" + font("titleLarge") + '">' + esc(v.title) + "</h3>" +
      (has(v.description) ? '<p style="margin:0;color:' + role("onSurfaceVariant") + ";" + font("bodyMedium") + '">' + esc(v.description) + "</p>" : "") +
      '<div class="ds-sheet-actions' + (sideBySide ? " is-row" : "") + '">' + (sideBySide ? secondary + button("primary") : button("primary") + secondary) + "</div></div></div></div>";
  }

  // ---------- navigation ----------
  function topBar(spec, v) {
    const t = spec.tokens;
    const collapsed = v.scrolled && (v.type === "Medium" || v.type === "Large");
    const type = collapsed ? "Small" : v.type;
    const container = v.scrolled ? pick(v.scrolledContainerColor, "surfaceContainer") : pick(v.containerColor, "surface");
    const iconColor = "color:" + role("onSurfaceVariant");
    const actionIcons = ["search", "share", "more_vert"].slice(0, Number(v.actions));
    const navButton = v.navigationIcon ? '<span class="ds-bar-icon">' + icon(v.navigationIcon, 24, "color:" + role("onSurface")) + "</span>" : "";
    const actions = actionIcons.map((name) => '<span class="ds-bar-icon">' + icon(name, 24, iconColor) + "</span>").join("");
    const titleStyle = pick(v.titleStyle, t.titleStyles[type]);
    const titleBlock = '<div class="ds-bar-title" style="' + (type === "CenterAligned" ? "text-align:center;" : "") + '">' +
      '<div style="color:' + role(pick(v.titleColor, "onSurface")) + ";" + font(titleStyle) + '">' + esc(v.title) + "</div>" +
      (has(v.subtitle) ? '<div style="color:' + role("onSurfaceVariant") + ";" + font(type === "Large" ? "titleMedium" : "labelMedium") + '">' + esc(v.subtitle) + "</div>" : "") + "</div>";
    const big = type === "Medium" || type === "Large";
    return '<header class="ds-top-bar" style="min-height:' + px(t.heights[type]) + ";background:" + role(container) + ";box-shadow:" + (v.scrolled ? shadow(3) : "none") + '">' +
      '<div class="ds-bar-row">' + navButton + (big ? '<span style="flex:1"></span>' : titleBlock) + actions + "</div>" +
      (big ? '<div class="ds-bar-big">' + titleBlock + "</div>" : "") + "</header>";
  }

  function bottomNavBar(spec, v) {
    const items = spec.tokens.items.slice(0, v.itemCount);
    const selected = Math.min(v.selectedIndex, items.length - 1);
    const cells = items.map(([label, name], i) => {
      const isSelected = i === selected;
      const showLabel = v.labels === "Always" || (v.labels === "Selected" && isSelected);
      const content = isSelected ? pick(v.selectedContentColor, "onSecondaryContainer") : pick(v.unselectedContentColor, "onSurfaceVariant");
      const badge = i === items.length - 1 && v.badgeCount >= 0 ? badgeHtml(v.badgeCount === 0 ? null : v.badgeCount, null, null) : "";
      return '<div class="ds-nav-item"><span class="ds-nav-indicator" style="background:' + (isSelected ? role(pick(v.indicatorColor, "secondaryContainer")) : "transparent") + '">' +
        icon(name, 24, "color:" + role(content) + ";" + (isSelected ? "font-variation-settings:'FILL' 1" : "")) + badge + "</span>" +
        (showLabel ? '<span style="color:' + role(isSelected ? "secondary" : pick(v.unselectedContentColor, "onSurfaceVariant")) + ";" + font("labelMedium") + '">' + label + "</span>" : "") + "</div>";
    }).join("");
    return '<nav class="ds-nav-bar" style="background:' + role(pick(v.containerColor, "surfaceContainer")) + '">' + cells + "</nav>";
  }

  function tabBar(spec, v) {
    const tabs = spec.tokens.tabs.slice(0, v.tabCount);
    const selected = Math.min(v.selectedIndex, tabs.length - 1);
    const primary = v.type === "Primary";
    const cells = tabs.map(([label, name], i) => {
      const isSelected = i === selected;
      const color = isSelected ? pick(v.selectedContentColor, primary ? "primary" : "onSurface") : pick(v.unselectedContentColor, "onSurfaceVariant");
      const indicator = isSelected
        ? '<span class="ds-tab-indicator' + (primary ? " is-primary" : "") + '" style="background:' + role(pick(v.indicatorColor, "primary")) + '"></span>'
        : "";
      const stacked = primary && v.showIcons;
      return '<div class="ds-tab' + (stacked ? " is-stacked" : "") + '" style="color:' + role(color) + ";" + (v.scrollable ? "flex:0 0 auto;min-width:90px;" : "") + '">' +
        '<span class="ds-tab-content">' + (v.showIcons ? icon(name, 24) : "") + '<span style="' + font(pick(v.textStyle, "titleSmall")) + '">' + label + "</span>" + indicator + "</span></div>";
    }).join("");
    return '<div class="ds-tab-bar' + (v.scrollable ? " is-scrollable" : "") + '" role="tablist" style="background:' + role(pick(v.containerColor, "surface")) + ";border-bottom:1px solid " + role("surfaceVariant") + '">' + cells + "</div>";
  }

  // ---------- communication ----------
  function messageBar(spec, v) {
    const action = has(v.actionLabel) ? '<span class="ds-bar-action" style="color:' + role(pick(v.actionColor, "inversePrimary")) + ";" + font("labelLarge") + '">' + esc(v.actionLabel) + "</span>" : "";
    const dismiss = v.withDismissAction ? icon("close", 24, "color:" + role(pick(v.contentColor, "inverseOnSurface"))) : "";
    return '<div class="ds-message-bar' + (v.actionOnNewLine ? " is-stacked" : "") + '" style="background:' + role(pick(v.containerColor, "inverseSurface")) + ";color:" + role(pick(v.contentColor, "inverseOnSurface")) +
      ";border-radius:" + px(pick(v.cornerRadius, 4)) + ";box-shadow:" + shadow(3) + '"><span class="ds-message-text" style="' + font(pick(v.textStyle, "bodyMedium")) + '">' + esc(v.message) + "</span>" +
      '<span class="ds-message-actions">' + action + dismiss + "</span></div>";
  }

  function wavePath(width, height, amplitude, wavelength) {
    const points = [];
    for (let x = 0; x <= width; x += 2) points.push(x + "," + (height / 2 + Math.sin((x / wavelength) * Math.PI * 2) * amplitude).toFixed(2));
    return "M" + points.join(" L");
  }

  function progressBar(spec, v) {
    const thickness = pick(v.thickness, 4);
    const gap = pick(v.gapSize, 4);
    const color = role(pick(v.color, "primary"));
    const track = role(pick(v.trackColor, "secondaryContainer"));
    const height = v.wavy ? thickness + 6 : thickness;
    if (!v.determinate) {
      return '<div class="ds-progress-bar is-indeterminate" style="height:' + px(height) + ";--bar:" + color + ";--track:" + track + ";--thick:" + px(thickness) + ";--gap:" + px(gap) + '"><span></span></div>';
    }
    const progress = Math.max(0, Math.min(100, v.progress));
    const active = v.wavy
      ? '<svg class="ds-wave" viewBox="0 0 300 ' + height + '" preserveAspectRatio="none" style="width:' + progress + '%;height:' + px(height) + '"><path d="' + wavePath(300, height, 3, 40) +
        '" fill="none" stroke="' + color + '" stroke-width="' + thickness + '" stroke-linecap="round"/></svg>'
      : '<span class="ds-bar-seg" style="width:' + progress + "%;background:" + color + ";height:" + px(thickness) + '"></span>';
    return '<div class="ds-progress-bar" style="height:' + px(height) + ";gap:" + px(progress > 0 && progress < 100 ? gap : 0) + '">' + active +
      (progress < 100 ? '<span class="ds-bar-seg" style="flex:1;background:' + track + ";height:" + px(thickness) + '"></span><span class="ds-stop" style="width:' + px(thickness) + ";height:" + px(thickness) + ";background:" + color + '"></span>' : "") + "</div>";
  }

  function progressRing(spec, v) {
    const size = pick(v.size, 48);
    const thickness = pick(v.thickness, 4);
    const radius = (size - thickness - (v.wavy ? 4 : 0)) / 2;
    const center = size / 2;
    const circumference = 2 * Math.PI * radius;
    const color = role(pick(v.color, "primary"));
    const track = role(pick(v.trackColor, "secondaryContainer"));
    const progress = v.determinate ? Math.max(0, Math.min(100, v.progress)) : 30;
    const gapLength = progress > 0 && progress < 100 ? thickness * 2 + 4 : 0;
    const activeLength = (progress / 100) * circumference;
    let activePath = '<circle cx="' + center + '" cy="' + center + '" r="' + radius + '" fill="none" stroke="' + color + '" stroke-width="' + thickness + '" stroke-linecap="round" stroke-dasharray="' + activeLength.toFixed(2) + " " + circumference.toFixed(2) + '" transform="rotate(-90 ' + center + " " + center + ')"/>';
    if (v.wavy) {
      const points = [];
      const end = (progress / 100) * Math.PI * 2;
      for (let a = 0; a <= end; a += 0.04) {
        const r = radius + Math.sin(a * 10) * 1.6;
        points.push((center + Math.cos(a - Math.PI / 2) * r).toFixed(2) + "," + (center + Math.sin(a - Math.PI / 2) * r).toFixed(2));
      }
      activePath = points.length > 1 ? '<path d="M' + points.join(" L") + '" fill="none" stroke="' + color + '" stroke-width="' + thickness + '" stroke-linecap="round"/>' : "";
    }
    const trackPath = progress < 100
      ? '<circle cx="' + center + '" cy="' + center + '" r="' + radius + '" fill="none" stroke="' + track + '" stroke-width="' + thickness + '" stroke-linecap="round" stroke-dasharray="' +
        Math.max(0, circumference - activeLength - gapLength * 2).toFixed(2) + " " + circumference.toFixed(2) + '" transform="rotate(' + (-90 + (progress / 100) * 360 + (gapLength / circumference) * 360) + " " + center + " " + center + ')"/>'
      : "";
    return '<svg class="ds-ring' + (v.determinate ? "" : " is-spinning") + '" width="' + size + '" height="' + size + '" viewBox="0 0 ' + size + " " + size + '" role="progressbar">' + trackPath + activePath + "</svg>";
  }

  function morphLoader(spec, v) {
    const size = pick(v.size, 48);
    const indicator = role(pick(v.indicatorColor, v.contained ? "onPrimaryContainer" : "primary"));
    const shape = '<span class="ds-morph" style="width:' + px(size * (v.contained ? 0.7 : 1)) + ";height:" + px(size * (v.contained ? 0.7 : 1)) + ";background:" + indicator + '"></span>';
    return v.contained
      ? '<span class="ds-morph-box" style="width:' + px(size) + ";height:" + px(size) + ";background:" + role(pick(v.containerColor, "primaryContainer")) + '">' + shape + "</span>"
      : shape;
  }

  function loadingOverlay(spec, v) {
    const behind = '<div class="ds-overlay-content">' + render("list-row", { headline: "Glacier hike", supportingText: "Saturday · 6.4 km", leadingContent: "icon", trailingContent: "text" }) +
      render("list-row", { headline: "Lake swim", supportingText: "Sunday · 1.2 km", leadingContent: "icon", trailingContent: "text" }) + "</div>";
    if (!v.visible) return '<div class="ds-scrim-stage">' + behind + "</div>";
    if (v.mode === "Inline") {
      return '<div class="ds-scrim-stage">' + behind + '<div class="ds-overlay-center">' + morphLoader(null, { contained: false, size: 40, indicatorColor: v.indicatorColor }) + "</div></div>";
    }
    return '<div class="ds-scrim-stage">' + behind + '<div class="ds-scrim" style="background:color-mix(in srgb, ' + role(pick(v.scrimColor, "scrim")) + " " + pick(v.scrimOpacity, 32) + '%, transparent)"></div>' +
      '<div class="ds-overlay-center">' + morphLoader(null, { contained: true, size: 56, indicatorColor: v.indicatorColor }) +
      (has(v.message) ? '<span class="ds-overlay-message" style="background:' + role("inverseSurface") + ";color:" + role("inverseOnSurface") + ";" + font("bodyLarge") + '">' + esc(v.message) + "</span>" : "") + "</div></div>";
  }

  function popupMenu(spec, v) {
    const items = spec.tokens.items.slice(0, v.itemCount);
    const rows = items.map(([label, name, shortcut], i) => {
      const last = i === items.length - 1;
      const enabled = !(last && v.lastItemEnabled === false);
      const color = enabled ? role(pick(v.textColor, "onSurface")) : disabledContent();
      return (last && v.showDivider && items.length > 1 ? '<hr class="ds-menu-divider" style="border-color:' + role("outlineVariant") + '">' : "") +
        '<div class="ds-menu-item ds-state" style="--content:' + role("onSurface") + ';color:' + color + '">' +
        (v.showLeadingIcons ? icon(name, 24, "color:" + (enabled ? role("onSurfaceVariant") : disabledContent())) : "") +
        '<span style="flex:1;' + font(pick(v.textStyle, "labelLarge")) + '">' + label + "</span>" +
        (v.showTrailingText && shortcut ? '<span style="color:' + (enabled ? role("onSurfaceVariant") : disabledContent()) + ";" + font("labelLarge") + '">' + shortcut + "</span>" : "") + "</div>";
    }).join("");
    return '<div class="ds-menu" role="menu" style="background:' + role(pick(v.containerColor, "surfaceContainer")) + ";border-radius:" + px(pick(v.cornerRadius, 4)) + ";box-shadow:" + shadow(3) + '">' + rows + "</div>";
  }

  function badgeHtml(count, container, content) {
    const color = role(pick(container, "error"));
    if (count === null || count === undefined) return '<span class="ds-badge is-dot" style="background:' + color + '"></span>';
    return '<span class="ds-badge" style="background:' + color + ";color:" + role(pick(content, "onError")) + ";" + font("labelSmall") + '">' + (count > 999 ? "999+" : count) + "</span>";
  }

  function countBadge(spec, v) {
    return '<span class="ds-badged">' + icon("notifications", 24, "color:" + role("onSurfaceVariant")) + badgeHtml(v.count, v.containerColor, v.contentColor) + "</span>";
  }

  function separator(spec, v) {
    const color = role(pick(v.color, "outlineVariant"));
    const thickness = pick(v.thickness, 1);
    if (v.orientation === "Vertical") {
      return '<div class="ds-separator-demo is-row"><span style="' + font("bodyMedium") + '">Distance</span><span style="width:' + px(thickness) + ";align-self:stretch;margin:" +
        px(pick(v.startIndent, 16)) + " 0 " + px(pick(v.endIndent, 0)) + ";background:" + color + '"></span><span style="' + font("bodyMedium") + '">Duration</span></div>';
    }
    return '<div class="ds-separator-demo"><span style="' + font("bodyMedium") + '">Morning run</span><span style="height:' + px(thickness) + ";margin:0 " + px(pick(v.endIndent, 0)) + " 0 " +
      px(pick(v.startIndent, 16)) + ";background:" + color + '"></span><span style="' + font("bodyMedium") + '">Evening swim</span></div>';
  }

  // ---------- custom: loading ----------
  /**
   * The fill shared by every shimmer block, one animation clock for the whole skeleton, after ShimmerEffect: Sweep moves
   * a band of the highlight across, Pulse fades the whole block to the highlight and back, None stays the base color.
   */
  function shimmerFill(v) {
    const base = role(pick(v.baseColor, "surfaceContainerHigh"));
    const highlight = role(pick(v.highlightColor, "surfaceBright"));
    if (v.effect === "None") return "background:" + base + ";";
    if (v.effect === "Pulse") return "background:" + base + ";--ds-pulse:" + highlight + ";animation:ds-shimmer-pulse 1400ms ease-in-out infinite;";
    const vertical = v.direction === "TopToBottom" || v.direction === "BottomToTop";
    const reverse = v.direction === "RightToLeft" || v.direction === "BottomToTop";
    const half = pick(v.highlightWidth, 40) / 2;
    const angle = (vertical ? 180 : 90) + (vertical ? -1 : 1) * pick(v.angle, 20);
    const duration = pick(v.durationMillis, 1400);
    const delay = pick(v.delayMillis, 0);
    // The delay is a longer travel off-screen: the band rests outside the component between sweeps.
    const travel = Math.round(300 * (duration + delay) / duration);
    const gradient = "linear-gradient(" + angle + "deg, " + base + " 0%, " + base + " " + (50 - half) + "%, " + highlight + " 50%, " + base + " " + (50 + half) + "%, " + base + " 100%)";
    const size = vertical ? "100% " + travel + "%" : travel + "% 100%";
    const animation = (vertical ? "ds-shimmer-y" : "ds-shimmer-x") + " " + (duration + delay) + "ms linear infinite" + (reverse ? " reverse" : "");
    return "background:" + gradient + ";background-color:" + base + ";background-size:" + size + ";animation:" + animation + ";";
  }

  const shimmerBlock = (v, width, height, radius, extra = "") =>
    '<span class="ds-shimmer" style="width:' + width + ";height:" + height + ";border-radius:" + radius + ";" + shimmerFill(v) + extra + '"></span>';

  function shimmer(spec, v) {
    const width = pick(v.width, 280);
    if (v.shape === "TextLines") {
      const lines = Array.from({ length: v.lineCount }, (_, i) =>
        shimmerBlock(v, i === v.lineCount - 1 && v.lineCount > 1 ? v.lastLineWidth + "%" : "100%", "12px", "6px")).join("");
      return '<div class="ds-shimmer-lines" style="width:' + px(width) + '" aria-busy="true">' + lines + "</div>";
    }
    const height = pick(v.height, 120);
    if (v.shape === "Circle") return shimmerBlock(v, px(Math.min(width, height)), px(Math.min(width, height)), "50%");
    return shimmerBlock(v, px(width), px(height), v.shape === "Rounded" ? px(pick(v.cornerRadius, 12)) : "0");
  }

  // ---------- custom: containment ----------
  /** A rotated band whose center sits [offset] px from the corner on both axes. Used for ribbon and triangle text. */
  function cornerBand(corner, offset, length, thickness, extra, content) {
    const vertical = corner.startsWith("Top") ? "top" : "bottom";
    const horizontal = corner.endsWith("End") ? "right" : "left";
    const rotate = corner === "TopEnd" || corner === "BottomStart" ? 45 : -45;
    return '<span class="ds-corner-band" style="' + vertical + ":" + px(offset - thickness / 2) + ";" + horizontal + ":" + px(offset - length / 2) +
      ";width:" + px(length) + ";height:" + px(thickness) + ";transform:rotate(" + rotate + "deg);" + extra + '">' + content + "</span>";
  }

  function cornerBadge(spec, v) {
    const size = pick(v.size, 72);
    const container = role(pick(v.containerColor, "error"));
    const content = role(pick(v.contentColor, "onError"));
    const label = '<span style="color:' + content + ";" + font(pick(v.textStyle, "labelMedium")) + 'font-weight:700">' + esc(v.text) + "</span>";
    const shadowCss = pick(v.elevation, 0) > 0 ? "filter:drop-shadow(0 " + px(Math.ceil(pick(v.elevation, 0) / 3)) + " " + px(pick(v.elevation, 0)) + " rgb(0 0 0 / .3));" : "";
    let badge;
    if (v.style === "Ribbon") {
      const thickness = pick(v.thickness, 24);
      const offset = size / Math.SQRT2;
      badge = cornerBand(v.corner, offset, size * 2 + thickness * 2, thickness, "background:" + container + ";" + shadowCss, label);
    } else {
      const points = { TopStart: "0 0, 100% 0, 0 100%", TopEnd: "0 0, 100% 0, 100% 100%", BottomStart: "0 0, 0 100%, 100% 100%", BottomEnd: "100% 0, 100% 100%, 0 100%" }[v.corner];
      const vertical = v.corner.startsWith("Top") ? "top:0" : "bottom:0";
      const horizontal = v.corner.endsWith("End") ? "right:0" : "left:0";
      badge = '<span class="ds-corner-wrap" style="' + vertical + ";" + horizontal + ";" + shadowCss + '"><span class="ds-corner-triangle" style="width:' + px(size) + ";height:" + px(size) +
        ";background:" + container + ";clip-path:polygon(" + points + ')"></span></span>' + cornerBand(v.corner, size * 0.3, size * 1.2, 20, "", label);
    }
    const host = v.content === "image"
      ? '<div class="ds-media" style="width:280px;border-radius:12px">' + icon("image", 40, "color:" + role("onPrimaryContainer")) + "</div>"
      : render("content-card", { style: "Elevated", media: "none", actions: "none", title: "Glacier hike", body: "6.4 km loop · 3 h. Early-bird price until Friday." });
    return '<div class="ds-corner-host">' + host + badge + "</div>";
  }

  // ---------- custom: identity ----------
  function avatarHtml(v, sizePx) {
    const radius = { Circle: "50%", Rounded: px(Math.round(sizePx * 0.28)), Square: px(Math.max(4, Math.round(sizePx * 0.1))) }[v.shape || "Circle"];
    const container = role(pick(v.containerColor, "primaryContainer"));
    const content = role(pick(v.contentColor, "onPrimaryContainer"));
    const inner = v.content === "Image"
      ? '<span class="ds-avatar-photo">' + icon("person", Math.round(sizePx * 0.7), "color:" + role("onTertiaryContainer") + ";margin-top:" + px(Math.round(sizePx * 0.25))) + "</span>"
      : v.content === "Icon" ? icon("person", Math.round(sizePx * 0.6), "color:" + content)
        : '<span style="font:500 ' + px(Math.round(sizePx * 0.4)) + "/1 var(--md-font-family);color:" + content + '">' + esc(String(v.initials || "").slice(0, 2).toUpperCase()) + "</span>";
    const borderWidth = pick(v.borderWidth, 0);
    const border = borderWidth > 0 ? "box-shadow:0 0 0 " + px(borderWidth) + " " + role(pick(v.borderColor, "surface")) + ";" : "";
    return '<span class="ds-avatar-shape" style="width:' + px(sizePx) + ";height:" + px(sizePx) + ";border-radius:" + radius + ";background:" + container + ";" + border + '">' + inner + "</span>";
  }

  function avatar(spec, v) {
    const sizePx = spec.tokens.sizes[v.size];
    const statusColor = spec.tokens.status[v.status];
    const dot = statusColor
      ? '<span class="ds-presence" style="width:' + px(Math.max(8, Math.round(sizePx * 0.28))) + ";height:" + px(Math.max(8, Math.round(sizePx * 0.28))) + ";background:" + role(statusColor) + '"></span>'
      : "";
    return '<span class="ds-avatar-wrap" role="img" aria-label="' + esc(v.content === "Initials" ? v.initials : "Account") + (statusColor ? ", " + v.status : "") + '">' + avatarHtml(v, sizePx) + dot + "</span>";
  }

  function avatarGroup(spec, v) {
    const sizePx = specById.avatar.tokens.sizes[v.size];
    const visible = Math.min(v.count, v.maxVisible);
    const overflow = v.count - visible;
    const ring = pick(v.ringWidth, 2);
    const ringColor = role(pick(v.ringColor, "surface"));
    const overlap = pick(v.overlap, 8);
    const tones = ["primaryContainer", "secondaryContainer", "tertiaryContainer"];
    const onTones = ["onPrimaryContainer", "onSecondaryContainer", "onTertiaryContainer"];
    const items = spec.tokens.initials.slice(0, visible).map((initials, i) =>
      '<span class="ds-avatar-stack-item" style="margin-left:' + (i === 0 ? "0" : px(-overlap)) + '">' +
      avatarHtml({ content: "Initials", initials, shape: "Circle", containerColor: tones[i % 3], contentColor: onTones[i % 3], borderWidth: ring, borderColor: null }, sizePx).replace(role("surface"), ringColor) + "</span>");
    if (overflow > 0) {
      items.push('<span class="ds-avatar-stack-item" style="margin-left:' + px(-overlap) + '">' +
        '<span class="ds-avatar-shape" style="width:' + px(sizePx) + ";height:" + px(sizePx) + ";border-radius:50%;background:" + role(pick(v.overflowContainerColor, "surfaceContainerHighest")) +
        ";box-shadow:0 0 0 " + px(ring) + " " + ringColor + ";color:" + role("onSurfaceVariant") + ";font:500 " + px(Math.round(sizePx * 0.34)) + '/1 var(--md-font-family)">+' + overflow + "</span></span>");
    }
    return '<span class="ds-avatar-stack" role="group" aria-label="' + v.count + ' people">' + items.join("") + "</span>";
  }

  // ---------- custom: status ----------
  function toneColors(tones, tone, styleName) {
    const t = tones[tone];
    if (styleName === "Filled") return { container: t.color, content: t.on, accent: t.on };
    if (styleName === "Outlined") return { container: null, content: tone === "Neutral" ? "onSurfaceVariant" : t.accent, accent: t.accent };
    return { container: t.container, content: t.onContainer, accent: tone === "Neutral" ? "onSurfaceVariant" : t.accent };
  }

  function statusTag(spec, v) {
    const size = spec.tokens.sizes[v.size];
    const colors = toneColors(spec.tokens.tones, v.tone, v.style);
    const container = pick(v.containerColor, colors.container);
    const content = pick(v.contentColor, colors.content);
    const borderWidth = pick(v.borderWidth, v.style === "Outlined" ? 1 : 0);
    const leading = v.leading === "Dot"
      ? '<span class="ds-tag-dot" style="background:' + role(colors.accent) + '"></span>'
      : v.leading === "Icon" ? icon(v.icon || spec.tokens.tones[v.tone].icon, size.icon, "color:" + role(colors.accent)) : "";
    return '<span class="ds-tag" style="height:' + px(size.height) + ";padding:0 " + px(size.padding) + ";border-radius:" + px(pick(v.cornerRadius, 6)) + ";background:" + role(container) +
      ";color:" + role(content) + ";border:" + (borderWidth > 0 ? px(borderWidth) + " solid " + role(pick(v.borderColor, v.tone === "Neutral" ? "outline" : colors.accent)) : "0") + ";" +
      font(pick(v.textStyle, size.textStyle)) + '">' + leading + esc(v.text) + "</span>";
  }

  function inlineBanner(spec, v) {
    const tones = spec.tokens.tones;
    const colors = toneColors(tones, v.tone, v.style === "Tonal" ? "Tonal" : v.style === "Filled" ? "Filled" : "Outlined");
    const container = pick(v.containerColor, v.style === "Outlined" ? "surface" : colors.container);
    const content = pick(v.contentColor, v.style === "Outlined" ? "onSurface" : colors.content);
    const borderWidth = pick(v.borderWidth, v.style === "Outlined" ? 1 : 0);
    const actionColor = v.style === "Filled" ? colors.content : colors.accent;
    const actions = [v.secondaryActionLabel, v.primaryActionLabel].filter(has)
      .map((label) => render("box-button", { leadingIcon: null, text: label, style: "Text", size: "Small", contentColor: actionColor })).join("");
    return '<div class="ds-banner" role="status" style="background:' + role(container) + ";color:" + role(content) + ";border-radius:" + px(pick(v.cornerRadius, 12)) +
      ";border:" + (borderWidth > 0 ? px(borderWidth) + " solid " + role(pick(v.borderColor, v.tone === "Neutral" ? "outline" : colors.accent)) : "0") + '">' +
      '<div class="ds-banner-main">' + icon(v.icon, 24, "color:" + role(colors.accent)) +
      '<div class="ds-banner-text">' + (has(v.title) ? '<strong style="' + font("titleSmall") + '">' + esc(v.title) + "</strong>" : "") +
      '<span style="' + font(pick(v.textStyle, "bodyMedium")) + '">' + esc(v.message) + "</span></div>" +
      (v.dismissible ? icon("close", 20, "opacity:.8") : "") + "</div>" +
      (actions ? '<div class="ds-actions" style="margin-top:0">' + actions + "</div>" : "") + "</div>";
  }

  function emptyState(spec, v) {
    const sizePx = pick(v.illustrationSize, 96);
    const compact = v.layout === "Compact";
    const illustration = has(v.icon)
      ? '<span class="ds-empty-art" style="width:' + px(compact ? Math.min(sizePx, 64) : sizePx) + ";height:" + px(compact ? Math.min(sizePx, 64) : sizePx) + ";background:" + role(pick(v.illustrationContainerColor, "secondaryContainer")) + '">' +
        icon(v.icon, Math.round((compact ? Math.min(sizePx, 64) : sizePx) * 0.45), "color:" + role(pick(v.illustrationColor, "onSecondaryContainer"))) + "</span>"
      : "";
    const buttons = (has(v.primaryActionLabel) ? render("pill-button", { leadingIcon: null, text: v.primaryActionLabel, style: "Filled", size: "Small" }) : "") +
      (has(v.secondaryActionLabel) ? render("pill-button", { leadingIcon: null, text: v.secondaryActionLabel, style: "Text", size: "Small" }) : "");
    return '<div class="ds-empty' + (compact ? " is-compact" : "") + '">' + illustration + '<div class="ds-empty-text">' +
      '<h3 style="margin:0;color:' + role(pick(v.titleColor, "onSurface")) + ";" + font(pick(v.titleStyle, compact ? "titleMedium" : "titleLarge")) + '">' + esc(v.title) + "</h3>" +
      (has(v.body) ? '<p style="margin:0;color:' + role("onSurfaceVariant") + ";" + font("bodyMedium") + '">' + esc(v.body) + "</p>" : "") +
      (buttons ? '<div class="ds-empty-actions">' + buttons + "</div>" : "") + "</div></div>";
  }

  function pullToRefresh(spec, v) {
    const rows = ["Starship clears its 12th flight", "Artemis crew names its capsule", "A new moon for Neptune"]
      .map((t) => render("list-row", { headline: t, supportingText: "SpaceNews · 3 Dec 2026" })).join("");
    const indicator = v.isRefreshing
      ? '<div style="display:flex;justify-content:center;padding:8px 0"><span style="display:inline-flex;padding:8px;border-radius:50%;background:' + role(pick(v.containerColor, "surfaceContainerHigh")) + ';box-shadow:0 1px 3px rgba(0,0,0,.25)">' +
        render("progress-ring", { determinate: false, size: 24, thickness: 3, color: pick(v.indicatorColor, "primary") }) + "</span></div>"
      : "";
    return '<div style="width:320px;border:1px solid ' + role("outlineVariant") + ';border-radius:12px;overflow:hidden;background:' + role("surface") + '">' + indicator + rows + "</div>";
  }

  function sectionHeader(spec, v) {
    return '<div class="ds-section-header" style="padding:12px ' + px(pick(v.contentPadding, 16)) + ";" + (v.showDivider ? "border-bottom:1px solid " + role("outlineVariant") + ";" : "") + '">' +
      icon(v.leadingIcon, 24, "color:" + role("onSurfaceVariant")) + '<div class="ds-list-text">' +
      (has(v.overline) ? '<span style="color:' + role("onSurfaceVariant") + ";" + font("labelSmall") + '">' + esc(v.overline) + "</span>" : "") +
      '<span style="color:' + role(pick(v.titleColor, "onSurface")) + ";" + font(pick(v.textStyle, "titleMedium")) + '">' + esc(v.title) + "</span></div>" +
      (has(v.actionLabel) ? '<span class="ds-bar-action" style="color:' + role(pick(v.actionColor, "primary")) + ";" + font("labelLarge") + '">' + esc(v.actionLabel) + "</span>" : "") + "</div>";
  }

  // ---------- custom: input ----------
  function quantityStepper(spec, v) {
    const size = spec.tokens.sizes[v.size];
    const enabled = v.enabled !== false;
    const value = Math.max(v.min, Math.min(v.max, v.value));
    const radius = v.shape === "Pill" ? px(size.height / 2) : px(Math.round(size.height * 0.25));
    const styles = { Outlined: [null, "onSurface", 1], Tonal: ["secondaryContainer", "onSecondaryContainer", 0], Filled: ["primary", "onPrimary", 0] }[v.style];
    const container = pick(v.containerColor, styles[0]);
    const content = pick(v.contentColor, styles[1]);
    const borderWidth = pick(v.borderWidth, styles[2]);
    const control = (name, disabled, label) => '<span class="ds-stepper-button ds-state" role="button" aria-label="' + label + '"' + (disabled ? ' aria-disabled="true"' : "") +
      ' style="width:' + px(size.height) + ";height:" + px(size.height) + ";--content:" + role(content) + ";" + (disabled ? "opacity:.38;" : "") + '">' + icon(name, size.icon) + "</span>";
    return '<span class="ds-stepper" style="height:' + px(size.height) + ";border-radius:" + radius + ";background:" + (enabled ? role(container) : disabledContainer(container)) +
      ";color:" + (enabled ? role(content) : disabledContent()) + ";border:" + (borderWidth > 0 ? px(borderWidth) + " solid " + role(pick(v.borderColor, "outlineVariant")) : "0") + '">' +
      control("remove", !enabled || value <= v.min, "Decrease by " + v.step) +
      '<span class="ds-stepper-value" style="min-width:' + px(size.width) + ";" + font(pick(v.textStyle, size.text)) + '">' + value + "</span>" +
      control("add", !enabled || value >= v.max, "Increase by " + v.step) + "</span>";
  }

  function ratingBar(spec, v) {
    const enabled = v.enabled !== false;
    const raw = v.value / 10;
    const value = v.allowHalf ? Math.round(raw * 2) / 2 : Math.round(raw);
    const glyph = { Star: "star", Heart: "favorite", Circle: "circle" }[v.icon];
    const size = pick(v.iconSize, 24);
    const active = enabled ? role(pick(v.activeColor, "primary")) : disabledContent();
    const inactive = enabled ? role(pick(v.inactiveColor, "outlineVariant")) : alpha("onSurface", 0.12);
    const items = Array.from({ length: v.max }, (_, i) => {
      const fill = Math.max(0, Math.min(1, value - i));
      return '<span class="ds-rating-item" style="width:' + px(size) + ";height:" + px(size) + '">' + icon(glyph, size, "color:" + inactive + ";font-variation-settings:'FILL' 1") +
        (fill > 0 ? '<span class="ds-rating-fill" style="width:' + fill * 100 + '%">' + icon(glyph, size, "color:" + active + ";font-variation-settings:'FILL' 1") + "</span>" : "") + "</span>";
    }).join("");
    return '<span class="ds-rating" role="' + (v.readOnly ? "img" : "slider") + '" aria-label="' + value + " of " + v.max + '" style="gap:' + px(pick(v.spacing, 4)) + '">' + items +
      (v.showValue ? '<span style="margin-left:8px;color:' + (enabled ? role("onSurfaceVariant") : disabledContent()) + ";" + font("labelLarge") + '">' + value.toFixed(1) + "</span>" : "") + "</span>";
  }

  function stepIndicator(spec, v) {
    const t = spec.tokens;
    const count = v.stepCount;
    const current = Math.min(v.currentStep, count - 1);
    const vertical = v.orientation === "Vertical";
    const marker = pick(v.markerSize, 28);
    const line = pick(v.connectorThickness, 2);
    const completed = role(pick(v.completedColor, "primary"));
    const activeColor = role(pick(v.activeColor, "primary"));
    const inactive = role(pick(v.inactiveColor, "outlineVariant"));
    const steps = Array.from({ length: count }, (_, i) => {
      const done = i < current;
      const isActive = i === current;
      const color = done ? completed : isActive ? activeColor : inactive;
      const dotOnly = v.style === "Dots";
      const markerSize = dotOnly ? Math.max(8, Math.round(marker * 0.4)) : marker;
      const inner = dotOnly ? "" : done ? icon("check", Math.round(marker * 0.6), "color:" + role("onPrimary")) :
        v.style === "Icons" ? icon(t.icons[i], Math.round(marker * 0.6), "color:" + (isActive ? role("onPrimary") : role("onSurfaceVariant"))) :
          '<span style="color:' + (isActive ? role("onPrimary") : role("onSurfaceVariant")) + ";font:500 " + px(Math.round(marker * 0.45)) + '/1 var(--md-font-family)">' + (i + 1) + "</span>";
      const filled = done || isActive;
      const markerHtml = '<span class="ds-step-marker" style="width:' + px(markerSize) + ";height:" + px(markerSize) + ";background:" + (filled ? color : "transparent") +
        ";border:" + (filled ? "0" : "2px solid " + color) + '">' + inner + "</span>";
      const connector = i < count - 1
        ? '<span class="ds-step-line" style="background:' + (i < current ? completed : inactive) + ";" + (vertical ? "width:" + px(line) + ";min-height:24px" : "height:" + px(line)) + '"></span>'
        : "";
      const label = v.showLabels ? '<span class="ds-step-label" style="color:' + (isActive ? role("onSurface") : role("onSurfaceVariant")) + ";" + font(isActive ? "labelLarge" : "labelMedium") + '">' + t.labels[i] + "</span>" : "";
      return '<li class="ds-step" aria-current="' + (isActive ? "step" : "false") + '"><span class="ds-step-head">' + markerHtml + connector + "</span>" + label + "</li>";
    }).join("");
    return '<ol class="ds-steps' + (vertical ? " is-vertical" : "") + '" style="--marker:' + px(marker) + '">' + steps + "</ol>";
  }

  function codeInput(spec, v, state) {
    const enabled = v.enabled !== false;
    const error = v.isError === true;
    const chars = String(v.value || "").slice(0, v.length).split("");
    const focusIndex = state === "Focused" ? Math.min(chars.length, v.length - 1) : -1;
    const cell = pick(v.cellSize, 48);
    const radius = pick(v.cornerRadius, 8);
    const accent = error ? role("error") : role(pick(v.focusedColor, "primary"));
    const cells = Array.from({ length: v.length }, (_, i) => {
      const focused = i === focusIndex;
      const lineColor = !enabled ? alpha("onSurface", 0.38) : error ? role("error") : focused ? accent : role(v.style === "Box" ? "outline" : "onSurfaceVariant");
      const width = focused || error ? 2 : 1;
      const frame = v.style === "Box"
        ? "border:" + px(width) + " solid " + lineColor + ";border-radius:" + px(radius) + ";background:" + role(pick(v.containerColor, null))
        : v.style === "Underline"
          ? "border-bottom:" + px(width) + " solid " + lineColor + ";background:" + role(pick(v.containerColor, null))
          : "border-bottom:" + px(width) + " solid " + lineColor + ";border-radius:" + px(radius) + " " + px(radius) + " 0 0;background:" + role(pick(v.containerColor, "surfaceContainerHighest"));
      const char = chars[i] !== undefined ? (v.masked ? "•" : esc(chars[i])) : focused ? '<span class="ds-caret" style="background:' + accent + '"></span>' : "";
      return '<span class="ds-code-cell" style="width:' + px(cell) + ";height:" + px(Math.round(cell * 1.15)) + ";" + frame + ";color:" + (enabled ? role(pick(v.textColor, "onSurface")) : disabledContent()) + ";" +
        font(pick(v.textStyle, "headlineSmall")) + '">' + char + "</span>";
    }).join("");
    return '<span class="ds-code" role="group" aria-label="Code, ' + v.length + ' digits" style="gap:' + px(pick(v.spacing, 8)) + '">' + cells + "</span>";
  }

  function searchField(spec, v, state) {
    const enabled = v.enabled !== false;
    const focused = state === "Focused";
    const outlined = v.style === "Outlined";
    const container = pick(v.containerColor, outlined ? null : "surfaceContainerHigh");
    const content = enabled ? role(pick(v.contentColor, "onSurface")) : disabledContent();
    const muted = enabled ? role("onSurfaceVariant") : disabledContent();
    const borderWidth = pick(v.borderWidth, outlined ? 1 : 0);
    const borderColor = focused ? role("primary") : role(pick(v.borderColor, "outline"));
    const trailing = {
      None: "",
      Clear: has(v.query) ? icon("close", 24, "color:" + muted) : "",
      Avatar: avatarHtml({ content: "Initials", initials: "AL", shape: "Circle" }, 30),
      Mic: icon("mic", 24, "color:" + muted),
    }[v.trailing];
    return '<label class="ds-search' + stateClass(state) + '" style="height:' + px(pick(v.height, 56)) + ";border-radius:" + px(pick(v.cornerRadius, 28)) + ";background:" + (enabled ? role(container) : alpha("onSurface", 0.04)) +
      ";border:" + (borderWidth > 0 || focused ? px(focused ? 2 : borderWidth) + " solid " + borderColor : "0") + '">' + icon(v.leadingIcon, 24, "color:" + muted) +
      '<input class="ds-input-control" type="search" value="' + esc(v.query) + '" placeholder="' + esc(v.placeholder) + '"' + (enabled ? "" : " disabled") + ' style="color:' + content + ";" + font(pick(v.textStyle, "bodyLarge")) + '">' +
      trailing + "</label>";
  }

  // ---------- MoneyFormat: money is a Long of minor units, formatted with integer math only ----------
  const SEPARATORS = { Comma: ",", Period: ".", Space: " ", Apostrophe: "’", None: "" };
  const orDefault = (value, fallback) => (has(value) && value !== "Default" ? value : fallback);

  /** The effective format for [v] (currency preset + overrides). Same rules as MoneyFormat in Kotlin. */
  function moneyConfig(v) {
    const preset = specRoot.currencies[v.currency || "USD"];
    const group = SEPARATORS[orDefault(v.groupingSeparator, preset.groupingSeparator)];
    const decimal = SEPARATORS[orDefault(v.decimalSeparator, preset.decimalSeparator)];
    return {
      digits: has(v.fractionDigits) ? v.fractionDigits : preset.fractionDigits,
      symbol: v.display === "Code" ? v.currency : v.display === "None" ? "" : preset.symbol,
      position: orDefault(v.symbolPosition, preset.symbolPosition),
      spacing: v.display === "Code" ? true : has(v.symbolSpacing) ? v.symbolSpacing : preset.symbolSpacing,
      // "1,463,64" can't be read back: with both separators the same, the digits aren't grouped ("1463,64").
      group: group === decimal ? "" : group,
      decimal: decimal,
      indian: orDefault(v.grouping, preset.grouping) === "Indian",
      parentheses: v.negativeStyle === "Parentheses",
    };
  }

  function groupDigits(integer, separator, indian) {
    if (!separator) return integer;
    if (!indian) return integer.replace(/\B(?=(\d{3})+(?!\d))/g, separator);
    const last = integer.slice(-3);
    const rest = integer.slice(0, -3);
    return rest ? rest.replace(/\B(?=(\d{2})+(?!\d))/g, separator) + separator + last : last;
  }

  /** The number part of [amount] (minor units): grouped integer + decimals, and whether it's negative. */
  function moneyNumber(amount, config) {
    let n = BigInt(Math.trunc(Number(amount) || 0));
    const negative = n < 0n;
    if (negative) n = -n;
    const digits = n.toString().padStart(config.digits + 1, "0");
    const integer = digits.slice(0, digits.length - config.digits);
    const fraction = config.digits ? digits.slice(-config.digits) : "";
    return { negative, number: groupDigits(integer, config.group, config.indian) + (config.digits ? config.decimal + fraction : "") };
  }

  const wrapNegative = (text, negative, config) => (!negative ? text : config.parentheses ? "(" + text + ")" : "-" + text);

  /** The full money text, symbol included: "Rp 1.250.000", "$1,234.56", "1.234,56 €", "₹1,23,456.78". */
  function formatMoney(amount, config) {
    const { negative, number } = moneyNumber(amount, config);
    const space = config.spacing && config.symbol ? " " : "";
    const body = !config.symbol ? number : config.position === "Suffix" ? number + space + config.symbol : config.symbol + space + number;
    return wrapNegative(body, negative, config);
  }

  /**
   * Turns what the person typed into minor units, and the text to show while editing. Natural: they type the amount
   * (a decimal separator starts the decimals). Cents: every digit shifts in from the right, like a card terminal.
   */
  function parseMoneyInput(text, config, mode, allowNegative) {
    const negative = allowNegative && /[-(]/.test(text);
    const scale = 10n ** BigInt(config.digits);
    let amount;
    let display;
    if (mode === "Cents") {
      amount = BigInt(text.replace(/\D/g, "").replace(/^0+(?=\d)/, "") || "0");
      display = moneyNumber(Number(amount), config).number;
    } else {
      let integer = "";
      let fraction = null;
      for (const ch of text) {
        if (/\d/.test(ch)) {
          if (fraction === null) integer += ch;
          else if (fraction.length < config.digits) fraction += ch;
        } else if (config.digits > 0 && fraction === null && (ch === config.decimal || (config.decimal !== "." && ch === "." && config.group !== "."))) {
          fraction = "";
        }
      }
      integer = integer.replace(/^0+(?=\d)/, "") || "0";
      amount = BigInt(integer) * scale + BigInt(((fraction || "") + "0".repeat(config.digits)).slice(0, config.digits) || "0");
      display = groupDigits(integer, config.group, config.indian) + (fraction !== null ? config.decimal + fraction : "");
    }
    const signed = negative ? -amount : amount;
    return { amount: Number(signed), display: wrapNegative(display, negative && amount > 0n, config) };
  }

  /** Masks a national number: "81234567890" + "###-####-####" -> "812-3456-7890". Extra digits are appended. */
  function formatPhone(digits, mask) {
    let out = "";
    let i = 0;
    for (const ch of mask) {
      if (i >= digits.length) break;
      out += ch === "#" ? digits[i++] : ch;
    }
    return out + digits.slice(i);
  }

  /** Rough size like a file manager shows it: 2.3 MB. */
  function formatBytes(bytes) {
    const units = ["B", "KB", "MB", "GB"];
    let value = bytes;
    let unit = 0;
    while (value >= 1024 && unit < units.length - 1) { value /= 1024; unit++; }
    return (unit === 0 ? value : value.toFixed(value < 10 ? 1 : 0)) + " " + units[unit];
  }

  // ---------- custom round 3: inputs ----------
  function fieldFrame(v, state, extraError, options = {}) {
    const outlined = v.style === "Outlined";
    const enabled = v.enabled !== false;
    const focused = state === "Focused";
    const error = v.isError === true || !!extraError;
    const accent = error ? "error" : pick(v.focusedIndicatorColor, "primary");
    const lineColor = !enabled ? alpha("onSurface", 0.38) : error || focused ? role(accent) : role(outlined ? "outline" : "onSurfaceVariant");
    const lineWidth = focused || error ? 2 : 1;
    const radius = pick(v.cornerRadius, 4);
    const container = outlined ? null : pick(v.containerColor, "surfaceContainerHighest");
    return {
      enabled, error, outlined,
      frame: outlined
        ? "border:" + px(lineWidth) + " solid " + lineColor + ";border-radius:" + px(radius) + ";background:" + role(pick(v.containerColor, null))
        : "border-bottom:" + px(lineWidth) + " solid " + lineColor + ";border-radius:" + px(radius) + " " + px(radius) + " 0 0;background:" + (enabled ? role(container) : alpha("onSurface", 0.04)),
      labelColor: !enabled ? disabledContent() : error ? role("error") : focused ? role(accent) : role("onSurfaceVariant"),
      textColor: enabled ? role(pick(v.textColor, "onSurface")) : disabledContent(),
      muted: enabled ? role("onSurfaceVariant") : disabledContent(),
      supportColor: error ? role("error") : enabled ? role("onSurfaceVariant") : disabledContent(),
      ...options,
    };
  }

  function fieldShell(f, label, leading, control, trailing, supporting, attributes = "") {
    return '<div class="ds-input' + (f.outlined ? " is-outlined" : "") + '"' + attributes + ">" +
      '<label class="ds-input-frame" style="' + f.frame + '">' + leading +
      '<span class="ds-input-body">' + (has(label) ? '<span class="ds-input-label" style="color:' + f.labelColor + ";" + font("bodySmall") + (f.outlined ? "background:var(--md-surface);" : "") + '">' + esc(label) + "</span>" : "") +
      '<span class="ds-input-row">' + control + "</span></span>" + trailing + "</label>" +
      (has(supporting) ? '<div class="ds-input-support" style="color:' + f.supportColor + ";" + font("bodySmall") + '"><span data-support>' + esc(supporting) + "</span></div>" : "") + "</div>";
  }

  function currencyField(spec, v, state) {
    const config = moneyConfig(v);
    const clash = config.digits > 0 && config.group && config.group === config.decimal;
    const negativeBlocked = v.amount < 0 && !v.allowNegative;
    const amount = negativeBlocked ? -v.amount : v.amount;
    const overMax = has(v.maxAmount) && Math.abs(amount) > v.maxAmount;
    const problem = clash ? "Decimal and grouping separators must differ" : overMax ? "Max " + formatMoney(v.maxAmount, config) : null;
    const f = fieldFrame(v, state, problem);
    const { negative, number } = moneyNumber(amount, config);
    const symbol = config.symbol ? '<span class="ds-money-symbol" style="color:' + (f.enabled ? role(pick(v.symbolColor, "onSurfaceVariant")) : disabledContent()) + ";" + font(pick(v.textStyle, "bodyLarge")) + '">' + esc(config.symbol) + "</span>" : "";
    const gap = config.spacing && config.symbol ? "6px" : "2px";
    const input = '<input class="ds-input-control" inputmode="' + (config.digits > 0 && v.inputMode !== "Cents" ? "decimal" : "numeric") + '" value="' + esc(wrapNegative(number, negative, config)) + '"' + (f.enabled ? "" : " disabled") +
      ' data-money-input style="color:' + f.textColor + ";text-align:" + (v.textAlign === "End" ? "right" : "left") + ";" + font(pick(v.textStyle, "bodyLarge")) + 'font-variant-numeric:tabular-nums">';
    const control = '<span class="ds-money" style="gap:' + gap + '">' + (config.position === "Prefix" ? symbol + input : input + symbol) + "</span>";
    const picker = v.showCurrencyPicker
      ? '<span class="ds-currency-chip" style="background:' + role("secondaryContainer") + ";color:" + role("onSecondaryContainer") + ";" + font("labelLarge") + '">' + esc(v.currency) + icon("arrow_drop_down", 18) + "</span>"
      : "";
    return fieldShell(f, v.label, "", control, picker, problem || v.supportingText, ' data-currency-field');
  }

  function phoneField(spec, v, state) {
    const country = specRoot.countries[v.country];
    const digits = String(v.number || "").replace(/\D/g, "");
    const needed = (country.mask.match(/#/g) || []).length;
    const short = v.validateLength && digits.length < needed;
    const f = fieldFrame(v, state, short ? "x" : null);
    const chip = '<span class="ds-phone-chip" style="background:' + role(pick(v.chipColor, "surfaceContainerHigh")) + ";color:" + f.textColor + ";" + font("labelLarge") + '">' +
      (v.showFlag ? '<span class="ds-flag" aria-hidden="true">' + country.flag + "</span>" : "") + (v.showDialCode ? esc(country.dialCode) : esc(v.country)) + icon("arrow_drop_down", 18) + "</span>";
    const input = '<input class="ds-input-control" type="tel" inputmode="tel" value="' + esc(formatPhone(digits, country.mask)) + '" placeholder="' + esc(country.mask.replace(/#/g, "0")) + '"' + (f.enabled ? "" : " disabled") +
      ' data-phone-input style="color:' + f.textColor + ";" + font(pick(v.textStyle, "bodyLarge")) + 'font-variant-numeric:tabular-nums">';
    // A failed length check replaces the helper text, like InputField errors.
    const supporting = short ? "Enter " + needed + " digits for " + country.name : v.supportingText;
    return fieldShell(f, v.label, chip, input, "", supporting, ' data-phone-field');
  }

  function passwordScore(password, minLength) {
    const rules = [
      ["At least " + minLength + " characters", password.length >= minLength],
      ["Upper and lower case", /[a-z]/.test(password) && /[A-Z]/.test(password)],
      ["A number", /\d/.test(password)],
      ["A symbol", /[^A-Za-z0-9]/.test(password)],
    ];
    const met = rules.filter(([, ok]) => ok).length + (password.length >= minLength + 4 ? 1 : 0);
    return { rules, ratio: password ? met / 5 : 0 };
  }

  function passwordStrengthMeter(spec, v) {
    const { rules, ratio } = passwordScore(String(v.password || ""), v.minLength);
    // One segment as soon as something is typed: a weak password isn't an empty one.
    const filled = v.password ? Math.max(1, Math.round(ratio * v.segments)) : 0;
    const level = ratio < 0.4 ? ["Weak", pick(v.weakColor, "error")] : ratio < 0.8 ? ["Fair", pick(v.mediumColor, "warning")] : ["Strong", pick(v.strongColor, "success")];
    const bars = Array.from({ length: v.segments }, (_, i) =>
      '<span style="flex:1;height:' + px(pick(v.segmentHeight, 4)) + ";border-radius:999px;background:" + (i < filled ? role(level[1]) : role(pick(v.trackColor, "surfaceContainerHighest"))) + '"></span>').join("");
    return '<div class="ds-strength"><div class="ds-strength-bars" style="gap:' + px(pick(v.segmentGap, 4)) + '">' + bars + "</div>" +
      (v.showLabel ? '<span style="color:' + role(v.password ? level[1] : "onSurfaceVariant") + ";" + font("labelMedium") + '">' + (v.password ? level[0] : "Enter a password") + "</span>" : "") +
      (v.showChecklist ? '<ul class="ds-strength-rules">' + rules.map(([label, ok]) => '<li style="color:' + role(ok ? "onSurface" : "onSurfaceVariant") + ";" + font("bodySmall") + '">' +
        icon(ok ? "check_circle" : "radio_button_unchecked", 16, "color:" + role(ok ? pick(v.strongColor, "success") : "outline")) + label + "</li>").join("") + "</ul>" : "") + "</div>";
  }

  // ---------- custom round 3: selection ----------
  function calendarDays(spec, v) {
    const start = v.firstDayOfWeek === "Sunday" ? spec.tokens.mondayStart - 1 : spec.tokens.mondayStart;
    return Array.from({ length: 7 }, (_, i) => start + i);
  }

  function calendarStrip(spec, v) {
    const days = calendarDays(spec, v);
    const labels = spec.tokens.weekdays[v.firstDayOfWeek];
    const size = pick(v.cellSize, 48);
    const radius = { Circle: "50%", Rounded: px(Math.round(size * 0.3)), Pill: px(size) }[v.cellShape];
    const cells = days.map((day, i) => {
      const selected = i === v.selectedIndex;
      const today = i === v.todayIndex;
      const event = v.showEvents && spec.tokens.events.includes(i);
      const content = selected ? role(pick(v.selectedContentColor, "onPrimary")) : today ? role(pick(v.todayColor, "primary")) : role("onSurface");
      return '<button type="button" class="ds-day ds-state" aria-pressed="' + selected + '" style="--content:' + content + ";color:" + content + ";width:" + px(size) + ";min-height:" + px(v.cellShape === "Pill" ? Math.round(size * 1.6) : size) +
        ";border-radius:" + radius + ";background:" + (selected ? role(pick(v.selectedContainerColor, "primary")) : "transparent") + ";border:" + (today && !selected ? "1px solid " + role(pick(v.todayColor, "primary")) : "1px solid transparent") + '">' +
        (v.showWeekdayLabels ? '<span style="opacity:.8;' + font("labelSmall") + '">' + labels[i] + "</span>" : "") +
        '<span style="' + font("titleMedium") + '">' + day + "</span>" +
        (event ? '<span class="ds-day-dot" style="background:' + (selected ? content : role(pick(v.eventColor, "tertiary"))) + '"></span>' : '<span class="ds-day-dot"></span>') + "</button>";
    }).join("");
    return '<div class="ds-calendar">' + (v.showMonthHeader ? '<div class="ds-calendar-head" style="' + font("titleSmall") + '">' + spec.tokens.month + icon("chevron_left", 24, "margin-left:auto;color:" + role("onSurfaceVariant")) + icon("chevron_right", 24, "color:" + role("onSurfaceVariant")) + "</div>" : "") +
      '<div class="ds-calendar-row">' + cells + "</div></div>";
  }

  function colorSwatchPicker(spec, v) {
    const roles = spec.tokens.roles.slice(0, v.swatchCount);
    const size = pick(v.swatchSize, 36);
    const radius = { Circle: "50%", Rounded: px(Math.round(size * 0.3)), Square: "4px" }[v.shape];
    const selected = Math.min(v.selectedIndex, roles.length - 1);
    const swatches = roles.map((roleName, i) => {
      const isSelected = i === selected;
      const ring = isSelected && v.selectionStyle === "Ring" ? "box-shadow:0 0 0 2px var(--md-surface), 0 0 0 4px " + role(pick(v.ringColor, "onSurface")) + ";" : "";
      return '<button type="button" class="ds-swatch" aria-pressed="' + isSelected + '" aria-label="' + roleName + '" style="width:' + px(size) + ";height:" + px(size) + ";border-radius:" + radius + ";background:" + role(roleName) + ";" + ring + '">' +
        (isSelected && v.selectionStyle === "Check" ? icon("check", Math.round(size * 0.55), "color:var(--md-surface);font-variation-settings:'wght' 700") : "") + "</button>";
    }).join("");
    const layout = v.columns > 0 ? "display:grid;grid-template-columns:repeat(" + v.columns + "," + px(size) + ");" : "display:flex;flex-wrap:wrap;";
    return '<div class="ds-swatches" role="radiogroup" style="' + layout + "gap:" + px(pick(v.spacing, 12)) + '">' + swatches + "</div>";
  }

  // ---------- custom round 3: containment ----------
  function expandableSection(spec, v, state) {
    const style = { Plain: ["surface", 0, 0], Card: ["surfaceContainerLow", 1, 0], Outlined: ["surface", 0, 1] }[v.style];
    const radius = v.style === "Plain" ? 0 : pick(v.cornerRadius, 16);
    const chevron = icon("expand_more", 24, "color:" + role("onSurfaceVariant") + ";transition:transform var(--md-motion-default);transform:rotate(" + (v.expanded ? 180 : 0) + "deg)");
    const header = '<div class="ds-expand-head ds-state' + stateClass(state) + '" role="button" aria-expanded="' + !!v.expanded + '" style="--content:' + role("onSurface") + ";padding:12px " + px(pick(v.contentPadding, 16)) + '">' +
      (v.chevronPosition === "Start" ? chevron : "") + icon(v.leadingIcon, 24, "color:" + role("onSurfaceVariant")) +
      '<div class="ds-list-text"><span style="color:' + role(pick(v.headerColor, "onSurface")) + ";" + font(pick(v.titleStyle, "titleMedium")) + '">' + esc(v.title) + "</span>" +
      (has(v.subtitle) ? '<span style="color:' + role("onSurfaceVariant") + ";" + font("bodyMedium") + '">' + esc(v.subtitle) + "</span>" : "") + "</div>" +
      (v.chevronPosition === "End" ? chevron : "") + "</div>";
    const body = v.content === "list"
      ? render("list-row", { headline: "Full refund", supportingText: "Until 48 h before", leadingContent: "icon", trailingContent: "none" }) + render("list-row", { headline: "50% refund", supportingText: "Until 24 h before", leadingContent: "icon", trailingContent: "none" })
      : '<p style="margin:0;color:' + role("onSurfaceVariant") + ";" + font("bodyMedium") + '">Cancel up to 48 hours before the start for a full refund. After that, 50% is refunded.</p>';
    return '<section class="ds-expand" style="background:' + role(pick(v.containerColor, style[0])) + ";border-radius:" + px(radius) + ";box-shadow:" + shadow(style[1]) + ";border:" + (style[2] ? "1px solid " + role("outlineVariant") : "0") +
      ";" + (v.showDivider ? "border-bottom:1px solid " + role("outlineVariant") + ";" : "") + '">' + header +
      (v.expanded ? '<div class="ds-expand-body" style="padding:0 ' + px(pick(v.contentPadding, 16)) + " " + px(pick(v.contentPadding, 16)) + '">' + body + "</div>" : "") + "</section>";
  }

  function swipeRevealRow(spec, v) {
    const actions = spec.tokens.actions.slice(0, v.actionCount);
    const width = pick(v.actionWidth, 80);
    const full = v.progress >= v.fullSwipeThreshold;
    const end = v.side === "End";
    const radius = pick(v.cornerRadius, 0);
    const offset = "calc(" + (end ? "-" : "") + v.progress + "%)";
    const buttons = (full ? actions.slice(0, 1) : actions).map(([label, name, container, content]) =>
      '<span class="ds-swipe-action" style="' + (full ? "flex:1;" : "width:" + px(width) + ";") + "background:" + role(container) + ";color:" + role(content) + ";" + font("labelMedium") + '">' + icon(name, 24) + label + "</span>").join("");
    return '<div class="ds-swipe" style="border-radius:' + px(radius) + '"><div class="ds-swipe-actions" style="justify-content:' + (end ? "flex-end" : "flex-start") + ";" + (end ? "" : "flex-direction:row-reverse;") + '">' + buttons + "</div>" +
      '<div class="ds-swipe-content" style="transform:translateX(' + offset + ");border-radius:" + px(radius) + '">' +
      render("list-row", { headline: "Flight to Lisbon", supportingText: "Booking LX-2026 · 14 June", leadingContent: "icon", trailingContent: "text" }).replace("directions_run", "flight_takeoff") + "</div></div>";
  }

  function timeline(spec, v) {
    const events = spec.tokens.events.slice(0, v.eventCount);
    const current = Math.min(v.currentIndex, events.length - 1);
    const size = pick(v.markerSize, 24);
    const items = events.map(([title, time, description, iconName], i) => {
      const done = i < current;
      const isCurrent = i === current;
      const color = done ? role(pick(v.completedColor, "primary")) : isCurrent ? role(pick(v.currentColor, "tertiary")) : role(pick(v.upcomingColor, "outlineVariant"));
      const filled = done || isCurrent;
      const markerSize = v.marker === "Dot" ? Math.max(8, Math.round(size * 0.5)) : size;
      const inner = v.marker === "Icon" ? icon(done ? "check" : iconName, Math.round(size * 0.6), "color:" + (filled ? role("surface") : color))
        : v.marker === "Number" ? '<span style="color:' + (filled ? role("surface") : color) + ";font:600 " + px(Math.round(size * 0.45)) + '/1 var(--md-font-family)">' + (i + 1) + "</span>" : "";
      // A dot is beside the first line (20px); a larger marker is beside the middle of the title and the time below it (16px).
      const beside = v.marker !== "Dot" && v.timePosition === "Below" ? 20 + 2 + 16 : 20;
      const markerTop = Math.max(0, (beside - markerSize) / 2);
      const textTop = Math.max(0, (markerSize - beside) / 2);
      const connector = i < events.length - 1 ? '<span class="ds-timeline-line" style="margin-bottom:' + px(4 - markerTop) + ';border-left:2px ' + (v.connector === "Dashed" ? "dashed" : "solid") + " " + (done ? role(pick(v.completedColor, "primary")) : role(pick(v.upcomingColor, "outlineVariant"))) + '"></span>' : "";
      const timeHtml = '<span style="color:' + role("onSurfaceVariant") + ";" + font("labelMedium") + '">' + time + "</span>";
      return '<li class="ds-timeline-item">' + (v.timePosition === "Start" ? '<span class="ds-timeline-time" style="padding-top:' + px(textTop + 2) + '">' + timeHtml + "</span>" : "") +
        '<span class="ds-timeline-rail" style="padding-top:' + px(markerTop) + ";width:" + px(size) + '"><span class="ds-step-marker" style="width:' + px(markerSize) + ";height:" + px(markerSize) + ";background:" + (filled ? color : "transparent") + ";border:" + (filled ? "0" : "2px solid " + color) +
        (isCurrent ? ";box-shadow:0 0 0 4px color-mix(in srgb, " + color + " 25%, transparent)" : "") + '">' + inner + "</span>" + connector + "</span>" +
        '<div class="ds-timeline-text" style="padding-top:' + px(textTop) + '"><span style="color:' + role(filled ? "onSurface" : "onSurfaceVariant") + ";" + font(isCurrent ? "titleSmall" : "bodyMedium") + '">' + title + "</span>" +
        (v.timePosition === "Below" ? timeHtml : "") + (v.showDescriptions && description ? '<span style="color:' + role("onSurfaceVariant") + ";" + font("bodySmall") + '">' + description + "</span>" : "") + "</div></li>";
    }).join("");
    return '<ol class="ds-timeline">' + items + "</ol>";
  }

  function couponTicket(spec, v) {
    const tone = spec.tokens.tones[v.tone];
    const notch = pick(v.notchRadius, 10);
    const radius = pick(v.cornerRadius, 16);
    const horizontal = v.layout === "Horizontal";
    const container = role(pick(v.containerColor, tone.container));
    const stub = role(pick(v.stubColor, tone.color));
    const content = role(pick(v.contentColor, tone.onContainer));
    const cut = horizontal ? "calc(100% - 112px)" : "calc(100% - 84px)";
    // Notches: two transparent circles where the stub meets the body, cut out with a radial-gradient mask.
    const mask = horizontal
      ? "radial-gradient(circle " + px(notch) + " at " + cut + " 0, transparent 98%, #000) top/100% 51% no-repeat, radial-gradient(circle " + px(notch) + " at " + cut + " 100%, transparent 98%, #000) bottom/100% 51% no-repeat"
      : "radial-gradient(circle " + px(notch) + " at 0 " + cut + ", transparent 98%, #000) left/51% 100% no-repeat, radial-gradient(circle " + px(notch) + " at 100% " + cut + ", transparent 98%, #000) right/51% 100% no-repeat";
    const line = v.perforation === "None" ? "none" : "2px " + (v.perforation === "Dashed" ? "dashed" : "dotted") + " color-mix(in srgb, " + content + " 45%, transparent)";
    return '<div class="ds-ticket' + (horizontal ? "" : " is-vertical") + '" style="border-radius:' + px(radius) + ";-webkit-mask:" + mask + ";mask:" + mask + '">' +
      '<div class="ds-ticket-body" style="background:' + container + ";color:" + content + '">' +
      '<span style="' + font("labelMedium") + 'opacity:.85">' + esc(v.title) + "</span>" +
      '<strong style="' + font("headlineSmall") + 'font-weight:700">' + esc(v.discount) + "</strong>" +
      (has(v.expiry) ? '<span style="' + font("bodySmall") + 'opacity:.85">' + esc(v.expiry) + "</span>" : "") + "</div>" +
      '<div class="ds-ticket-stub" style="background:' + stub + ";color:" + role(tone.on) + ";" + (horizontal ? "border-left:" + line : "border-top:" + line) + '">' +
      (has(v.code) ? '<span style="' + font("titleSmall") + 'letter-spacing:.12em">' + esc(v.code) + "</span>" : icon("local_offer", 28)) +
      (v.showCopyAction && has(v.code) ? '<span style="display:inline-flex;align-items:center;gap:4px;' + font("labelSmall") + '">' + icon("content_copy", 14) + "Copy</span>" : "") + "</div></div>";
  }

  function receiptSummary(spec, v) {
    const config = moneyConfig({ currency: v.currency });
    const preset = specRoot.currencies[v.currency];
    const toMinor = (usd) => Math.round(usd * preset.sampleRate * 10 ** config.digits);
    const items = spec.tokens.items.slice(0, v.itemCount).map(([label, usd]) => [label, toMinor(usd)]);
    const subtotal = items.reduce((sum, [, amount]) => sum + amount, 0);
    const discount = v.showDiscount ? -Math.round(subtotal * spec.tokens.discountPercent / 100) : 0;
    const fee = v.showServiceFee ? toMinor(spec.tokens.serviceFee) : 0;
    const tax = v.showTax ? Math.round((subtotal + discount) * spec.tokens.taxPercent / 100) : 0;
    const total = subtotal + discount + fee + tax;
    const pad = v.density === "Compact" ? "4px" : "8px";
    const row = (label, amount, color, styleName = "bodyMedium") =>
      '<div class="ds-receipt-row' + (v.leaderDots ? " has-leader" : "") + '" style="padding:' + pad + ' 0;color:' + color + ";" + font(styleName) + '"><span>' + esc(label) + '</span><span class="ds-receipt-amount">' + formatMoney(amount, config) + "</span></div>";
    const muted = role("onSurfaceVariant");
    const totalColor = role(pick(v.totalColor, "onSurface"));
    return '<div class="ds-receipt">' + items.map(([label, amount]) => row(label, amount, role("onSurface"))).join("") +
      '<hr class="ds-receipt-rule">' + row("Subtotal", subtotal, muted) +
      (v.showDiscount ? row("Discount " + spec.tokens.discountPercent + "%", discount, role(pick(v.discountColor, "success"))) : "") +
      (v.showServiceFee ? row("Service fee", fee, muted) : "") + (v.showTax ? row("Tax " + spec.tokens.taxPercent + "%", tax, muted) : "") +
      '<hr class="ds-receipt-rule">' + row("Total", total, totalColor, pick(v.totalStyle, v.emphasizeTotal ? "titleLarge" : "bodyLarge")) + "</div>";
  }

  // ---------- custom round 3: communication ----------
  function statCard(spec, v) {
    const value = v.format === "Money" ? formatMoney(v.value, moneyConfig({ currency: v.currency })) : v.format === "Percent" ? (v.value / 10).toFixed(1) + "%" : Number(v.value).toLocaleString("en-US");
    const delta = v.deltaTenths / 10;
    const trend = delta > 0 ? "trending_up" : delta < 0 ? "trending_down" : "trending_flat";
    const good = delta === 0 ? null : (delta > 0) === v.positiveIsGood;
    const tone = good === null ? ["surfaceContainerHighest", "onSurfaceVariant"] : good ? ["successContainer", "onSuccessContainer"] : ["errorContainer", "onErrorContainer"];
    const styles = { Elevated: ["surfaceContainerLow", 1, 0], Filled: ["surfaceContainerHighest", 0, 0], Outlined: ["surface", 0, 1] }[v.style];
    const points = spec.tokens.sparkline;
    const max = Math.max(...points);
    const min = Math.min(...points);
    const path = points.map((p, i) => (i ? "L" : "M") + (i * (100 / (points.length - 1))).toFixed(1) + "," + (30 - ((p - min) / (max - min)) * 26 - 2).toFixed(1)).join(" ");
    const sparkColor = role(pick(v.sparklineColor, "primary"));
    const borderWidth = pick(v.borderWidth, styles[2]);
    return '<div class="ds-stat" style="background:' + role(pick(v.containerColor, styles[0])) + ";border-radius:" + px(pick(v.cornerRadius, 16)) + ";box-shadow:" + shadow(styles[1]) +
      ";border:" + (borderWidth > 0 ? px(borderWidth) + " solid " + role(pick(v.borderColor, "outlineVariant")) : "0") + '">' +
      '<div class="ds-stat-head">' + icon(v.icon, 20, "color:" + role("onSurfaceVariant")) + '<span style="color:' + role("onSurfaceVariant") + ";" + font("labelLarge") + '">' + esc(v.label) + "</span></div>" +
      '<strong style="color:' + role(pick(v.valueColor, "onSurface")) + ";" + font(pick(v.valueStyle, "headlineMedium")) + 'font-variant-numeric:tabular-nums">' + esc(value) + "</strong>" +
      '<div class="ds-stat-foot"><span class="ds-tag" style="height:24px;padding:0 8px;border-radius:12px;background:' + role(tone[0]) + ";color:" + role(tone[1]) + ";" + font("labelMedium") + '">' +
      icon(trend, 16) + (delta > 0 ? "+" : "") + delta.toFixed(1) + "%</span>" +
      (v.showSparkline ? '<svg class="ds-spark" viewBox="0 0 100 30" preserveAspectRatio="none" aria-hidden="true"><path d="' + path + ' L100,30 L0,30 Z" fill="color-mix(in srgb, ' + sparkColor + ' 18%, transparent)"/><path d="' + path + '" fill="none" stroke="' + sparkColor + '" stroke-width="2" vector-effect="non-scaling-stroke" stroke-linejoin="round"/></svg>' : "") +
      "</div></div>";
  }

  function usageBar(spec, v) {
    const segments = spec.tokens.segments.slice(0, v.segmentCount);
    const thickness = pick(v.thickness, 12);
    const radius = pick(v.cornerRadius, 6);
    const gap = pick(v.gap, 2);
    const bar = '<div class="ds-usage-bar" style="height:' + px(thickness) + ";gap:" + px(gap) + ";border-radius:" + px(radius) + ";background:" + role(pick(v.trackColor, "surfaceContainerHighest")) + '">' +
      segments.map(([label, percent, roleName]) => '<span title="' + label + '" style="width:' + percent + "%;background:" + role(roleName) + '"></span>').join("") + "</div>";
    const legend = segments.map(([label, percent, roleName]) => '<span class="ds-legend-item" style="' + font("labelMedium") + '"><span class="ds-tag-dot" style="width:8px;height:8px;background:' + role(roleName) + '"></span>' +
      label + (v.showPercent ? ' <span style="color:' + role("onSurfaceVariant") + '">' + percent + "%</span>" : "") + "</span>").join("");
    return '<div class="ds-usage">' + (has(v.totalLabel) ? '<span style="color:' + role("onSurface") + ";" + font("titleSmall") + '">' + esc(v.totalLabel) + "</span>" : "") +
      (v.legend === "Inline" ? '<div class="ds-usage-inline">' + bar + '<div class="ds-legend">' + legend + "</div></div>" : bar) +
      (v.legend === "Below" ? '<div class="ds-legend">' + legend + "</div>" : "") + "</div>";
  }

  function countdown(spec, v) {
    const total = Math.max(0, v.remainingSeconds);
    const parts = { d: Math.floor(total / 86400), h: Math.floor((total % 86400) / 3600), m: Math.floor((total % 3600) / 60), s: total % 60 };
    const keys = { DaysHoursMinutesSeconds: ["d", "h", "m", "s"], HoursMinutesSeconds: ["h", "m", "s"], MinutesSeconds: ["m", "s"] }[v.units];
    // Units left out fold into the largest unit shown, so no time is lost.
    if (!keys.includes("d")) parts.h += parts.d * 24;
    if (!keys.includes("h")) parts.m += parts.h * 60;
    const names = { d: "days", h: "hours", m: "min", s: "sec" };
    const urgent = total < v.urgentBelowSeconds;
    const accent = urgent ? pick(v.urgentColor, "error") : pick(v.contentColor, "onSurface");
    const separator = { Colon: ":", Space: " ", None: "" }[v.separator];
    const textStyle = pick(v.textStyle, v.style === "Inline" ? "headlineSmall" : "headlineMedium");
    const unit = (key) => {
      const value = String(parts[key]).padStart(2, "0");
      if (v.style === "Ring") {
        const max = { d: 30, h: 24, m: 60, s: 60 }[key];
        const fraction = Math.min(1, parts[key] / max);
        const c = 2 * Math.PI * 24;
        return '<span class="ds-count-unit"><svg width="60" height="60" viewBox="0 0 60 60"><circle cx="30" cy="30" r="24" fill="none" stroke="' + role("surfaceContainerHighest") + '" stroke-width="4"/>' +
          '<circle cx="30" cy="30" r="24" fill="none" stroke="' + role(urgent ? accent : "primary") + '" stroke-width="4" stroke-linecap="round" stroke-dasharray="' + (fraction * c).toFixed(1) + " " + c.toFixed(1) + '" transform="rotate(-90 30 30)"/>' +
          '<text x="30" y="35" text-anchor="middle" style="' + font("titleMedium") + 'fill:' + role(accent) + '">' + value + "</text></svg>" +
          (v.showLabels ? '<span style="color:' + role("onSurfaceVariant") + ";" + font("labelSmall") + '">' + names[key] + "</span>" : "") + "</span>";
      }
      const box = v.style === "Boxes" ? "background:" + role(pick(v.containerColor, urgent ? "errorContainer" : "surfaceContainerHighest")) + ";padding:8px 10px;border-radius:12px;min-width:56px;" : "";
      return '<span class="ds-count-unit"><span style="' + box + "color:" + role(urgent && v.style === "Boxes" ? "onErrorContainer" : accent) + ";" + font(textStyle) + 'font-variant-numeric:tabular-nums;text-align:center">' + value + "</span>" +
        (v.showLabels ? '<span style="color:' + role("onSurfaceVariant") + ";" + font("labelSmall") + '">' + names[key] + "</span>" : "") + "</span>";
    };
    // The separator is centered on the values, not on the whole column with the labels.
    const sepTop = { Boxes: "8px", Ring: "calc(30px - .5lh)" }[v.style] || "0";
    const sep = '<span class="ds-count-sep" style="padding-top:' + sepTop + ";color:" + role(accent) + ";" + font(textStyle) + '">' + separator + "</span>";
    return '<div class="ds-countdown" role="timer" aria-label="' + keys.map((k) => parts[k] + " " + names[k]).join(" ") + '">' + keys.map(unit).join(separator ? sep : "") + "</div>";
  }

  function fileAttachment(spec, v) {
    const extension = (String(v.fileName).split(".").pop() || "").toLowerCase();
    const [glyph, tint] = spec.tokens.types[extension] || spec.tokens.types.other;
    const name = String(v.fileName);
    const shortName = name.length > 28 ? name.slice(0, 16) + "…" + name.slice(-10) : name;
    const failed = v.state === "Failed";
    const uploading = v.state === "Uploading";
    const status = uploading ? v.progress + "% · " + formatBytes(v.sizeBytes) : failed ? "Upload failed · tap to retry" : formatBytes(v.sizeBytes) + " · " + extension.toUpperCase();
    const chip = v.style === "Chip";
    const action = failed ? icon("refresh", 20, "color:" + role("error")) : v.showRemove ? icon("close", 20, "color:" + role("onSurfaceVariant")) : "";
    return '<div class="ds-file' + (chip ? " is-chip" : "") + '" style="background:' + role(pick(v.containerColor, chip ? "surfaceContainerHigh" : "surfaceContainerLow")) + ";border-radius:" + px(pick(v.cornerRadius, chip ? 20 : 12)) +
      ";border:1px solid " + role(failed ? "error" : "outlineVariant") + '">' +
      '<span class="ds-file-icon" style="background:color-mix(in srgb, ' + role(pick(v.iconColor, tint)) + ' 14%, transparent)">' + icon(glyph, chip ? 18 : 24, "color:" + role(pick(v.iconColor, tint))) + "</span>" +
      '<div class="ds-list-text"><span title="' + esc(name) + '" style="color:' + role("onSurface") + ";" + font(chip ? "labelLarge" : "bodyMedium") + 'white-space:nowrap">' + esc(shortName) + "</span>" +
      (chip ? "" : '<span style="color:' + role(failed ? "error" : "onSurfaceVariant") + ";" + font("bodySmall") + '">' + status + "</span>") +
      (uploading && !chip ? '<span class="ds-file-progress" style="background:' + role("secondaryContainer") + '"><span style="width:' + v.progress + "%;background:" + role("primary") + '"></span></span>' : "") + "</div>" +
      (uploading && chip ? progressRing(null, { determinate: true, progress: v.progress, size: 20, thickness: 3 }) : action) + "</div>";
  }

  function chatBubble(spec, v) {
    const me = v.sender === "Me";
    const r = pick(v.cornerRadius, 18);
    const small = 4;
    // Corners next to neighbours in the same group are small; the tail corner is the last one of the group.
    const near = { Single: [false, false], First: [false, true], Middle: [true, true], Last: [true, false] }[v.groupPosition];
    const tail = v.showTail && (v.groupPosition === "Single" || v.groupPosition === "Last");
    const top = near[0] ? small : r;
    const bottom = near[1] || tail ? small : r;
    const radius = me ? r + "px " + top + "px " + bottom + "px " + r + "px" : top + "px " + r + "px " + r + "px " + bottom + "px";
    const container = role(pick(v.containerColor, me ? "primary" : "surfaceContainerHigh"));
    const content = role(pick(v.contentColor, me ? "onPrimary" : "onSurface"));
    const statusIcon = me ? { None: "", Sending: "schedule", Sent: "check", Delivered: "done_all", Read: "done_all" }[v.status] : "";
    const meta = (has(v.timestamp) || statusIcon) ? '<span class="ds-bubble-meta" style="' + font("labelSmall") + '">' + esc(v.timestamp) +
      (statusIcon ? icon(statusIcon, 14, v.status === "Read" ? "color:" + role(me ? "inversePrimary" : "primary") : "opacity:.8") : "") + "</span>" : "";
    const reply = has(v.replyTo) ? '<span class="ds-bubble-reply" style="border-left:3px solid ' + content + ";" + font("bodySmall") + '">' + esc(v.replyTo) + "</span>" : "";
    return '<div class="ds-bubble-row' + (me ? " is-me" : "") + '"><div class="ds-bubble" style="background:' + container + ";color:" + content + ";border-radius:" + radius + '">' + reply +
      '<span style="' + font(pick(v.textStyle, "bodyLarge")) + '">' + esc(v.text) + "</span>" + meta +
      (tail ? '<span class="ds-bubble-tail" style="background:' + container + '"></span>' : "") + "</div></div>";
  }

  // ---------- behaviours: live interaction in the preview ----------
  /**
   * Behaviours make a preview respond to typing like the real component. bind(root, values, update) is called after
   * every preview render; update(changes) writes new parameter values back (controls + Kotlin) without re-rendering
   * the preview, so the caret stays where it is.
   */
  const BEHAVIORS = {
    "currency-field": (root, v, update) => {
      const input = root.querySelector("[data-money-input]");
      if (!input) return;
      input.addEventListener("input", () => {
        const config = moneyConfig(v);
        const result = parseMoneyInput(input.value, config, v.inputMode, v.allowNegative);
        const fromEnd = input.value.length - (input.selectionStart ?? input.value.length);
        input.value = result.display;
        const caret = Math.max(0, input.value.length - fromEnd);
        try { input.setSelectionRange(caret, caret); } catch (_) { /* not supported for this input type */ }
        update({ amount: result.amount });
      });
    },
    "phone-field": (root, v, update) => {
      const input = root.querySelector("[data-phone-input]");
      if (!input) return;
      input.addEventListener("input", () => {
        const digits = input.value.replace(/\D/g, "");
        input.value = formatPhone(digits, specRoot.countries[v.country].mask);
        update({ number: digits });
      });
    },
  };

  // ---------- registry ----------
  const RENDERERS = {
    "pill-button": (c, v, s) => textButton(c, v, s, false),
    "box-button": (c, v, s) => textButton(c, v, s, true),
    "circle-icon-button": (c, v, s) => iconButton(c, v, s, false),
    "square-icon-button": (c, v, s) => iconButton(c, v, s, true),
    "segmented-control": segmentedControl,
    "floating-button": floatingButton,
    "input-field": (c, v, s) => inputField(c, v, s, false),
    "password-field": (c, v, s) => inputField(c, v, s, true),
    "chip": chip,
    "labeled-checkbox": labeledCheckbox,
    "labeled-radio-button": labeledRadioButton,
    "labeled-switch": labeledSwitch,
    "value-slider": (c, v, s) => slider(c, v, s, false),
    "range-value-slider": (c, v, s) => slider(c, v, s, true),
    "content-card": contentCard,
    "list-row": listRow,
    "top-bar": topBar,
    "bottom-nav-bar": bottomNavBar,
    "tab-bar": tabBar,
    "confirm-dialog": confirmDialog,
    "bottom-sheet": bottomSheet,
    "message-sheet": messageSheet,
    "message-bar": messageBar,
    "progress-bar": progressBar,
    "progress-ring": progressRing,
    "morph-loader": morphLoader,
    "loading-overlay": loadingOverlay,
    "popup-menu": popupMenu,
    "count-badge": countBadge,
    "separator": separator,
    "shimmer": shimmer,
    "corner-badge": cornerBadge,
    "avatar": avatar,
    "avatar-group": avatarGroup,
    "status-tag": statusTag,
    "inline-banner": inlineBanner,
    "empty-state": emptyState,
    "section-header": sectionHeader,
    "pull-to-refresh": pullToRefresh,
    "quantity-stepper": quantityStepper,
    "rating-bar": ratingBar,
    "step-indicator": stepIndicator,
    "code-input": codeInput,
    "search-field": searchField,
    "currency-field": currencyField,
    "phone-field": phoneField,
    "password-strength-meter": passwordStrengthMeter,
    "calendar-strip": calendarStrip,
    "color-swatch-picker": colorSwatchPicker,
    "expandable-section": expandableSection,
    "swipe-reveal-row": swipeRevealRow,
    "timeline": timeline,
    "stat-card": statCard,
    "usage-bar": usageBar,
    "countdown": countdown,
    "coupon-ticket": couponTicket,
    "receipt-summary": receiptSummary,
    "file-attachment": fileAttachment,
    "chat-bubble": chatBubble,
  };

  let specById = {};
  let specRoot = null;

  /** Defaults for [id]: each param's playground sample, overlaid with [overrides]. Used for nested components too. */
  function valuesFor(component, overrides) {
    const values = {};
    for (const param of component.params) values[param.name] = param.kind === "dp" || param.kind === "color" || param.kind === "textStyle" ? null : param.sample;
    return Object.assign(values, overrides);
  }

  /**
   * Renders component [id] with [values]; [state] (Hovered, Focused, Pressed, Disabled, Checked, Selected, Error) forces
   * that interaction state for the states strip. Missing values fall back to the spec's samples.
   */
  function render(id, values = {}, state = null) {
    const component = specById[id];
    if (!component) throw new Error("Unknown component " + id);
    const v = valuesFor(component, values);
    if (state === "Disabled") v.enabled = false;
    if (state === "Checked") v.checked = true;
    if (state === "Selected") v.selected = true;
    if (state === "Error") v.isError = true;
    return RENDERERS[id](component, v, state);
  }

  function init(spec) {
    specRoot = spec;
    specById = Object.fromEntries(spec.components.map((c) => [c.id, c]));
    const missing = spec.components.filter((c) => !RENDERERS[c.id]).map((c) => c.id);
    if (missing.length) throw new Error("No renderer for: " + missing.join(", "));
  }

  /** Attaches the component's live behaviour (if it has one) to a rendered preview. */
  function bind(id, root, values, update) {
    if (BEHAVIORS[id]) BEHAVIORS[id](root, valuesFor(specById[id], values), update);
  }

  const money = { config: (values) => moneyConfig(values), format: formatMoney, parse: parseMoneyInput };
  const api = { init, render, bind, valuesFor, money, formatPhone, RENDERERS };
  if (typeof window !== "undefined") window.DS_COMPONENTS = api;
  if (typeof module !== "undefined") module.exports = api;
})();