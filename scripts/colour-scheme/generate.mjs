// Generates Levana's light and dark colour schemes from its core colours with Material Color
// Utilities (MCU) 0.4.0: DynamicScheme, variant TONAL_SPOT, spec 2021, contrast level 0.
// Run it through scripts/generate-colour-scheme.sh, which installs MCU and bundles it.
//
//   node generate.mjs <mcu-bundle.mjs> kotlin   Theme.kt's LightColorScheme/DarkColorScheme
//   node generate.mjs <mcu-bundle.mjs> table    Markdown role table with HCT tones
//   node generate.mjs <mcu-bundle.mjs> json     {light:{role:hex}, dark:{role:hex}} (Figma)
const M = await import(process.argv[2]);
const mode = process.argv[3] ?? 'kotlin';

// Levana's core colours (TASK-57.19; owner decisions D1–D3, 2026-12-16)
export const CORE = {
  primary: '#3B4A55',
  secondary: '#5A6570',
  tertiary: '#7A5B3A',
  // D1: one cool-slate neutral palette for both modes (today's dark surfaces), given as HCT
  // hue/chroma because Theme Builder's hex input can't hit chroma 4 exactly
  neutral: { hue: 238, chroma: 4 },
  neutralVariant: { hue: 238, chroma: 6 },
  // error: M3 default (MCU's error palette, hue 25 chroma 84)
};

const palette = hex => M.TonalPalette.fromInt(M.argbFromHex(hex));
const scheme = isDark => new M.DynamicScheme({
  sourceColorHct: M.Hct.fromInt(M.argbFromHex(CORE.primary)),
  variant: M.Variant.TONAL_SPOT,
  contrastLevel: 0,
  isDark,
  specVersion: '2021',
  primaryPalette: palette(CORE.primary),
  secondaryPalette: palette(CORE.secondary),
  tertiaryPalette: palette(CORE.tertiary),
  neutralPalette: M.TonalPalette.fromHueAndChroma(CORE.neutral.hue, CORE.neutral.chroma),
  neutralVariantPalette: M.TonalPalette.fromHueAndChroma(CORE.neutralVariant.hue, CORE.neutralVariant.chroma),
});

// Compose ColorScheme's roles (material3 1.3.1), in Theme.kt's order
const ROLES = [
  ['primary', 'onPrimary'], ['primaryContainer', 'onPrimaryContainer'], ['inversePrimary'],
  ['secondary', 'onSecondary'], ['secondaryContainer', 'onSecondaryContainer'],
  ['tertiary', 'onTertiary'], ['tertiaryContainer', 'onTertiaryContainer'],
  ['background', 'onBackground'], ['surface', 'onSurface'],
  ['surfaceVariant', 'onSurfaceVariant'], ['surfaceTint'],
  ['surfaceBright', 'surfaceDim'],
  ['surfaceContainerLowest', 'surfaceContainerLow'],
  ['surfaceContainer', 'surfaceContainerHigh'], ['surfaceContainerHighest'],
  ['outline', 'outlineVariant'], ['inverseSurface', 'inverseOnSurface'],
  ['error', 'onError'], ['errorContainer', 'onErrorContainer'], ['scrim'],
];
const mdc = new M.MaterialDynamicColors();
const hexOf = (s, role) => M.hexFromArgb(mdc[role]().getArgb(s)).slice(1).toUpperCase();
const values = s => Object.fromEntries(ROLES.flat().map(r => [r, hexOf(s, r)]));
const light = values(scheme(false));
const dark = values(scheme(true));

const kt = (hex) => hex === 'FFFFFF' ? 'Color.White' : hex === '000000' ? 'Color.Black' : `Color(0xFF${hex})`;
if (mode === 'kotlin') {
  for (const [name, fn, v] of [['LightColorScheme', 'lightColorScheme', light], ['DarkColorScheme', 'darkColorScheme', dark]]) {
    console.log(`internal val ${name} = ${fn}(`);
    for (const line of ROLES) console.log('    ' + line.map(r => `${r} = ${kt(v[r])},`).join(' '));
    console.log(')\n');
  }
} else if (mode === 'table') {
  const tone = h => M.Hct.fromInt(M.argbFromHex('#' + h));
  const f = h => { const t = tone(h); return `#${h} (H${t.hue.toFixed(0)} C${t.chroma.toFixed(0)} T${t.tone.toFixed(0)})`; };
  console.log('| Role | Light | Dark |\n|---|---|---|');
  for (const r of ROLES.flat()) console.log(`| ${r} | ${f(light[r])} | ${f(dark[r])} |`);
} else if (mode === 'json') {
  console.log(JSON.stringify({ core: CORE, light, dark }, null, 2));
} else {
  throw new Error(`unknown mode ${mode}`);
}
