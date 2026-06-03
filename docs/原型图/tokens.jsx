// tokens.jsx — Material 3 / Material You design tokens for «AI HOT»
// Exports (to window): ACCENTS, makeTheme, TYPE, DENSITY, scaleType

// ── Accent candidates (around the user's 青蓝 direction) ───────────────
// Each carries M3 tonal roles for light & dark surfaces.
const ACCENTS = {
  sky: {                       // 天蓝 (default — #0EA5E9)
    label: '天蓝',
    light: { primary: '#0EA5E9', onPrimary: '#FFFFFF', container: '#DCF1FB', onContainer: '#06506E' },
    dark:  { primary: '#7CD2F5', onPrimary: '#00344A', container: '#0B4A66', onContainer: '#C9EBFB' },
  },
  teal: {                      // 青绿
    label: '青绿',
    light: { primary: '#0E9C8A', onPrimary: '#FFFFFF', container: '#CFF3EC', onContainer: '#0A4D44' },
    dark:  { primary: '#66D7C6', onPrimary: '#003730', container: '#0B4C44', onContainer: '#C3F1E8' },
  },
  indigo: {                    // 靛蓝
    label: '靛蓝',
    light: { primary: '#4F5BD5', onPrimary: '#FFFFFF', container: '#E2E3FB', onContainer: '#2A2F8A' },
    dark:  { primary: '#B7BDF6', onPrimary: '#1B2080', container: '#363B9C', onContainer: '#E3E4FF' },
  },
};

// ── Theme builder ──────────────────────────────────────────────────────
function makeTheme(mode = 'light', accentKey = 'sky') {
  const a = (ACCENTS[accentKey] || ACCENTS.sky)[mode];
  if (mode === 'dark') {
    return {
      mode, accentKey,
      primary: a.primary, onPrimary: a.onPrimary,
      primaryContainer: a.container, onPrimaryContainer: a.onContainer,
      bg: '#101315',              // app background
      surface: '#181B1D',         // card surface
      surfaceHi: '#1F2325',       // elevated / hero surface
      surfacePress: '#22262A',
      appBar: '#101315',
      navBar: '#181B1D',
      onSurface: '#E7E9EA',       // 主标题
      onSurfaceBody: '#B7BCC0',   // 正文
      onSurfaceMuted: '#888E93',  // 来源/时间
      divider: 'rgba(255,255,255,0.07)',
      outline: 'rgba(255,255,255,0.12)',
      chipBg: 'rgba(255,255,255,0.06)',
      chipText: '#C3C8CC',
      scrim: 'rgba(0,0,0,0.55)',
      shadow: '0 1px 2px rgba(0,0,0,0.5)',
      shadowHi: '0 4px 16px rgba(0,0,0,0.45)',
      skeleton: 'rgba(255,255,255,0.06)',
      skeletonHi: 'rgba(255,255,255,0.12)',
      statusDark: true,
    };
  }
  return {
    mode, accentKey,
    primary: a.primary, onPrimary: a.onPrimary,
    primaryContainer: a.container, onPrimaryContainer: a.onContainer,
    bg: '#FAFAFA',
    surface: '#FFFFFF',
    surfaceHi: '#FFFFFF',
    surfacePress: '#F2F4F5',
    appBar: '#FAFAFA',
    navBar: '#FFFFFF',
    onSurface: '#1A1A1A',
    onSurfaceBody: '#444444',
    onSurfaceMuted: '#888888',
    divider: '#EEEEEE',
    outline: '#E6E6E6',
    chipBg: '#F0F2F3',
    chipText: '#5A6066',
    scrim: 'rgba(0,0,0,0.32)',
    shadow: '0 1px 2px rgba(20,30,40,0.06)',
    shadowHi: '0 6px 20px rgba(20,30,40,0.10)',
    skeleton: '#ECEEF0',
    skeletonHi: '#F6F8F9',
    statusDark: false,
  };
}

// ── Type scale (sp). scaleType multiplies by the font-size tweak ────────
const TYPE = {
  appLarge:  { size: 28, weight: 400, lh: 1.2 },   // collapsing large title
  appTitle:  { size: 20, weight: 700, lh: 1.25 },  // 页面大标题 20sp Bold
  cardTitle: { size: 16, weight: 500, lh: 1.35 },  // 卡片标题 16sp Medium
  body:      { size: 14, weight: 400, lh: 1.5 },   // 摘要 14sp / 行高 1.5
  meta:      { size: 12, weight: 400, lh: 1.4 },   // 来源 12sp
  chip:      { size: 12, weight: 500, lh: 1 },
  label:     { size: 12, weight: 500, lh: 1.2 },   // nav labels
};

function scaleType(t, mult = 1) {
  return { fontSize: t.size * mult, fontWeight: t.weight, lineHeight: t.lh };
}

// ── Reading density → card paddings & gaps ──────────────────────────────
const DENSITY = {
  compact: { cardPad: 12, cardGap: 8,  titleGap: 4, listGap: 8,  bodyLines: 2 },
  regular: { cardPad: 16, cardGap: 10, titleGap: 6, listGap: 12, bodyLines: 3 },
  comfy:   { cardPad: 20, cardGap: 14, titleGap: 8, listGap: 16, bodyLines: 3 },
};

Object.assign(window, { ACCENTS, makeTheme, TYPE, DENSITY, scaleType });
