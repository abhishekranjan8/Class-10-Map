// Sub-group colors, soft fills, short titles, and lightweight crisp inline SVG icons

const ICONS = {
  bank: '<path d="M4 10h16M5 10v8M9 10v8M15 10v8M19 10v8M3 20h18M12 3l9 5H3l9-5z"/>',
  megaphone: '<path d="M3 11v2a1 1 0 0 0 1 1h2l4 4v-5l8 3V6l-8 3H4a1 1 0 0 0-1 1z"/>',
  scroll: '<path d="M6 4h11a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zm3 4h6m-6 4h6m-6 4h4"/>',
  walk: '<circle cx="13" cy="5" r="2"/><path d="m10 20 2-6 3 2v4m-5-9 3-2 4 3"/>',
  layers: '<path d="m12 3 9 5-9 5-9-5 9-5z"/><path d="m3 12 9 5 9-5"/><path d="m3 16 9 5 9-5"/>',
  water: '<path d="M12 3s6 7 6 11a6 6 0 1 1-12 0c0-4 6-11 6-11z"/>',
  leaf: '<path d="M11 20A7 7 0 0 1 4 13c0-5 5-9 16-9 0 11-4 16-9 16z"/><path d="M4 20c3-3 7-7 11-9"/>',
  tractor: '<circle cx="7" cy="17" r="3"/><circle cx="17" cy="17" r="2"/><path d="M10 17h5M4 17V9h7l2 3h5a2 2 0 0 1 2 2v3h-1M9 9V6h3"/>',
  mountain: '<path d="m3 19 6-10 4 6 3-4 5 8H3z"/>',
  flame: '<path d="M12 3s5 4.5 5 9a5 5 0 1 1-10 0c0-2 1-4 2-5 0 2 1.5 3 2.5 3 0-3-.5-5 .5-7z"/>',
  oil: '<rect x="6" y="4" width="12" height="16" rx="2"/><path d="M6 9h12M6 15h12"/>',
  bolt: '<path d="M13 2 4 14h7l-1 8 10-12h-7l0-8z"/>',
  atom: '<circle cx="12" cy="12" r="2"/><ellipse cx="12" cy="12" rx="9" ry="3.8"/><ellipse cx="12" cy="12" rx="9" ry="3.8" transform="rotate(60 12 12)"/><ellipse cx="12" cy="12" rx="9" ry="3.8" transform="rotate(120 12 12)"/>',
  shirt: '<path d="M9 4 4 7l2 4 2-1v10h8V10l2 1 2-4-5-3a3 3 0 0 1-6 0z"/>',
  factory: '<path d="M3 20V10l6 4v-4l6 4V6h4l2 14H3z"/>',
  laptop: '<rect x="4" y="5" width="16" height="11" rx="2"/><path d="M2 19h20"/>',
  anchor: '<circle cx="12" cy="6" r="2"/><path d="M12 8v12m0 0a7 7 0 0 1-7-7h2m5 7a7 7 0 0 0 7-7h-2M9 11h6"/>',
  plane: '<path d="M2 19h20M4 13l14-4 3 1-1 2-5 1-4 4-2-1 2-2-4 1-2 1-1-3z"/>',
  pin: '<path d="M12 21s-6-5.5-6-10a6 6 0 1 1 12 0c0 4.5-6 10-6 10z"/><circle cx="12" cy="11" r="2"/>'
};

export const SUB_GROUP_STYLES = {
  'Congress Sessions': { color: '#DC2626', soft: '#FEE2E2', shortTitle: 'Congress Sessions', icon: 'bank' },
  'Satyagraha Movements': { color: '#D97706', soft: '#FEF3C7', shortTitle: 'Satyagraha', icon: 'megaphone' },
  'Jallianwala Bagh': { color: '#7C3AED', soft: '#EDE9FE', shortTitle: 'Jallianwala Bagh', icon: 'scroll' },
  'Dandi March': { color: '#0284C7', soft: '#E0F2FE', shortTitle: 'Dandi March', icon: 'walk' },
  'Major Soil Types': { color: '#B45309', soft: '#FEF3C7', shortTitle: 'Soil Types', icon: 'layers' },
  'Major Dams': { color: '#0284C7', soft: '#E0F2FE', shortTitle: 'Major Dams', icon: 'water' },
  'Major Crop Areas': { color: '#15803D', soft: '#DCFCE7', shortTitle: 'Rice & Wheat', icon: 'leaf' },
  'Major Producer States': { color: '#7C3AED', soft: '#EDE9FE', shortTitle: 'Crop States', icon: 'tractor' },
  'Iron Ore Mines': { color: '#B91C1C', soft: '#FEE2E2', shortTitle: 'Iron Ore Mines', icon: 'mountain' },
  'Coal Mines': { color: '#334155', soft: '#E2E8F0', shortTitle: 'Coal Mines', icon: 'flame' },
  'Oil Fields': { color: '#7C3AED', soft: '#EDE9FE', shortTitle: 'Oil Fields', icon: 'oil' },
  'Thermal Power Plants': { color: '#EA580C', soft: '#FFEDD5', shortTitle: 'Thermal Plants', icon: 'bolt' },
  'Nuclear Power Plants': { color: '#0891B2', soft: '#CFFAFE', shortTitle: 'Nuclear Plants', icon: 'atom' },
  'Cotton Textile Industries': { color: '#2563EB', soft: '#DBEAFE', shortTitle: 'Cotton Textiles', icon: 'shirt' },
  'Iron and Steel Plants': { color: '#BE123C', soft: '#FFE4E6', shortTitle: 'Steel Plants', icon: 'factory' },
  'Software Technology Parks': { color: '#0F766E', soft: '#CCFBF1', shortTitle: 'Software Parks', icon: 'laptop' },
  'Major Sea Ports': { color: '#0369A1', soft: '#E0F2FE', shortTitle: 'Sea Ports', icon: 'anchor' },
  'International Airports': { color: '#9333EA', soft: '#F3E8FF', shortTitle: 'Airports', icon: 'plane' }
};

export function styleFor(subGroup) {
  return SUB_GROUP_STYLES[subGroup] || { color: '#0F766E', soft: '#CCFBF1', shortTitle: 'Locations', icon: 'pin' };
}

export function svgIcon(name, size = 18) {
  const path = ICONS[name] || ICONS.pin;
  return `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${path}</svg>`;
}
