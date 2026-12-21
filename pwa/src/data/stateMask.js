// Pixel-accurate 33-region India border mask (800x943 RGBA PNG, R = stateId, A = 255)
// Mirrors IndiaStateMask.kt exactly — includes 28 states + Ladakh, J&K, Delhi, Andaman & Nicobar, Lakshadweep.

export const MASK_W = 800;
export const MASK_H = 943;

export const ID_DELHI = 7;
export const ID_ANDAMAN_NICOBAR = 32;
export const ID_LAKSHADWEEP = 33;

export const STATE_NAMES = {
  1: 'Ladakh',
  2: 'Jammu & Kashmir',
  3: 'Himachal Pradesh',
  4: 'Punjab',
  5: 'Uttarakhand',
  6: 'Haryana',
  7: 'Delhi',
  8: 'Rajasthan',
  9: 'Uttar Pradesh',
  10: 'Bihar',
  11: 'Sikkim',
  12: 'Assam',
  13: 'Arunachal Pradesh',
  14: 'Nagaland',
  15: 'Manipur',
  16: 'Mizoram',
  17: 'Tripura',
  18: 'Meghalaya',
  19: 'West Bengal',
  20: 'Jharkhand',
  21: 'Odisha',
  22: 'Chhattisgarh',
  23: 'Madhya Pradesh',
  24: 'Gujarat',
  25: 'Maharashtra',
  26: 'Telangana',
  27: 'Andhra Pradesh',
  28: 'Goa',
  29: 'Karnataka',
  30: 'Kerala',
  31: 'Tamil Nadu',
  32: 'Andaman & Nicobar',
  33: 'Lakshadweep'
};

export const STATE_SHORT_NAMES = {
  1: 'Ladakh',
  2: 'J&K',
  3: 'HP',
  4: 'Punjab',
  5: 'UK',
  6: 'Haryana',
  7: 'Delhi',
  8: 'Rajasthan',
  9: 'UP',
  10: 'Bihar',
  11: 'Sikkim',
  12: 'Assam',
  13: 'Arunachal',
  14: 'Nagaland',
  15: 'Manipur',
  16: 'Mizoram',
  17: 'Tripura',
  18: 'Meghalaya',
  19: 'West Bengal',
  20: 'Jharkhand',
  21: 'Odisha',
  22: 'Chhattisgarh',
  23: 'MP',
  24: 'Gujarat',
  25: 'Maharashtra',
  26: 'Telangana',
  27: 'AP',
  28: 'Goa',
  29: 'Karnataka',
  30: 'Kerala',
  31: 'Tamil Nadu',
  32: 'A&N Islands',
  33: 'Lakshadweep'
};

export const STATE_CENTER_COORDS = {
  1: [31.2, 8.1],
  2: [24.8, 12.2],
  3: [32.4, 17.9],
  4: [26.4, 21.3],
  5: [38.9, 23.5],
  6: [29.3, 26.4],
  7: [32.1, 28.4],
  8: [20.9, 34.7],
  9: [43.7, 33.5],
  10: [60.4, 37.2],
  11: [69.6, 30.9],
  12: [84.3, 33.8],
  13: [89.9, 28.1],
  14: [89.9, 34.5],
  15: [88.4, 38.8],
  16: [85.3, 43.4],
  17: [81.5, 42.2],
  18: [79.5, 36.8],
  19: [67.8, 44.5],
  20: [60.5, 43.6],
  21: [57.0, 53.5],
  22: [48.7, 51.4],
  23: [35.8, 44.4],
  24: [13.0, 46.6],
  25: [28.2, 57.1],
  26: [38.4, 62.4],
  27: [41.7, 68.6],
  28: [20.9, 69.8],
  29: [28.3, 71.9],
  30: [28.8, 85.2],
  31: [36.3, 83.5],
  32: [89.9, 84.7],
  33: [16.2, 86.5]
};

