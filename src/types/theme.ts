export type ThemeId =
  | 'teal'
  | 'indigo'
  | 'violet'
  | 'ocean'
  | 'forest'
  | 'amber'
  | 'rose'
  | 'magenta';

export type TealScale = {
  50: string;
  100: string;
  200: string;
  300: string;
  400: string;
  500: string;
  600: string;
  700: string;
  800: string;
  900: string;
  950: string;
};

export interface ThemeDefinition {
  id: ThemeId;
  nameHi: string;
  nameEn: string;
  tagline: string;
  primary: string;
  secondary: string;
  pageBg: string;
  swatchBg: string;
  focusRing: string;
  btnShadow: string;
  btnGlow: string;
  hero1: {
    from: string;
    to: string;
    border: string;
  };
  hero2: {
    from: string;
    to: string;
    border: string;
  };
  tealScale: TealScale;
}

export const THEME_STORAGE_KEY = 'nykss_color_theme';
export const DEFAULT_THEME_ID: ThemeId = 'teal';

export const THEMES: readonly ThemeDefinition[] = [
  {
    id: 'teal',
    nameHi: 'शाही पन्ना',
    nameEn: 'Royal Emerald',
    tagline: 'क्लासिक टील और स्लेट',
    primary: '#0f766e',
    secondary: '#0f172a',
    pageBg: '#f1f5f9',
    swatchBg: '#f1f5f9',
    focusRing: 'rgba(15, 118, 110, 0.25)',
    btnShadow: '#115e59',
    btnGlow: 'rgba(15, 118, 110, 0.45)',
    hero1: {
      from: '#0f172a',
      to: '#1e293b',
      border: '#334155',
    },
    hero2: {
      from: '#115e59',
      to: '#064e3b',
      border: 'rgba(13, 148, 136, 0.82)',
    },
    tealScale: {
      50: '#f0fdfa',
      100: '#ccfbf1',
      200: '#99f6e4',
      300: '#5eead4',
      400: '#2dd4bf',
      500: '#14b8a6',
      600: '#0d9488',
      700: '#0f766e',
      800: '#115e59',
      900: '#134e4a',
      950: '#042f2e',
    },
  },
  {
    id: 'indigo',
    nameHi: 'रॉयल नीलम',
    nameEn: 'Royal Indigo',
    tagline: 'गहरा सफायर और नेवी',
    primary: '#4338ca',
    secondary: '#0f172a',
    pageBg: '#eef2ff',
    swatchBg: '#eef2ff',
    focusRing: 'rgba(67, 56, 202, 0.25)',
    btnShadow: '#312e81',
    btnGlow: 'rgba(67, 56, 202, 0.46)',
    hero1: {
      from: '#0f172a',
      to: '#1e293b',
      border: '#334155',
    },
    hero2: {
      from: '#3730a3',
      to: '#1e1b4b',
      border: 'rgba(99, 102, 241, 0.78)',
    },
    tealScale: {
      50: '#eef2ff',
      100: '#e0e7ff',
      200: '#c7d2fe',
      300: '#a5b4fc',
      400: '#818cf8',
      500: '#6366f1',
      600: '#4f46e5',
      700: '#4338ca',
      800: '#3730a3',
      900: '#312e81',
      950: '#1e1b4b',
    },
  },
  {
    id: 'violet',
    nameHi: 'शाही जामुनी',
    nameEn: 'Royal Violet',
    tagline: 'रॉयल वॉयलेट और प्लम',
    primary: '#6d28d9',
    secondary: '#1e1b4b',
    pageBg: '#f5f3ff',
    swatchBg: '#f5f3ff',
    focusRing: 'rgba(109, 40, 217, 0.25)',
    btnShadow: '#4c1d95',
    btnGlow: 'rgba(109, 40, 217, 0.46)',
    hero1: {
      from: '#1e1b4b',
      to: '#312e81',
      border: '#4338ca',
    },
    hero2: {
      from: '#6d28d9',
      to: '#4c1d95',
      border: 'rgba(139, 92, 246, 0.8)',
    },
    tealScale: {
      50: '#f5f3ff',
      100: '#ede9fe',
      200: '#ddd6fe',
      300: '#c4b5fd',
      400: '#a78bfa',
      500: '#8b5cf6',
      600: '#7c3aed',
      700: '#6d28d9',
      800: '#5b21b6',
      900: '#4c1d95',
      950: '#2e1065',
    },
  },
  {
    id: 'ocean',
    nameHi: 'समुद्री नीला',
    nameEn: 'Ocean Blue',
    tagline: 'गहरा ओशन और आइस ब्लू',
    primary: '#0369a1',
    secondary: '#0c192c',
    pageBg: '#f0f9ff',
    swatchBg: '#f0f9ff',
    focusRing: 'rgba(3, 105, 161, 0.25)',
    btnShadow: '#0c4a6e',
    btnGlow: 'rgba(3, 105, 161, 0.45)',
    hero1: {
      from: '#0c192c',
      to: '#162a45',
      border: '#28466e',
    },
    hero2: {
      from: '#0369a1',
      to: '#0c4a6e',
      border: 'rgba(14, 165, 233, 0.78)',
    },
    tealScale: {
      50: '#f0f9ff',
      100: '#e0f2fe',
      200: '#bae6fd',
      300: '#7dd3fc',
      400: '#38bdf8',
      500: '#0ea5e9',
      600: '#0284c7',
      700: '#0369a1',
      800: '#075985',
      900: '#0c4a6e',
      950: '#082f49',
    },
  },
  {
    id: 'forest',
    nameHi: 'वन हरित',
    nameEn: 'Forest Jade',
    tagline: 'लश एमरल्ड और पाइन',
    primary: '#047857',
    secondary: '#052e16',
    pageBg: '#ecfdf5',
    swatchBg: '#ecfdf5',
    focusRing: 'rgba(4, 120, 87, 0.25)',
    btnShadow: '#064e3b',
    btnGlow: 'rgba(4, 120, 87, 0.45)',
    hero1: {
      from: '#0f2419',
      to: '#173828',
      border: '#25543d',
    },
    hero2: {
      from: '#047857',
      to: '#064e3b',
      border: 'rgba(16, 185, 129, 0.78)',
    },
    tealScale: {
      50: '#ecfdf5',
      100: '#d1fae5',
      200: '#a7f3d0',
      300: '#6ee7b7',
      400: '#34d399',
      500: '#10b981',
      600: '#059669',
      700: '#047857',
      800: '#065f46',
      900: '#064e3b',
      950: '#022c22',
    },
  },
  {
    id: 'amber',
    nameHi: 'सूर्यास्त केसर',
    nameEn: 'Sunset Amber',
    tagline: 'वॉर्म कॉपर और एस्प्रेसो',
    primary: '#b45309',
    secondary: '#29170b',
    pageBg: '#fef9ef',
    swatchBg: '#fffbeb',
    focusRing: 'rgba(180, 83, 9, 0.25)',
    btnShadow: '#78350f',
    btnGlow: 'rgba(180, 83, 9, 0.42)',
    hero1: {
      from: '#29170b',
      to: '#3f2412',
      border: '#5c361b',
    },
    hero2: {
      from: '#b45309',
      to: '#78350f',
      border: 'rgba(217, 119, 6, 0.85)',
    },
    tealScale: {
      50: '#fffbeb',
      100: '#fef3c7',
      200: '#fde68a',
      300: '#fcd34d',
      400: '#f59e0b',
      500: '#d97706',
      600: '#b45309',
      700: '#92400e',
      800: '#78350f',
      900: '#632b0d',
      950: '#451a03',
    },
  },
  {
    id: 'rose',
    nameHi: 'रूबी रोज़',
    nameEn: 'Ruby Rose',
    tagline: 'ज्वेल क्रिमसन और वाइन',
    primary: '#be123c',
    secondary: '#2a0a18',
    pageBg: '#fff1f2',
    swatchBg: '#fff1f2',
    focusRing: 'rgba(190, 18, 60, 0.25)',
    btnShadow: '#881337',
    btnGlow: 'rgba(190, 18, 60, 0.45)',
    hero1: {
      from: '#260b16',
      to: '#3b1222',
      border: '#5c1c36',
    },
    hero2: {
      from: '#be123c',
      to: '#881337',
      border: 'rgba(244, 63, 94, 0.8)',
    },
    tealScale: {
      50: '#fff1f2',
      100: '#ffe4e6',
      200: '#fecdd3',
      300: '#fda4af',
      400: '#fb7185',
      500: '#f43f5e',
      600: '#e11d48',
      700: '#be123c',
      800: '#9f1239',
      900: '#881337',
      950: '#4c0519',
    },
  },
  {
    id: 'magenta',
    nameHi: 'ऑर्किड मजेंटा',
    nameEn: 'Orchid Magenta',
    tagline: 'फ्यूशिया और ऑबर्जिन',
    primary: '#a21caf',
    secondary: '#2e0736',
    pageBg: '#fdf4ff',
    swatchBg: '#fdf4ff',
    focusRing: 'rgba(162, 28, 175, 0.25)',
    btnShadow: '#701a75',
    btnGlow: 'rgba(162, 28, 175, 0.45)',
    hero1: {
      from: '#28082f',
      to: '#3c0f47',
      border: '#5c1b6b',
    },
    hero2: {
      from: '#a21caf',
      to: '#701a75',
      border: 'rgba(217, 70, 239, 0.8)',
    },
    tealScale: {
      50: '#fdf4ff',
      100: '#fae8ff',
      200: '#f5d0fe',
      300: '#f0abfc',
      400: '#e879f9',
      500: '#d946ef',
      600: '#c026d3',
      700: '#a21caf',
      800: '#86198f',
      900: '#701a75',
      950: '#4a044e',
    },
  },
];