export const PRODUCER_STATES_BY_POINT_ID = {
  geo_agri_sugarcane: [9],
  geo_agri_tea: [12],
  geo_agri_coffee: [29],
  geo_agri_rubber: [30],
  geo_agri_cotton: [24, 25],
  geo_agri_jute: [19]
};

export const COVERED_STATES_BY_BRUSH_ID = {
  geo_soil_forest: [1, 2, 3, 5, 11, 13],
  geo_soil_alluvial: [4, 9, 10, 19, 12, 24],
  geo_soil_red_yellow: [20, 21, 22, 27, 31],
  geo_soil_black: [25, 23, 24],
  geo_soil_laterite: [28, 29, 30, 18],
  geo_soil_arid: [8],
  geo_agri_rice: [19, 10, 21, 22, 12, 27, 31],
  geo_agri_wheat: [4, 6, 9, 23]
};

export const AREA_BRUSH_BELTS_BY_POINT_ID = {
  geo_soil_forest: [
    { w: 9.5, pts: [[22.5, 8.5], [30.0, 10.5], [34.5, 17.5], [38.8, 23.2]] },
    { w: 7.5, pts: [[25.2, 12.8], [32.0, 18.0]] },
    { w: 4.2, pts: [[69.5, 30.5], [69.8, 32.0]] },
    { w: 5.8, pts: [[81.5, 29.8], [88.5, 27.2], [94.8, 26.5]] }
  ],
  geo_soil_alluvial: [
    { w: 9.0, pts: [[24.0, 21.0], [32.0, 27.8], [43.0, 33.5], [58.0, 36.8], [68.0, 40.5], [69.5, 47.0]] },
    { w: 5.0, pts: [[75.5, 34.2], [84.0, 33.2], [92.2, 30.5]] },
    { w: 5.2, pts: [[16.8, 44.8], [17.5, 51.2]] },
    { w: 4.2, pts: [[63.5, 54.0], [51.5, 63.0], [43.0, 76.0], [40.0, 85.0]] }
  ],
  geo_soil_red_yellow: [
    { w: 9.5, pts: [[58.0, 46.5], [53.0, 52.5], [48.0, 57.5]] },
    { w: 8.0, pts: [[42.0, 68.0], [37.0, 78.0], [34.5, 86.0]] },
    { w: 6.5, pts: [[79.0, 37.5], [86.5, 39.5], [86.0, 45.5]] }
  ],
  geo_soil_black: [
    { w: 11.0, pts: [[21.5, 56.5], [29.5, 56.5], [36.0, 55.2]] },
    { w: 8.5, pts: [[24.5, 62.5], [31.0, 63.0]] },
    { w: 7.5, pts: [[26.5, 46.0], [34.5, 46.5]] },
    { w: 6.0, pts: [[9.8, 48.5], [14.5, 49.0]] }
  ],
  geo_soil_laterite: [
    { w: 4.6, pts: [[19.5, 65.0], [22.0, 71.5], [25.6, 78.0], [29.5, 86.0]] },
    { w: 4.2, pts: [[76.2, 36.8], [81.5, 36.8]] },
    { w: 4.5, pts: [[60.5, 51.5], [56.5, 55.5]] }
  ],
  geo_soil_arid: [
    { w: 9.2, pts: [[9.5, 32.0], [15.2, 32.0], [15.0, 37.8], [10.5, 37.5]] }
  ],
  geo_agri_rice: [
    { w: 9.5, pts: [[51.5, 35.5], [60.0, 37.5], [67.5, 42.0], [68.5, 47.5]] },
    { w: 10.0, pts: [[59.5, 49.0], [53.0, 52.5], [47.5, 56.5]] },
    { w: 5.8, pts: [[53.0, 61.5], [45.0, 67.5], [42.0, 79.0], [39.0, 86.0]] },
    { w: 5.2, pts: [[75.5, 34.2], [84.0, 33.2], [92.2, 30.5]] }
  ],
  geo_agri_wheat: [
    { w: 8.5, pts: [[24.8, 20.5], [29.0, 25.5], [34.5, 29.8], [40.5, 34.2]] },
    { w: 9.0, pts: [[32.5, 37.0], [38.5, 38.5], [36.0, 43.0]] }
  ]
};

export const AREA_COLOR_BY_POINT_ID = {
  geo_soil_forest: [46, 125, 50, 170],
  geo_soil_alluvial: [13, 148, 136, 170],
  geo_soil_red_yellow: [234, 88, 12, 170],
  geo_soil_black: [51, 65, 85, 172],
  geo_soil_laterite: [219, 39, 119, 170],
  geo_soil_arid: [234, 179, 8, 184],
  geo_agri_rice: [249, 115, 22, 170],
  geo_agri_wheat: [22, 163, 74, 170],
  geo_agri_sugarcane: [124, 58, 237, 155],
  geo_agri_tea: [159, 18, 57, 155],
  geo_agri_coffee: [217, 119, 6, 155],
  geo_agri_rubber: [22, 163, 74, 155],
  geo_agri_cotton: [202, 138, 4, 155],
  geo_agri_jute: [15, 118, 110, 155]
};

export function hexToRgba(hex, alpha = 155) {
  const clean = hex.replace('#', '');
  const r = parseInt(clean.slice(0, 2), 16);
  const g = parseInt(clean.slice(2, 4), 16);
  const b = parseInt(clean.slice(4, 6), 16);
  return [r, g, b, alpha];
}

export function requiredStateCount(pointId) {
  return (PRODUCER_STATES_BY_POINT_ID[pointId] || []).length || 1;
}

export function getInteractionMode(pt) {
  if (pt.subGroup === 'Major Soil Types' || pt.subGroup === 'Major Crop Areas') return 'BRUSH_AREA';
  if (pt.subGroup === 'Major Producer States') return 'STATE_SELECT';
  return 'PIN_DROP';
}

export function isIdentifyOnlyPoint(pt) {
  return (
    pt.subGroup === 'Major Soil Types' ||
    pt.subGroup === 'Major Crop Areas' ||
    pt.subGroup === 'Major Producer States' ||
    pt.subGroup === 'Iron Ore Mines' ||
    pt.subGroup === 'Coal Mines' ||
    pt.subGroup === 'Oil Fields'
  );
}

export function supportsBothModes(pt) {
  return pt.subject === 'History';
}

export function shortNameOf(pt) {
  return pt.name.split(' (')[0].trim();
}

export function brushRegionHint(pointId) {
  const map = {
    geo_soil_forest: 'Northern Himalayas, Sikkim & Arunachal Pradesh',
    geo_soil_alluvial: 'Northern Indo-Gangetic Plains, Assam & East Coast deltas',
    geo_soil_red_yellow: 'Odisha, Chhattisgarh, Tamil Nadu & North-East hills',
    geo_soil_black: 'Deccan plateau — Maharashtra, MP & Gujarat',
    geo_soil_laterite: 'Western Ghats coast, Meghalaya & parts of Odisha',
    geo_soil_arid: 'Western desert region of Rajasthan',
    geo_agri_rice: 'Eastern plains, Odisha, coastal belts & Assam',
    geo_agri_wheat: 'Punjab, Haryana, Western UP & Northern MP'
  };
  return map[pointId] || 'Look at the main agricultural/soil belt in India';
}

let stateGrid = null;
let loadPromise = null;
const overlayCache = new Map();
const brushCache = new Map();

export function isMaskReady() {
  return stateGrid !== null;
}