export const THEME_MAP: Record<ThemeId, ThemeDefinition> = THEMES.reduce(
  (acc, theme) => {
    acc[theme.id] = theme;
    return acc;
  },
  {} as Record<ThemeId, ThemeDefinition>
);

export function isValidThemeId(value: string | null | undefined): value is ThemeId {
  return Boolean(value && value in THEME_MAP);
}

export function getThemeById(themeId: string | null | undefined): ThemeDefinition {
  return isValidThemeId(themeId) ? THEME_MAP[themeId] : THEME_MAP[DEFAULT_THEME_ID];
}

export function getSavedThemeId(): ThemeId {
  try {
    const stored = window.localStorage.getItem(THEME_STORAGE_KEY);
    if (isValidThemeId(stored)) return stored;
  } catch {
    // Ignore storage access errors in restricted webviews.
  }
  return DEFAULT_THEME_ID;
}

export function applyTheme(themeId: ThemeId): ThemeDefinition {
  const theme = getThemeById(themeId);
  if (typeof document !== 'undefined') {
    document.documentElement.setAttribute('data-theme', theme.id);
    const meta = document.querySelector('meta[name="theme-color"]');
    if (meta) {
      meta.setAttribute('content', theme.primary);
    }
  }
  return theme;
}

export function saveAndApplyTheme(themeId: ThemeId): ThemeDefinition {
  const theme = applyTheme(themeId);
  try {
    window.localStorage.setItem(THEME_STORAGE_KEY, theme.id);
  } catch {
    // Ignore storage access errors.
  }
  return theme;
}