export function loadStateMask(src = './assets/india_state_mask.png') {
  if (stateGrid) return Promise.resolve(stateGrid);
  if (loadPromise) return loadPromise;
  loadPromise = new Promise((resolve) => {
    const img = new Image();
    img.onload = () => {
      const c = document.createElement('canvas');
      c.width = MASK_W;
      c.height = MASK_H;
      const ctx = c.getContext('2d', { willReadFrequently: true });
      ctx.drawImage(img, 0, 0, MASK_W, MASK_H);
      const data = ctx.getImageData(0, 0, MASK_W, MASK_H).data;
      const grid = new Uint8Array(MASK_W * MASK_H);
      for (let i = 0; i < MASK_W * MASK_H; i++) {
        const a = data[i * 4 + 3];
        if (a > 128) {
          const sid = data[i * 4];
          if (sid >= 1 && sid <= 33) grid[i] = sid;
        }
      }
      stateGrid = grid;
      resolve(grid);
    };
    img.onerror = () => resolve(null);
    img.src = src;
  });
  return loadPromise;
}

export function stateIdAt(normX, normY) {
  // Forgiving thumb-tap zones for Lakshadweep, Andaman & Nicobar, and Delhi
  if (normX >= 11.4 && normX <= 21.2 && normY >= 80.0 && normY <= 93.2) return ID_LAKSHADWEEP;
  if (normX >= 85.8 && normX <= 95.0 && normY >= 76.2 && normY <= 95.5) return ID_ANDAMAN_NICOBAR;
  if (Math.hypot(normX - 32.1, normY - 28.4) <= 2.1) return ID_DELHI;

  if (!stateGrid) return 0;
  const x = Math.max(0, Math.min(MASK_W - 1, Math.floor((normX / 100) * MASK_W)));
  const y = Math.max(0, Math.min(MASK_H - 1, Math.floor((normY / 100) * MASK_H)));
  return stateGrid[y * MASK_W + x];
}

export function buildStateOverlayCanvas(stateColors) {
  if (!stateGrid) return null;
  const entries = Object.entries(stateColors).map(([k, v]) => [Number(k), v]);
  if (entries.length === 0) return null;

  const key = entries
    .slice()
    .sort((a, b) => a[0] - b[0])
    .map(([k, v]) => `${k}:${v.join('.')}`)
    .join('|');
  if (overlayCache.has(key)) return overlayCache.get(key);

  const colorMap = new Array(34).fill(null);
  const borderMap = new Array(34).fill(null);
  for (const [sid, rgba] of entries) {
    colorMap[sid] = rgba;
    borderMap[sid] = [
      Math.round(rgba[0] * 0.52),
      Math.round(rgba[1] * 0.52),
      Math.round(rgba[2] * 0.52),
      235
    ];
  }

  const c = document.createElement('canvas');
  c.width = MASK_W;
  c.height = MASK_H;
  const ctx = c.getContext('2d');
  const imgData = ctx.createImageData(MASK_W, MASK_H);
  const out = imgData.data;

  for (let y = 0; y < MASK_H; y++) {
    const rowOff = y * MASK_W;
    for (let x = 0; x < MASK_W; x++) {
      const idx = rowOff + x;
      const sid = stateGrid[idx];
      if (!sid) continue;
      const fill = colorMap[sid];
      if (!fill) continue;
      const isEdge =
        x <= 1 || x >= MASK_W - 2 || y <= 1 || y >= MASK_H - 2 ||
        stateGrid[idx - 1] !== sid ||
        stateGrid[idx + 1] !== sid ||
        stateGrid[idx - MASK_W] !== sid ||
        stateGrid[idx + MASK_W] !== sid ||
        stateGrid[idx - 2] !== sid ||
        stateGrid[idx + 2] !== sid ||
        stateGrid[idx - MASK_W * 2] !== sid ||
        stateGrid[idx + MASK_W * 2] !== sid;
      const px = isEdge ? borderMap[sid] : fill;
      const o = idx * 4;
      out[o] = px[0];
      out[o + 1] = px[1];
      out[o + 2] = px[2];
      out[o + 3] = px[3];
    }
  }
  ctx.putImageData(imgData, 0, 0);
  if (overlayCache.size >= 6) overlayCache.delete(overlayCache.keys().next().value);
  overlayCache.set(key, c);
  return c;
}

export function buildClippedBrushCanvas(pointId, overrideRgba = null) {
  if (!stateGrid) return null;
  const belts = AREA_BRUSH_BELTS_BY_POINT_ID[pointId];
  const rgba = overrideRgba || AREA_COLOR_BY_POINT_ID[pointId];
  if (!belts || !rgba) return null;

  const key = `${pointId}:${rgba.join('.')}`;
  if (brushCache.has(key)) return brushCache.get(key);

  const c = document.createElement('canvas');
  c.width = MASK_W;
  c.height = MASK_H;
  const ctx = c.getContext('2d', { willReadFrequently: true });
  ctx.lineCap = 'round';
  ctx.lineJoin = 'round';
  ctx.strokeStyle = `rgba(${rgba[0]}, ${rgba[1]}, ${rgba[2]}, ${(rgba[3] / 255).toFixed(3)})`;

  for (const belt of belts) {
    if (!belt.pts.length) continue;
    ctx.lineWidth = (belt.w / 100) * MASK_W;
    ctx.beginPath();
    belt.pts.forEach(([nx, ny], i) => {
      const px = (nx / 100) * MASK_W;
      const py = (ny / 100) * MASK_H;
      if (i === 0) ctx.moveTo(px, py);
      else ctx.lineTo(px, py);
    });
    if (belt.pts.length === 1) {
      const [nx, ny] = belt.pts[0];
      ctx.lineTo((nx / 100) * MASK_W + 0.1, (ny / 100) * MASK_H);
    }
    ctx.stroke();
  }

  // Clip strictly inside India's landmass (exclude ocean & Lakshadweep)
  const imgData = ctx.getImageData(0, 0, MASK_W, MASK_H);
  const data = imgData.data;
  for (let i = 0; i < MASK_W * MASK_H; i++) {
    const sid = stateGrid[i];
    if (sid === 0 || sid === ID_LAKSHADWEEP) {
      data[i * 4 + 3] = 0;
    }
  }
  ctx.putImageData(imgData, 0, 0);

  if (brushCache.size >= 8) brushCache.delete(brushCache.keys().next().value);
  brushCache.set(key, c);
  return c;
}

function distToSegment(px, py, ax, ay, bx, by) {
  const dx = bx - ax;
  const dy = by - ay;
  const lenSq = dx * dx + dy * dy;
  if (lenSq < 1e-5) return Math.hypot(px - ax, py - ay);
  const t = Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / lenSq));
  return Math.hypot(px - (ax + t * dx), py - (ay + t * dy));
}

function isPointNearAnyBelt(px, py, belts, marginPct) {
  for (const belt of belts) {
    const maxDist = belt.w * 0.5 + marginPct;
    const pts = belt.pts;
    if (pts.length === 1) {
      if (Math.hypot(px - pts[0][0], py - pts[0][1]) <= maxDist) return true;
    } else {
      for (let i = 0; i < pts.length - 1; i++) {
        if (distToSegment(px, py, pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1]) <= maxDist) {
          return true;
        }
      }
    }
  }
  return false;
}

export function evaluateBrushPoints(flatPoints, pointId) {
  const belts = AREA_BRUSH_BELTS_BY_POINT_ID[pointId];
  if (!belts || flatPoints.length < 4) return { isCorrect: false, insidePct: 0 };
  let inside = 0;
  for (const [px, py] of flatPoints) {
    if (isPointNearAnyBelt(px, py, belts, 2.8)) inside++;
  }
  const insidePct = Math.round((inside * 100) / flatPoints.length);
  return { isCorrect: insidePct >= 52, insidePct };
}

export function evaluateSelectedStates(selectedIds, pointId) {
  const valid = PRODUCER_STATES_BY_POINT_ID[pointId] || [];
  if (selectedIds.size !== valid.length) return false;
  return valid.every((id) => selectedIds.has(id));
}
