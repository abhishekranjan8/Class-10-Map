import { IndiaMapCanvas } from './mapCanvas.js';
import {
  STATE_NAMES,
  brushRegionHint,
  evaluateBrushPoints,
  evaluateSelectedStates,
  getInteractionMode,
  isIdentifyOnlyPoint,
  loadStateMask,
  requiredStateCount,
  shortNameOf,
  supportsBothModes
} from './data/stateMask.js';
import { hintText, isAnswerMatch, placeholderText, promptTitle } from './data/answerMatcher.js';
import { styleFor, svgIcon } from './data/subGroups.js';
import { Sound, setSoundEnabled } from './data/soundEffects.js';
import { OFFICIAL_CURRICULUM_HTML } from './data/officialCurriculum.js';

const STORAGE_KEY = 'pinpoint_sst_state_v1';
const DISCLAIMER_TEXT =
  'Disclaimer: This app is an independent educational tool created solely to help students and learners practice map work. It is not affiliated with, endorsed by, or connected to any government body, examination board, or official organization.';
const DISCLAIMER_CHECK_TEXT =
  'I have read and understood the disclaimer above and agree to use this app for educational practice only.';

const TOLERANCE_MAP = {
  EASY: { label: 'Easy (5.0%)', pct: 5.0 },
  MEDIUM: { label: 'Medium (3.5%)', pct: 3.5 },
  STRICT: { label: 'Strict (2.2%)', pct: 2.2 }
};

const DEFAULT_PREFS = {
  studentName: '',
  disclaimerAccepted: false,
  themeMode: 'SYSTEM', // SYSTEM | LIGHT | DARK
  pinPointingMode: 'CENTER_CROSSHAIR', // CENTER_CROSSHAIR | HOLD_TO_PIN
  hitRadiusLevel: 'MEDIUM', // EASY | MEDIUM | STRICT
  defaultShowLabels: true,
  showQuizTimer: true,
  soundEnabled: true,
  mistakes: [], // array of point ids
  mastery: {}, // { [chapter]: { correct, attempts } }
  totalAnswered: 0,
  totalCorrect: 0,
  bestStreak: 0
};

function loadPrefs() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return { ...DEFAULT_PREFS };
    const parsed = JSON.parse(raw);
    return {
      ...DEFAULT_PREFS,
      ...parsed,
      mistakes: Array.isArray(parsed.mistakes) ? parsed.mistakes : [],
      mastery: parsed.mastery && typeof parsed.mastery === 'object' ? parsed.mastery : {}
    };
  } catch {
    return { ...DEFAULT_PREFS };
  }
}

function savePrefs() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(app.prefs));
  } catch {
    // Ignore storage quota errors cleanly
  }
}

function esc(v) {
  return String(v ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function shuffle(arr) {
  const copy = arr.slice();
  for (let i = copy.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [copy[i], copy[j]] = [copy[j], copy[i]];
  }
  return copy;
}

function formatTime(sec) {
  const m = Math.floor(sec / 60);
  const s = sec % 60;
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
}

function uiIcon(name, size = 20) {
  const icons = {
    home: '<path d="M3 10.5 12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"/>',
    map: '<path d="M9 18l-6 3V6l6-3 6 3 6-3v15l-6 3-6-3z"/><path d="M9 3v15m6-12v15"/>',
    quiz: '<path d="M9 11l3 3 8-8"/><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"/>',
    bookmark: '<path d="M6 4h12a1 1 0 0 1 1 1v16l-7-4-7 4V5a1 1 0 0 1 1-1z"/>',
    settings: '<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-4 0v-.09a1.65 1.65 0 0 0-1-1.51 1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1 0-4h.09a1.65 1.65 0 0 0 1.51-1 1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33h0a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 1 1.51h0a1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82v0a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/>',
    back: '<path d="M19 12H5m6-7-7 7 7 7"/>',
    search: '<circle cx="11" cy="11" r="7"/><path d="m21 21-4.35-4.35"/>',
    close: '<path d="M18 6 6 18M6 6l12 12"/>',
    chevronDown: '<path d="m6 9 6 6 6-6"/>',
    chevronRight: '<path d="m9 18 6-6-6-6"/>',
    chevronLeft: '<path d="m15 18-6-6 6-6"/>',
    check: '<path d="m20 6-11 11-5-5"/>',
    info: '<circle cx="12" cy="12" r="9"/><path d="M12 16v-4m0-4h.01"/>',
    hint: '<path d="M9 18h6m-5 3h4M12 2a7 7 0 0 0-4 12.7c.7.6 1 1.4 1 2.3h6c0-.9.3-1.7 1-2.3A7 7 0 0 0 12 2z"/>',
    skip: '<path d="m5 4 10 8-10 8V4z"/><path d="M19 5v14"/>',
    reset: '<path d="M3 12a9 9 0 1 0 3-6.7L3 8"/><path d="M3 3v5h5"/>',
    tag: '<path d="M20.59 13.41 13.42 20.58a2 2 0 0 1-2.83 0L2 12V2h10l8.59 8.59a2 2 0 0 1 0 2.82z"/><circle cx="7" cy="7" r="1.5"/>',
    undo: '<path d="M3 7v6h6"/><path d="M3 13a9 9 0 1 0 3-6.7L3 9"/>',
    trash: '<path d="M3 6h18M8 6V4h8v2m-1 0v14a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2V6"/>',
    doc: '<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6M8 13h8M8 17h6"/>',
    download: '<path d="M12 3v12m0 0-4-4m4 4 4-4M4 17v2a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-2"/>',
    play: '<path d="M6 4l14 8-14 8V4z"/>',
    target: '<circle cx="12" cy="12" r="8"/><circle cx="12" cy="12" r="3"/><path d="M12 2v3m0 14v3M2 12h3m14 0h3"/>',
    alert: '<path d="M10.29 3.86 1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><path d="M12 9v4m0 4h.01"/>'
  };
  return `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${icons[name] || ''}</svg>`;
}

const appEl = document.getElementById('app');
const modalRoot = document.getElementById('modal-root');
const toastEl = document.getElementById('toast');
const splashEl = document.getElementById('splash');
const splashStatusEl = document.getElementById('splash-status');
const updateBannerEl = document.getElementById('update-banner');

let toastTimer = null;
function showToast(msg) {
  toastEl.textContent = msg;
  toastEl.hidden = false;
  if (toastTimer) clearTimeout(toastTimer);
  toastTimer = setTimeout(() => {
    toastEl.hidden = true;
  }, 2400);
}

const app = {
  prefs: loadPrefs(),
  points: [],
  chapters: [], // grouped array
  subGroups: [],
  tab: 'home', // home | maps | quiz | mistakes | settings
  scrollByTab: { home: 0, maps: 0, quiz: 0, mistakes: 0, settings: 0 },
  searchQuery: '',
  mapsFilter: 'All', // All | History | Geography
  expandedChapters: new Set(['Nationalism in India']),
  expandedSettingsInfo: new Set(),

  // Explore map state
  explore: null, // { points, filterSubGroup, selectedId, showLabels, labelTitle, tappedStateId }
  mapInstance: null,

  // Quiz setup state
  quizSetup: {
    mode: 'PRACTICE', // PRACTICE | TEST
    style: 'CBSE', // CBSE | LOCATE | IDENTIFY
    scope: 'FULL', // SUBGROUP | CHAPTER | MULTI | FULL | MISTAKES
    selectedSubGroup: 'Congress Sessions',
    selectedChapter: 'Nationalism in India',
    selectedMultiChapters: new Set(['Nationalism in India']),
    shuffle: true
  },

  // Active quiz session state
  quiz: null,
  summary: null,
  quizTimerId: null,

  // PWA install & update state
  deferredInstallPrompt: null,
  waitingWorker: null
};

// Apply theme cleanly
function applyTheme() {
  const mode = app.prefs.themeMode;
  let isDark = false;
  if (mode === 'DARK') isDark = true;
  else if (mode === 'SYSTEM') {
    isDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
  }
  document.documentElement.setAttribute('data-theme', isDark ? 'dark' : 'light');
  const meta = document.querySelector('meta[name="theme-color"]');
  if (meta) meta.setAttribute('content', isDark ? '#0B1220' : '#0F2D4A');
  app.mapInstance?.setState({ isDark });
}

if (window.matchMedia) {
  window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', () => {
    if (app.prefs.themeMode === 'SYSTEM') applyTheme();
  });
}

function buildCatalog() {
  const chapterMap = new Map();
  const sgMap = new Map();
  for (const pt of app.points) {
    if (!chapterMap.has(pt.chapter)) {
      chapterMap.set(pt.chapter, { chapter: pt.chapter, subject: pt.subject, points: [], subGroups: [] });
    }
    const ch = chapterMap.get(pt.chapter);
    ch.points.push(pt);
    let sg = ch.subGroups.find((g) => g.name === pt.subGroup);
    if (!sg) {
      sg = { name: pt.subGroup, chapter: pt.chapter, subject: pt.subject, taskType: pt.taskType, points: [] };
      ch.subGroups.push(sg);
    }
    sg.points.push(pt);

    if (!sgMap.has(pt.subGroup)) {
      sgMap.set(pt.subGroup, sg);
    }
  }
  app.chapters = Array.from(chapterMap.values());
  app.subGroups = Array.from(sgMap.values());
}

function getTolerancePct() {
  return (TOLERANCE_MAP[app.prefs.hitRadiusLevel] || TOLERANCE_MAP.MEDIUM).pct;
}

function saveScroll() {
  const sc = appEl.querySelector('.scroll-body');
  if (sc && !app.explore && !app.quiz && !app.summary) {
    app.scrollByTab[app.tab] = sc.scrollTop;
  }
}

function restoreScroll() {
  const sc = appEl.querySelector('.scroll-body');
  if (sc) sc.scrollTop = app.scrollByTab[app.tab] || 0;
}

function destroyMap() {
  if (app.mapInstance) {
    app.mapInstance.destroy();
    app.mapInstance = null;
  }
  document.body.classList.remove('map-open');
}

function stopQuizTimer() {
  if (app.quizTimerId) {
    clearInterval(app.quizTimerId);
    app.quizTimerId = null;
  }
}

function setTab(tab) {
  if (app.tab === tab && !app.explore && !app.quiz && !app.summary) return;
  Sound.nav();
  saveScroll();
  destroyMap();
  stopQuizTimer();
  app.explore = null;
  app.quiz = null;
  app.summary = null;
  app.tab = tab;
  render();
  restoreScroll();
}

function renderBottomNav() {
  const items = [
    { id: 'home', label: 'Home', icon: 'home' },
    { id: 'maps', label: 'Maps', icon: 'map' },
    { id: 'quiz', label: 'Quiz', icon: 'quiz' },
    { id: 'mistakes', label: 'Mistakes', icon: 'bookmark', badge: app.prefs.mistakes.length },
    { id: 'settings', label: 'Settings', icon: 'settings' }
  ];
  return `
    <nav class="bottom-nav" aria-label="Main navigation">
      ${items
        .map(
          (it) => `
        <button class="nav-item ${app.tab === it.id ? 'active' : ''}" data-nav="${it.id}" aria-current="${app.tab === it.id ? 'page' : 'false'}">
          ${uiIcon(it.icon, 21)}
          <span>${it.label}</span>
          ${it.badge ? `<span class="nav-badge">${it.badge > 99 ? '99+' : it.badge}</span>` : ''}
        </button>`
        )
        .join('')}
    </nav>`;
}

// ========== HOME SCREEN ==========
function renderHome() {
  const name = app.prefs.studentName.trim();
  const acc = app.prefs.totalAnswered > 0 ? Math.round((app.prefs.totalCorrect / app.prefs.totalAnswered) * 100) : 0;
  const q = app.searchQuery.trim().toLowerCase();
  const matches = q
    ? app.points
        .filter(
          (p) =>
            p.name.toLowerCase().includes(q) ||
            p.state.toLowerCase().includes(q) ||
            p.subGroup.toLowerCase().includes(q) ||
            p.chapter.toLowerCase().includes(q)
        )
        .slice(0, 8)
    : [];

  const histGroups = app.subGroups.filter((g) => g.subject === 'History');
  const geoGroups = app.subGroups.filter((g) => g.subject === 'Geography');

  return `
    <div class="screen">
      <div class="scroll-body">
        <div class="hero-card">
          <div class="hero-top">
            <div>
              <div class="hero-eyebrow">CBSE Class 10 SST</div>
              <h1 class="hero-title">${name ? `Hi, ${esc(name)}` : 'PinPoint SST'}</h1>
              <p class="hero-sub">Interactive 4K offline map practice</p>
            </div>
            <div class="hero-avatar">
              <img src="./icons/icon-192.png" alt="PinPoint SST">
            </div>
          </div>
          <div class="hero-stats">
            <div class="hero-stat">
              <div class="hero-stat-val">${app.points.length}</div>
              <div class="hero-stat-lbl">Map Points</div>
            </div>
            <div class="hero-stat">
              <div class="hero-stat-val">${app.chapters.length}</div>
              <div class="hero-stat-lbl">Chapters</div>
            </div>
            <div class="hero-stat">
              <div class="hero-stat-val">${app.prefs.totalAnswered ? `${acc}%` : '—'}</div>
              <div class="hero-stat-lbl">Accuracy</div>
            </div>
          </div>
          <div class="offline-pill">
            <span class="offline-dot"></span>
            <span>${navigator.onLine ? 'Offline-ready • Cached locally' : 'Offline Mode • Works in Airplane Mode'}</span>
          </div>
        </div>

        <div class="search-box">
          ${uiIcon('search', 18)}
          <input id="home-search" type="search" placeholder="Search city, dam, port, mine, state…" value="${esc(app.searchQuery)}" autocomplete="off">
          ${app.searchQuery ? `<button class="icon-btn" id="clear-search" aria-label="Clear search">${uiIcon('close', 18)}</button>` : ''}
        </div>

        ${
          q
            ? `<div class="search-results">
                ${
                  matches.length
                    ? matches
                        .map((p) => {
                          const st = styleFor(p.subGroup);
                          return `<button class="search-row" data-open-point="${esc(p.id)}">
                            <span class="icon-chip" style="background:${st.soft};color:${st.color}">${svgIcon(st.icon, 18)}</span>
                            <div style="flex:1;min-width:0">
                              <div style="font-size:14px;font-weight:700;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${esc(p.name)}</div>
                              <div style="font-size:11.5px;color:var(--text-muted)">${esc(p.state)} • ${esc(st.shortTitle)}</div>
                            </div>
                            ${uiIcon('chevronRight', 16)}
                          </button>`;
                        })
                        .join('')
                    : `<div style="padding:14px;text-align:center;font-size:13px;color:var(--text-muted)">No locations match “${esc(app.searchQuery)}”.</div>`
                }
              </div>`
            : ''
        }

        <div class="section-head"><h2 class="section-title">Quick Actions</h2></div>
        <div class="action-grid">
          <button class="action-card" data-quick="practice">
            <span class="icon-chip" style="background:#DBEAFE;color:#1D4ED8">${uiIcon('target', 20)}</span>
            <div><div class="action-label">Quick Practice</div><div class="action-sub">Full syllabus</div></div>
          </button>
          <button class="action-card" data-quick="explore_all">
            <span class="icon-chip" style="background:#CCFBF1;color:#0F766E">${uiIcon('map', 20)}</span>
            <div><div class="action-label">Explore Map</div><div class="action-sub">All ${app.points.length} locations</div></div>
          </button>
          <button class="action-card" data-quick="curriculum">
            <span class="icon-chip" style="background:#FEF3C7;color:#B45309">${uiIcon('doc', 20)}</span>
            <div><div class="action-label">Syllabus Sheet</div><div class="action-sub">Official CBSE pp. 7–8</div></div>
          </button>
          <button class="action-card" data-quick="mistakes">
            <span class="icon-chip" style="background:#FEE2E2;color:#DC2626">${uiIcon('bookmark', 20)}</span>
            <div><div class="action-label">Mistake Bank</div><div class="action-sub">${app.prefs.mistakes.length} saved</div></div>
          </button>
        </div>

        <div class="section-head">
          <h2 class="section-title">History</h2>
          <span class="section-meta">${histGroups.reduce((s, g) => s + g.points.length, 0)} points</span>
        </div>
        <div class="topic-grid">
          ${histGroups.map(renderTopicCard).join('')}
        </div>

        <div class="section-head">
          <h2 class="section-title">Geography</h2>
          <span class="section-meta">${geoGroups.reduce((s, g) => s + g.points.length, 0)} points</span>
        </div>
        <div class="topic-grid">
          ${geoGroups.map(renderTopicCard).join('')}
        </div>
      </div>
      ${renderBottomNav()}
    </div>`;
}

function renderTopicCard(g) {
  const st = styleFor(g.name);
  return `
    <button class="topic-card" data-explore-sg="${esc(g.name)}">
      <div class="topic-top">
        <span class="icon-chip" style="background:${st.soft};color:${st.color}">${svgIcon(st.icon, 19)}</span>
        <span class="topic-count">${g.points.length} pts</span>
      </div>
      <div>
        <div class="topic-name">${esc(st.shortTitle)}</div>
        <div class="topic-chapter">${esc(g.chapter)}</div>
      </div>
    </button>`;
}

// ========== MAPS & SYLLABUS SCREEN ==========
function renderMaps() {
  const filtered = app.chapters.filter((ch) => app.mapsFilter === 'All' || ch.subject === app.mapsFilter);
  return `
    <div class="screen">
      <div class="topbar">
        <div class="topbar-title-wrap">
          <h1 class="topbar-title">Maps & Syllabus</h1>
          <div class="topbar-sub">${app.points.length} official CBSE locations</div>
        </div>
        <button class="btn btn-soft btn-sm" id="open-curriculum-btn">${uiIcon('doc', 16)} Official</button>
      </div>
      <div class="scroll-body" style="padding-top:10px">
        <div class="chip-row">
          ${['All', 'History', 'Geography']
            .map(
              (f) =>
                `<button class="chip ${app.mapsFilter === f ? 'active' : ''}" data-maps-filter="${f}">${f}</button>`
            )
            .join('')}
        </div>

        ${filtered
          .map((ch) => {
            const expanded = app.expandedChapters.has(ch.chapter);
            const m = app.prefs.mastery[ch.chapter];
            const mTxt = m && m.attempts ? `${Math.round((m.correct / m.attempts) * 100)}% mastery` : `${ch.points.length} points`;
            return `
              <div class="chapter-card">
                <button class="chapter-head" data-toggle-chapter="${esc(ch.chapter)}" aria-expanded="${expanded}">
                  <span class="icon-chip" style="background:${ch.subject === 'History' ? '#FEE2E2' : '#DCFCE7'};color:${ch.subject === 'History' ? '#DC2626' : '#15803D'}">
                    ${svgIcon(ch.subject === 'History' ? 'scroll' : 'layers', 19)}
                  </span>
                  <div style="flex:1;min-width:0">
                    <div style="font-size:14.5px;font-weight:800">${esc(ch.chapter)}</div>
                    <div style="font-size:11.5px;color:var(--text-muted)">${esc(ch.subject)} • ${mTxt}</div>
                  </div>
                  ${uiIcon(expanded ? 'chevronDown' : 'chevronRight', 18)}
                </button>
                ${
                  expanded
                    ? `<div class="chapter-body">
                        <div style="display:flex;gap:8px;padding:0 2px 4px">
                          <button class="btn btn-soft btn-sm" style="flex:1" data-explore-chapter="${esc(ch.chapter)}">${uiIcon('map', 15)} View Chapter</button>
                          <button class="btn btn-primary btn-sm" style="flex:1" data-quiz-chapter="${esc(ch.chapter)}">${uiIcon('play', 15)} Quiz Chapter</button>
                        </div>
                        ${ch.subGroups
                          .map((sg) => {
                            const st = styleFor(sg.name);
                            const idOnly = isIdentifyOnlyPoint(sg.points[0]);
                            return `
                              <div class="subgroup-row">
                                <span class="icon-chip" style="width:34px;height:34px;border-radius:10px;background:${st.soft};color:${st.color}">${svgIcon(st.icon, 16)}</span>
                                <div class="subgroup-info">
                                  <div class="subgroup-name">${esc(sg.name)}</div>
                                  <div class="subgroup-meta">${sg.points.length} items <span class="badge-task ${idOnly ? 'id' : 'loc'}">${idOnly ? 'Identify' : 'Locate'}</span></div>
                                </div>
                                <button class="icon-btn soft" style="min-width:40px;min-height:40px" data-explore-sg="${esc(sg.name)}" aria-label="Explore ${esc(sg.name)}">${uiIcon('map', 17)}</button>
                                <button class="icon-btn soft" style="min-width:40px;min-height:40px;color:var(--teal)" data-quiz-sg="${esc(sg.name)}" aria-label="Quiz ${esc(sg.name)}">${uiIcon('play', 17)}</button>
                              </div>`;
                          })
                          .join('')}
                      </div>`
                    : ''
                }
              </div>`;
          })
          .join('')}
      </div>
      ${renderBottomNav()}
    </div>`;
}

// ========== QUIZ SETUP SCREEN ==========
function computeSetupPool() {
  const s = app.quizSetup;
  if (s.scope === 'SUBGROUP') return app.points.filter((p) => p.subGroup === s.selectedSubGroup);
  if (s.scope === 'CHAPTER') return app.points.filter((p) => p.chapter === s.selectedChapter);
  if (s.scope === 'MULTI') return app.points.filter((p) => s.selectedMultiChapters.has(p.chapter));
  if (s.scope === 'MISTAKES') return app.points.filter((p) => app.prefs.mistakes.includes(p.id));
  return app.points.slice();
}

function renderQuizSetup() {
  const s = app.quizSetup;
  const pool = computeSetupPool();
  return `
    <div class="screen">
      <div class="topbar">
        <div class="topbar-title-wrap">
          <h1 class="topbar-title">Quiz Setup</h1>
          <div class="topbar-sub">${pool.length} location${pool.length === 1 ? '' : 's'} ready</div>
        </div>
      </div>
      <div class="scroll-body" style="padding-top:12px">
        <div class="panel">
          <h2 class="panel-title">Session Mode</h2>
          <div class="seg-grid">
            <button class="seg-btn ${s.mode === 'PRACTICE' ? 'active' : ''}" data-qs-mode="PRACTICE">
              <span>Practice</span>
              <span style="font-size:11px;opacity:.78;font-weight:500">Hints & auto-retry</span>
            </button>
            <button class="seg-btn ${s.mode === 'TEST' ? 'active' : ''}" data-qs-mode="TEST">
              <span>Quick Test</span>
              <span style="font-size:11px;opacity:.78;font-weight:500">Exam style</span>
            </button>
          </div>
        </div>

        <div class="panel">
          <h2 class="panel-title">Question Style</h2>
          <div class="seg-grid three">
            <button class="seg-btn ${s.style === 'CBSE' ? 'active' : ''}" data-qs-style="CBSE">CBSE Mix</button>
            <button class="seg-btn ${s.style === 'LOCATE' ? 'active' : ''}" data-qs-style="LOCATE">Locate</button>
            <button class="seg-btn ${s.style === 'IDENTIFY' ? 'active' : ''}" data-qs-style="IDENTIFY">Identify</button>
          </div>
        </div>

        <div class="panel">
          <h2 class="panel-title">Scope</h2>
          <div class="chip-row" style="padding-bottom:10px">
            ${[
              ['FULL', 'Full Syllabus'],
              ['CHAPTER', 'One Chapter'],
              ['SUBGROUP', 'Sub-Topic'],
              ['MULTI', 'Multi-Chapter'],
              ['MISTAKES', `Mistakes (${app.prefs.mistakes.length})`]
            ]
              .map(
                ([k, lbl]) =>
                  `<button class="chip ${s.scope === k ? 'active' : ''}" data-qs-scope="${k}">${lbl}</button>`
              )
              .join('')}
          </div>

          ${
            s.scope === 'CHAPTER'
              ? `<select id="qs-chapter-select" class="quiz-input">${app.chapters
                  .map(
                    (c) =>
                      `<option value="${esc(c.chapter)}" ${s.selectedChapter === c.chapter ? 'selected' : ''}>${esc(c.chapter)} (${c.points.length})</option>`
                  )
                  .join('')}</select>`
              : ''
          }

          ${
            s.scope === 'SUBGROUP'
              ? `<select id="qs-sg-select" class="quiz-input">${app.subGroups
                  .map(
                    (g) =>
                      `<option value="${esc(g.name)}" ${s.selectedSubGroup === g.name ? 'selected' : ''}>${esc(g.name)} (${g.points.length})</option>`
                  )
                  .join('')}</select>`
              : ''
          }

          ${
            s.scope === 'MULTI'
              ? `<div class="check-list">${app.chapters
                  .map((c) => {
                    const checked = s.selectedMultiChapters.has(c.chapter);
                    return `<button class="check-row ${checked ? 'active' : ''}" data-qs-multi="${esc(c.chapter)}">
                      <span class="check-box">${checked ? uiIcon('check', 14) : ''}</span>
                      <span style="flex:1;font-size:13.5px;font-weight:700">${esc(c.chapter)}</span>
                      <span style="font-size:11.5px;color:var(--text-muted)">${c.points.length}</span>
                    </button>`;
                  })
                  .join('')}</div>`
              : ''
          }
        </div>

        <div class="panel">
          <div class="setting-row">
            <div style="flex:1">
              <div class="setting-title">Shuffle questions</div>
              <div style="font-size:12px;color:var(--text-muted)">Randomize question order each session</div>
            </div>
            <button class="switch ${s.shuffle ? 'on' : ''}" id="qs-shuffle-toggle" role="switch" aria-checked="${s.shuffle}" aria-label="Shuffle questions"></button>
          </div>
        </div>

        <button class="btn btn-primary btn-full" id="start-quiz-btn" ${pool.length === 0 ? 'disabled' : ''}>
          ${uiIcon('play', 18)} Start ${s.mode === 'TEST' ? 'Test' : 'Practice'} (${pool.length} ${pool.length === 1 ? 'Point' : 'Points'})
        </button>
      </div>
      ${renderBottomNav()}
    </div>`;
}

// ========== MISTAKE BANK SCREEN ==========
function renderMistakes() {
  const pts = app.points.filter((p) => app.prefs.mistakes.includes(p.id));
  return `
    <div class="screen">
      <div class="topbar">
        <div class="topbar-title-wrap">
          <h1 class="topbar-title">Mistake Bank</h1>
          <div class="topbar-sub">${pts.length} location${pts.length === 1 ? '' : 's'} to revise</div>
        </div>
        ${pts.length ? `<button class="btn btn-soft btn-sm" id="clear-mistakes-btn">${uiIcon('trash', 15)} Clear</button>` : ''}
      </div>
      <div class="scroll-body" style="padding-top:12px">
        ${
          pts.length
            ? `<button class="btn btn-danger btn-full" id="revise-mistakes-btn" style="margin-bottom:14px">${uiIcon('reset', 17)} Revise All (${pts.length})</button>
               ${pts
                 .map((p) => {
                   const st = styleFor(p.subGroup);
                   return `<div class="missed-item">
                     <span class="icon-chip" style="background:${st.soft};color:${st.color}">${svgIcon(st.icon, 18)}</span>
                     <button style="flex:1;min-width:0;text-align:left" data-open-point="${esc(p.id)}">
                       <div style="font-size:14px;font-weight:800">${esc(p.name)}</div>
                       <div style="font-size:11.5px;color:var(--text-muted)">${esc(p.state)} • ${esc(st.shortTitle)}</div>
                     </button>
                     <button class="icon-btn" data-remove-mistake="${esc(p.id)}" aria-label="Remove ${esc(p.name)}">${uiIcon('close', 18)}</button>
                   </div>`;
                 })
                 .join('')}`
            : `<div class="empty-state">
                 <div class="icon-chip" style="width:56px;height:56px;border-radius:18px;background:var(--success-soft);color:var(--success);margin:0 auto">${uiIcon('check', 26)}</div>
                 <h3>All caught up!</h3>
                 <p style="font-size:13.5px;margin:0 0 16px">Wrong quiz answers are saved here automatically so you can revise them offline anytime.</p>
                 <button class="btn btn-primary" data-quick="practice">Start Practice</button>
               </div>`
        }
      </div>
      ${renderBottomNav()}
    </div>`;
}

// ========== SETTINGS SCREEN (with partitions & (i) info toggles) ==========
function renderSettingInfoToggle(key, title, desc, controlHtml) {
  const open = app.expandedSettingsInfo.has(key);
  return `
    <div class="setting-item">
      <div class="setting-row">
        <div class="setting-label-wrap">
          <span class="setting-title">${esc(title)}</span>
          <button class="info-btn ${open ? 'active' : ''}" data-setting-info="${key}" aria-label="About ${esc(title)}" aria-expanded="${open}">
            ${uiIcon('info', 17)}
          </button>
        </div>
        ${controlHtml}
      </div>
      ${open ? `<div class="setting-desc">${esc(desc)}</div>` : ''}
    </div>`;
}

function renderSettings() {
  const p = app.prefs;
  return `
    <div class="screen">
      <div class="topbar">
        <div class="topbar-title-wrap">
          <h1 class="topbar-title">Settings</h1>
          <div class="topbar-sub">Preferences, theme & offline app</div>
        </div>
      </div>
      <div class="scroll-body" style="padding-top:12px">
        <div class="settings-group">
          <div class="setting-item">
            <div class="setting-label-wrap" style="margin-bottom:6px">
              <span class="setting-title">Student Name</span>
              <button class="info-btn ${app.expandedSettingsInfo.has('name') ? 'active' : ''}" data-setting-info="name" aria-label="About Student Name">${uiIcon('info', 17)}</button>
            </div>
            ${app.expandedSettingsInfo.has('name') ? `<div class="setting-desc">Shown in your Home screen greeting. Stored strictly on your device.</div>` : ''}
            <input id="setting-name-input" class="quiz-input" type="text" placeholder="Enter your name" value="${esc(p.studentName)}">
          </div>

          ${renderSettingInfoToggle(
            'theme',
            'Appearance',
            'Switch between Light, Dark, or follow your phone system theme automatically.',
            `<select id="setting-theme" class="quiz-input" style="width:auto;min-height:40px;font-size:13px">
               <option value="SYSTEM" ${p.themeMode === 'SYSTEM' ? 'selected' : ''}>System</option>
               <option value="LIGHT" ${p.themeMode === 'LIGHT' ? 'selected' : ''}>Light</option>
               <option value="DARK" ${p.themeMode === 'DARK' ? 'selected' : ''}>Dark</option>
             </select>`
          )}
        </div>

        <div class="settings-group">
          ${renderSettingInfoToggle(
            'technique',
            'Map Pointing Technique',
            'Center Pin: drag/zoom map under the fixed teardrop pin and tap Check. 1s Hold: press and hold directly on the map for 1 second.',
            `<select id="setting-technique" class="quiz-input" style="width:auto;min-height:40px;font-size:13px">
               <option value="CENTER_CROSSHAIR" ${p.pinPointingMode === 'CENTER_CROSSHAIR' ? 'selected' : ''}>Center Pin</option>
               <option value="HOLD_TO_PIN" ${p.pinPointingMode === 'HOLD_TO_PIN' ? 'selected' : ''}>1s Hold</option>
             </select>`
          )}

          ${renderSettingInfoToggle(
            'tolerance',
            'Accuracy Level',
            'Controls the dotted tolerance circle radius accepted as correct during Locate & Label questions.',
            `<select id="setting-tolerance" class="quiz-input" style="width:auto;min-height:40px;font-size:13px">
               ${Object.entries(TOLERANCE_MAP)
                 .map(([k, v]) => `<option value="${k}" ${p.hitRadiusLevel === k ? 'selected' : ''}>${v.label}</option>`)
                 .join('')}
             </select>`
          )}

          ${renderSettingInfoToggle(
            'labels',
            'Show Map Labels',
            'Displays location names beside pins by default when opening Explore Map.',
            `<button class="switch ${p.defaultShowLabels ? 'on' : ''}" data-pref-toggle="defaultShowLabels" role="switch" aria-checked="${p.defaultShowLabels}" aria-label="Show Map Labels"></button>`
          )}

          ${renderSettingInfoToggle(
            'timer',
            'Show Quiz Timer',
            'Shows the live elapsed session timer in the quiz header.',
            `<button class="switch ${p.showQuizTimer ? 'on' : ''}" data-pref-toggle="showQuizTimer" role="switch" aria-checked="${p.showQuizTimer}" aria-label="Show Quiz Timer"></button>`
          )}

          ${renderSettingInfoToggle(
            'sound',
            'Sound Effects',
            'Soft marimba and bell cues generated locally via Web Audio API with zero downloads.',
            `<button class="switch ${p.soundEnabled ? 'on' : ''}" data-pref-toggle="soundEnabled" role="switch" aria-checked="${p.soundEnabled}" aria-label="Sound Effects"></button>`
          )}
        </div>

        <div class="settings-group">
          ${
            app.deferredInstallPrompt
              ? `<div class="setting-item">
                   <button class="setting-link" id="install-pwa-btn">
                     <span class="icon-chip" style="width:36px;height:36px;background:var(--teal-soft);color:var(--teal)">${uiIcon('download', 18)}</span>
                     <span class="setting-title" style="flex:1">Install PinPoint SST</span>
                     <span class="setting-val" style="color:var(--teal)">Install</span>
                   </button>
                 </div>`
              : ''
          }
          <div class="setting-item">
            <button class="setting-link" id="settings-check-update">
              <span class="icon-chip" style="width:36px;height:36px;background:var(--accent-soft);color:var(--accent)">${uiIcon('reset', 18)}</span>
              <span class="setting-title" style="flex:1">Check for Updates</span>
              <span class="setting-val">Offline v1.0</span>
            </button>
          </div>
          <div class="setting-item">
            <button class="setting-link" id="settings-curriculum">
              <span class="icon-chip" style="width:36px;height:36px;background:var(--warn-soft);color:var(--warn)">${uiIcon('doc', 18)}</span>
              <span class="setting-title" style="flex:1">Official CBSE Curriculum</span>
              ${uiIcon('chevronRight', 18)}
            </button>
          </div>
          <div class="setting-item">
            <button class="setting-link" id="settings-disclaimer">
              <span class="icon-chip" style="width:36px;height:36px;background:var(--surface-2);color:var(--text-muted)">${uiIcon('alert', 18)}</span>
              <span class="setting-title" style="flex:1">Disclaimer</span>
              ${uiIcon('chevronRight', 18)}
            </button>
          </div>
          <div class="setting-item">
            <button class="setting-link" id="settings-about">
              <span class="icon-chip" style="width:36px;height:36px;background:var(--surface-2);color:var(--navy)">${uiIcon('info', 18)}</span>
              <span class="setting-title" style="flex:1">About PinPoint SST</span>
              ${uiIcon('chevronRight', 18)}
            </button>
          </div>
          <div class="setting-item">
            <a class="setting-link" href="mailto:abhishekranjangolu2011@gmail.com?subject=PinPoint%20SST%20Feedback" style="text-decoration:none;color:var(--text)">
              <span class="icon-chip" style="width:36px;height:36px;background:var(--surface-2);color:var(--text-muted)">${uiIcon('info', 18)}</span>
              <span class="setting-title" style="flex:1">Report Bug / Feedback</span>
              ${uiIcon('chevronRight', 18)}
            </a>
          </div>
          <div class="setting-item">
            <button class="setting-link" id="settings-reset" style="color:var(--danger)">
              <span class="icon-chip" style="width:36px;height:36px;background:var(--danger-soft);color:var(--danger)">${uiIcon('trash', 18)}</span>
              <span class="setting-title" style="flex:1">Reset Progress</span>
            </button>
          </div>
        </div>
      </div>
      ${renderBottomNav()}
    </div>`;
}

// ========== EXPLORE MAP OVERLAY ==========
function openExplore({ points, initialId = null, title = 'Explore Map', filterSubGroup = 'ALL' }) {
  if (!points || !points.length) return;
  saveScroll();
  Sound.nav();
  app.explore = {
    allPoints: points,
    filterSubGroup,
    selectedId: initialId || points[0].id,
    showLabels: app.prefs.defaultShowLabels,
    title,
    tappedStateId: 0
  };
  document.body.classList.add('map-open');
  render();
  mountExploreMap();
}

function getExploreFiltered() {
  if (!app.explore) return [];
  if (app.explore.filterSubGroup === 'ALL') return app.explore.allPoints;
  return app.explore.allPoints.filter((p) => p.subGroup === app.explore.filterSubGroup);
}

function renderExploreOverlay() {
  const ex = app.explore;
  const visible = getExploreFiltered();
  const sel = visible.find((p) => p.id === ex.selectedId) || visible[0];
  if (sel) ex.selectedId = sel.id;
  const selIdx = Math.max(0, visible.findIndex((p) => p.id === sel?.id));
  const groups = Array.from(new Set(ex.allPoints.map((p) => p.subGroup)));
  const st = sel ? styleFor(sel.subGroup) : styleFor('');

  return `
    <div class="map-screen">
      <div class="map-header">
        <button class="icon-btn" id="explore-back" aria-label="Back">${uiIcon('back', 22)}</button>
        <div class="map-header-info">
          <div class="map-header-title">${esc(ex.title)}</div>
          <div class="map-header-sub">${visible.length} location${visible.length === 1 ? '' : 's'} • Pinch or scroll to zoom</div>
        </div>
        <button class="btn btn-primary btn-sm" id="explore-start-quiz">${uiIcon('play', 14)} Quiz</button>
      </div>
      ${
        groups.length > 1
          ? `<div class="map-strip">
               <div class="chip-row" style="padding:0">
                 <button class="chip ${ex.filterSubGroup === 'ALL' ? 'active' : ''}" data-ex-filter="ALL" style="min-height:32px;font-size:12px">All (${ex.allPoints.length})</button>
                 ${groups
                   .map((g) => {
                     const gst = styleFor(g);
                     const cnt = ex.allPoints.filter((p) => p.subGroup === g).length;
                     return `<button class="chip ${ex.filterSubGroup === g ? 'active' : ''}" data-ex-filter="${esc(g)}" style="min-height:32px;font-size:12px">
                       <span class="chip-dot" style="background:${gst.color}"></span>${esc(gst.shortTitle)} (${cnt})
                     </button>`;
                   })
                   .join('')}
               </div>
             </div>`
          : ''
      }
      <div class="map-stage">
        <canvas id="explore-canvas" class="map-canvas"></canvas>
        ${ex.tappedStateId ? `<div class="map-float-badge">${esc(STATE_NAMES[ex.tappedStateId] || '')}</div>` : ''}
        <div class="map-fab-col">
          <button class="map-fab ${ex.showLabels ? 'active' : ''}" id="explore-labels-btn" aria-label="Toggle labels">${uiIcon('tag', 20)}</button>
          <button class="map-fab" id="explore-reset-btn" aria-label="Reset zoom">${uiIcon('target', 20)}</button>
        </div>
      </div>
      ${
        sel
          ? `<div class="brief-box">
               <div class="brief-top">
                 <div style="min-width:0;flex:1">
                   <h2 class="brief-title">${esc(sel.name)}</h2>
                   <div class="brief-meta">${esc(sel.state)} • ${esc(st.shortTitle)}</div>
                 </div>
                 <span class="pill-mini ${isIdentifyOnlyPoint(sel) ? 'amber' : 'blue'}">${esc(sel.taskType)}</span>
               </div>
               <div class="brief-note">${esc(sel.note)}</div>
               <div class="brief-actions">
                 <button class="btn btn-soft btn-sm" id="explore-prev" ${visible.length <= 1 ? 'disabled' : ''}>${uiIcon('chevronLeft', 16)} Prev</button>
                 <div class="spacer">${selIdx + 1} / ${visible.length}</div>
                 <button class="btn btn-soft btn-sm" id="explore-next" ${visible.length <= 1 ? 'disabled' : ''}>Next ${uiIcon('chevronRight', 16)}</button>
               </div>
             </div>`
          : ''
      }
    </div>`;
}

function mountExploreMap() {
  const canvas = document.getElementById('explore-canvas');
  if (!canvas || !app.explore) return;
  destroyMap();
  document.body.classList.add('map-open');
  const visible = getExploreFiltered();
  const isDark = document.documentElement.getAttribute('data-theme') === 'dark';

  app.mapInstance = new IndiaMapCanvas(canvas, {
    onSelectPoint: (pt) => {
      if (!app.explore) return;
      app.explore.selectedId = pt.id;
      app.explore.tappedStateId = 0;
      updateExploreView();
    },
    onTapState: (sid) => {
      if (!app.explore) return;
      app.explore.tappedStateId = sid;
      app.mapInstance?.setState({ exploreStateId: sid });
      const badge = appEl.querySelector('.map-float-badge');
      if (badge) badge.textContent = STATE_NAMES[sid] || '';
      else renderExploreBadge(STATE_NAMES[sid] || '');
    }
  });

  app.mapInstance.setState({
    mode: 'EXPLORE',
    points: visible,
    selectedPointId: app.explore.selectedId,
    showLabels: app.explore.showLabels,
    isDark
  });

  const sel = visible.find((p) => p.id === app.explore.selectedId);
  if (sel && visible.length === 1 && getInteractionMode(sel) === 'PIN_DROP') {
    setTimeout(() => app.mapInstance?.focusOn(sel.x, sel.y, 2.2, 240), 60);
  }
}

function renderExploreBadge(text) {
  const stage = appEl.querySelector('.map-stage');
  if (!stage || !text) return;
  let b = stage.querySelector('.map-float-badge');
  if (!b) {
    b = document.createElement('div');
    b.className = 'map-float-badge';
    stage.appendChild(b);
  }
  b.textContent = text;
}

function updateExploreView() {
  if (!app.explore) return;
  const visible = getExploreFiltered();
  const sel = visible.find((p) => p.id === app.explore.selectedId) || visible[0];
  if (!sel) return;
  app.explore.selectedId = sel.id;
  app.mapInstance?.setState({
    points: visible,
    selectedPointId: sel.id,
    showLabels: app.explore.showLabels,
    exploreStateId: 0
  });
  const selIdx = visible.findIndex((p) => p.id === sel.id);
  const st = styleFor(sel.subGroup);
  const brief = appEl.querySelector('.brief-box');
  if (brief) {
    brief.querySelector('.brief-title').textContent = sel.name;
    brief.querySelector('.brief-meta').textContent = `${sel.state} • ${st.shortTitle}`;
    brief.querySelector('.brief-note').textContent = sel.note;
    brief.querySelector('.spacer').textContent = `${selIdx + 1} / ${visible.length}`;
    const pill = brief.querySelector('.pill-mini');
    if (pill) {
      pill.textContent = sel.taskType;
      pill.className = `pill-mini ${isIdentifyOnlyPoint(sel) ? 'amber' : 'blue'}`;
    }
  }
  const badge = appEl.querySelector('.map-float-badge');
  if (badge) badge.remove();
  if (getInteractionMode(sel) === 'PIN_DROP') {
    app.mapInstance?.focusOn(sel.x, sel.y, Math.max(app.mapInstance.zoom, 1.5), 240);
  } else {
    app.mapInstance?.resetZoom(true);
  }
}

// ========== QUIZ ENGINE ==========
function resolveTaskMode(pt, style) {
  if (isIdentifyOnlyPoint(pt)) return 'IDENTIFY';
  if (style === 'IDENTIFY') return 'IDENTIFY';
  if (style === 'LOCATE') return 'LOCATE';
  // CBSE mix: History supports both; default locate for locate&label chapters
  if (supportsBothModes(pt)) return Math.random() < 0.35 ? 'IDENTIFY' : 'LOCATE';
  return 'LOCATE';
}

function startQuiz(points, mode = 'PRACTICE', style = 'CBSE', shouldShuffle = true) {
  if (!points || !points.length) {
    showToast('No locations selected for this quiz.');
    return;
  }
  saveScroll();
  Sound.nav();
  const list = shouldShuffle ? shuffle(points) : points.slice();
  const items = list.map((pt) => ({ point: pt, taskMode: resolveTaskMode(pt, style) }));

  app.explore = null;
  app.summary = null;
  app.quiz = {
    mode,
    style,
    items,
    initialTotal: items.length,
    index: 0,
    correctCount: 0,
    answeredCount: 0,
    streak: 0,
    bestStreak: 0,
    elapsedSec: 0,
    skippedIds: [],
    missedPoints: [],
    result: null, // { isCorrect, userDrop, message }
    hintShown: false,
    typedAnswer: '',
    selectedStateIds: new Set(),
    brushStrokes: [],
    showTargetAreaReveal: false
  };

  document.body.classList.add('map-open');
  stopQuizTimer();
  app.quizTimerId = setInterval(() => {
    if (!app.quiz) return;
    app.quiz.elapsedSec++;
    const tEl = document.getElementById('quiz-timer');
    if (tEl) tEl.textContent = formatTime(app.quiz.elapsedSec);
  }, 1000);

  render();
  mountQuizMap();
}

function currentQuizCanvasMode() {
  const q = app.quiz;
  if (!q) return 'EXPLORE';
  const item = q.items[q.index];
  if (item.taskMode === 'IDENTIFY') return 'QUIZ_IDENTIFY';
  const interaction = getInteractionMode(item.point);
  if (interaction === 'STATE_SELECT') return 'QUIZ_STATE';
  if (interaction === 'BRUSH_AREA') return 'QUIZ_BRUSH';
  return app.prefs.pinPointingMode === 'HOLD_TO_PIN' ? 'QUIZ_PIN_HOLD' : 'QUIZ_PIN_CENTER';
}

function getQuizDisplayTitle(item, answered) {
  const pt = item.point;
  if (item.taskMode === 'IDENTIFY') {
    return answered ? pt.name : promptTitle(pt);
  }
  // International Airports: hide city/state suffix BEFORE submit, reveal after submit!
  if (pt.subGroup === 'International Airports' && !answered) {
    return shortNameOf(pt);
  }
  return answered ? pt.name : shortNameOf(pt);
}

function renderQuizOverlay() {
  const q = app.quiz;
  const item = q.items[q.index];
  const pt = item.point;
  const st = styleFor(pt.subGroup);
  const res = q.result;
  const cMode = currentQuizCanvasMode();
  const isPinCenter = cMode === 'QUIZ_PIN_CENTER' && !res;
  const progressPct = Math.round(((q.index + (res ? 1 : 0)) / q.items.length) * 100);
  const reqStates = requiredStateCount(pt.id);

  return `
    <div class="map-screen">
      <div class="map-header">
        <button class="icon-btn" id="quiz-back" aria-label="Leave quiz">${uiIcon('back', 22)}</button>
        <div class="map-header-info">
          <div class="map-header-title">${esc(getQuizDisplayTitle(item, Boolean(res)))}</div>
          <div class="map-header-sub">
            ${esc(st.shortTitle)}
            ${q.streak >= 2 ? ` • 🔥 ${q.streak}` : ''}
          </div>
        </div>
        <button class="icon-btn" id="quiz-info-btn" aria-label="Instructions">${uiIcon('info', 20)}</button>
        ${app.prefs.showQuizTimer ? `<span id="quiz-timer" style="font-size:12px;font-weight:700;color:var(--text-muted);font-variant-numeric:tabular-nums">${formatTime(q.elapsedSec)}</span>` : ''}
        <span class="counter-pill">${q.index + 1} / ${q.items.length}</span>
      </div>
      <div class="quiz-progress-bar"><div class="quiz-progress-fill" style="width:${progressPct}%"></div></div>

      <div class="map-stage">
        <canvas id="quiz-canvas" class="map-canvas"></canvas>
        ${
          isPinCenter
            ? `<div class="crosshair-overlay" id="crosshair-overlay">
                 <div class="crosshair-ring" id="crosshair-ring">
                   <svg class="crosshair-pin" viewBox="0 0 34 44" fill="none" aria-hidden="true">
                     <path d="M17 42C17 42 4 27.6 4 16.5C4 9.04 9.82 3 17 3C24.18 3 30 9.04 30 16.5C30 27.6 17 42 17 42Z" fill="#DC2626" stroke="#FFFFFF" stroke-width="2.6"/>
                     <circle cx="17" cy="16.2" r="5" fill="#FFFFFF"/>
                   </svg>
                   <div class="crosshair-dot"></div>
                 </div>
               </div>`
            : ''
        }
        ${
          cMode === 'QUIZ_STATE' && !res
            ? `<div class="map-float-badge">Tap ${reqStates} state${reqStates > 1 ? 's' : ''} (${q.selectedStateIds.size}/${reqStates})</div>`
            : ''
        }
        <div class="map-fab-col">
          <button class="map-fab" id="quiz-reset-btn" aria-label="Reset zoom">${uiIcon('target', 20)}</button>
        </div>
      </div>

      <div class="quiz-dock" id="quiz-dock">
        ${
          q.hintShown && !res
            ? `<div class="quiz-hint-banner">${esc(cMode === 'QUIZ_BRUSH' ? `Hint: ${brushRegionHint(pt.id)}` : item.taskMode === 'IDENTIFY' ? hintText(pt) : `Hint: Look in ${pt.state}`)}</div>`
            : ''
        }
        ${res ? renderQuizFeedback(item, res) : renderQuizControls(item, cMode)}
      </div>
    </div>`;
}

function renderQuizControls(item, cMode) {
  const q = app.quiz;
  if (cMode === 'QUIZ_IDENTIFY') {
    return `
      <input id="quiz-type-input" class="quiz-input" type="text" placeholder="${esc(placeholderText(item.point))}" value="${esc(q.typedAnswer)}" autocomplete="off" autocorrect="off" autocapitalize="words">
      <div class="quiz-btn-row">
        <button class="btn btn-outline" id="quiz-hint-btn">${uiIcon('hint', 16)} Hint</button>
        <button class="btn btn-soft" id="quiz-skip-btn">${uiIcon('skip', 16)} Later</button>
        <button class="btn btn-primary" id="quiz-check-text-btn" ${q.typedAnswer.trim().length < 2 ? 'disabled' : ''}>${uiIcon('check', 16)} Check</button>
      </div>`;
  }

  if (cMode === 'QUIZ_BRUSH') {
    const hasStrokes = q.brushStrokes.length > 0;
    return `
      <div class="quiz-btn-row">
        <button class="btn btn-soft" id="quiz-undo-btn" ${!hasStrokes ? 'disabled' : ''}>${uiIcon('undo', 16)} Undo</button>
        <button class="btn btn-soft" id="quiz-clear-btn" ${!hasStrokes ? 'disabled' : ''}>${uiIcon('trash', 16)} Clear</button>
        <button class="btn btn-outline" id="quiz-hint-btn">${uiIcon('hint', 16)} Hint</button>
      </div>
      <div class="quiz-btn-row">
        <button class="btn btn-soft" id="quiz-skip-btn">${uiIcon('skip', 16)} Later</button>
        <button class="btn btn-primary" id="quiz-check-brush-btn" ${!hasStrokes ? 'disabled' : ''}>${uiIcon('check', 16)} Check Area</button>
      </div>`;
  }

  if (cMode === 'QUIZ_STATE') {
    const req = requiredStateCount(item.point.id);
    return `
      <div class="quiz-btn-row">
        <button class="btn btn-outline" id="quiz-hint-btn">${uiIcon('hint', 16)} Hint</button>
        <button class="btn btn-soft" id="quiz-skip-btn">${uiIcon('skip', 16)} Later</button>
        <button class="btn btn-primary" id="quiz-check-state-btn" ${q.selectedStateIds.size !== req ? 'disabled' : ''}>${uiIcon('check', 16)} Check</button>
      </div>`;
  }

  if (cMode === 'QUIZ_PIN_HOLD') {
    return `
      <div class="quiz-btn-row">
        <button class="btn btn-outline" id="quiz-hint-btn">${uiIcon('hint', 16)} Hint</button>
        <button class="btn btn-soft" id="quiz-skip-btn">${uiIcon('skip', 16)} Later</button>
      </div>`;
  }

  // Default CENTER_CROSSHAIR: pan/zoom map under fixed pin & tap Check
  return `
    <div class="quiz-btn-row">
      <button class="btn btn-outline" id="quiz-hint-btn">${uiIcon('hint', 16)} Hint</button>
      <button class="btn btn-soft" id="quiz-skip-btn">${uiIcon('skip', 16)} Later</button>
      <button class="btn btn-primary" id="quiz-check-pin-btn">${uiIcon('check', 16)} Check</button>
    </div>`;
}

function renderQuizFeedback(item, res) {
  const q = app.quiz;
  const pt = item.point;
  const isLast = q.index >= q.items.length - 1;
  return `
    <div class="feedback-box ${res.isCorrect ? 'correct' : 'wrong'}">
      <div class="feedback-title">${res.isCorrect ? '✓ Spot on!' : '✗ Not quite'} — ${esc(pt.name)}</div>
      <div class="feedback-sub">
        <strong>${esc(pt.state)}</strong> • ${esc(pt.note)}
        ${res.extra ? `<div style="margin-top:3px;font-weight:700">${esc(res.extra)}</div>` : ''}
      </div>
    </div>
    <button class="btn ${res.isCorrect ? 'btn-teal' : 'btn-primary'} btn-full" id="quiz-next-btn">
      ${isLast ? 'View Summary' : 'Next Location'} ${uiIcon('chevronRight', 18)}
    </button>`;
}

function syncCrosshairSize() {
  const ring = document.getElementById('crosshair-ring');
  if (!ring || !app.mapInstance) return;
  const diam = Math.max(24, app.mapInstance.getToleranceRadiusPx(getTolerancePct()) * 2);
  ring.style.width = `${diam}px`;
  ring.style.height = `${diam}px`;
}

function mountQuizMap() {
  const canvas = document.getElementById('quiz-canvas');
  if (!canvas || !app.quiz) return;
  destroyMap();
  document.body.classList.add('map-open');
  const item = app.quiz.items[app.quiz.index];
  const isDark = document.documentElement.getAttribute('data-theme') === 'dark';

  app.mapInstance = new IndiaMapCanvas(canvas, {
    onZoomChange: () => syncCrosshairSize(),
    onMapReady: () => syncCrosshairSize(),
    onPinDrop: (norm) => submitPinDrop(norm),
    onTapState: (sid) => {
      if (!app.quiz || app.quiz.result) return;
      const req = requiredStateCount(app.quiz.items[app.quiz.index].point.id);
      const set = app.quiz.selectedStateIds;
      if (set.has(sid)) {
        set.delete(sid);
      } else {
        if (set.size >= req) {
          // Replace oldest if single-state question
          if (req === 1) set.clear();
          else return showToast(`Select exactly ${req} states`);
        }
        set.add(sid);
      }
      app.mapInstance?.setState({ selectedStateIds: new Set(set) });
      updateQuizDockAndBadge();
    },
    onBrushChange: () => {
      if (!app.quiz) return;
      const btnUndo = document.getElementById('quiz-undo-btn');
      const btnClear = document.getElementById('quiz-clear-btn');
      const btnCheck = document.getElementById('quiz-check-brush-btn');
      const has = app.quiz.brushStrokes.length > 0;
      if (btnUndo) btnUndo.disabled = !has;
      if (btnClear) btnClear.disabled = !has;
      if (btnCheck) btnCheck.disabled = !has;
    }
  });

  app.mapInstance.setState({
    mode: currentQuizCanvasMode(),
    targetPoint: item.point,
    quizResult: app.quiz.result,
    tolerancePct: getTolerancePct(),
    selectedStateIds: new Set(app.quiz.selectedStateIds),
    brushStrokes: app.quiz.brushStrokes,
    showTargetAreaReveal: app.quiz.showTargetAreaReveal,
    isDark
  });

  setTimeout(syncCrosshairSize, 40);
}

function updateQuizDockAndBadge() {
  if (!app.quiz) return;
  const item = app.quiz.items[app.quiz.index];
  const req = requiredStateCount(item.point.id);
  const badge = appEl.querySelector('.map-float-badge');
  if (badge && currentQuizCanvasMode() === 'QUIZ_STATE') {
    badge.textContent = `Tap ${req} state${req > 1 ? 's' : ''} (${app.quiz.selectedStateIds.size}/${req})`;
  }
  const btn = document.getElementById('quiz-check-state-btn');
  if (btn) btn.disabled = app.quiz.selectedStateIds.size !== req;
}

function recordAnswer(item, isCorrect, extra = '', userDrop = null) {
  const q = app.quiz;
  if (!q || q.result) return;
  const pt = item.point;

  q.result = { isCorrect, userDrop, extra };
  q.answeredCount++;

  if (isCorrect) {
    Sound.correct();
    q.correctCount++;
    q.streak++;
    if (q.streak > q.bestStreak) q.bestStreak = q.streak;
    if (q.streak > app.prefs.bestStreak) app.prefs.bestStreak = q.streak;
    // Remove from mistakes if answered right
    app.prefs.mistakes = app.prefs.mistakes.filter((id) => id !== pt.id);
  } else {
    Sound.wrong();
    q.streak = 0;
    if (!q.missedPoints.some((m) => m.id === pt.id)) q.missedPoints.push(pt);
    if (!app.prefs.mistakes.includes(pt.id)) app.prefs.mistakes.push(pt.id);
  }

  app.prefs.totalAnswered++;
  if (isCorrect) app.prefs.totalCorrect++;
  const m = app.prefs.mastery[pt.chapter] || { correct: 0, attempts: 0 };
  m.attempts++;
  if (isCorrect) m.correct++;
  app.prefs.mastery[pt.chapter] = m;
  savePrefs();

  // Re-render quiz screen while preserving camera zoom/pan cleanly
  const prevZoom = app.mapInstance?.zoom ?? 1;
  const prevPanX = app.mapInstance?.panX ?? 0;
  const prevPanY = app.mapInstance?.panY ?? 0;

  render();
  mountQuizMap();
  if (app.mapInstance) {
    app.mapInstance.zoom = prevZoom;
    app.mapInstance.panX = prevPanX;
    app.mapInstance.panY = prevPanY;
    app.mapInstance._clampPan();
    app.mapInstance.requestDraw();
    if (getInteractionMode(pt) === 'PIN_DROP' && !isCorrect) {
      app.mapInstance.focusOn(pt.x, pt.y, Math.max(prevZoom, 1.5), 260);
    }
  }
}

function submitPinDrop(norm) {
  const q = app.quiz;
  if (!q || q.result) return;
  const item = q.items[q.index];
  const pt = item.point;
  const dist = Math.hypot(norm.x - pt.x, norm.y - pt.y);
  const tol = getTolerancePct();
  const isCorrect = dist <= tol;
  const extra = isCorrect
    ? `Tiny green = exact spot • Tiny blue = your pin (${dist.toFixed(1)}% away)`
    : `You were ${dist.toFixed(1)}% away (limit ${tol.toFixed(1)}%).`;
  recordAnswer(item, isCorrect, extra, norm);
}

function nextQuizQuestion() {
  const q = app.quiz;
  if (!q) return;
  Sound.tap();
  if (q.index + 1 >= q.items.length) {
    stopQuizTimer();
    destroyMap();
    const acc = q.answeredCount ? Math.round((q.correctCount / q.answeredCount) * 100) : 0;
    app.summary = {
      mode: q.mode,
      correct: q.correctCount,
      total: q.answeredCount || q.items.length,
      acc,
      elapsedSec: q.elapsedSec,
      bestStreak: q.bestStreak,
      missedPoints: q.missedPoints
    };
    app.quiz = null;
    if (acc >= 70) Sound.fanfare();
    render();
    return;
  }

  q.index++;
  q.result = null;
  q.hintShown = false;
  q.typedAnswer = '';
  q.selectedStateIds = new Set();
  q.brushStrokes = [];
  q.showTargetAreaReveal = false;

  render();
  mountQuizMap();
  if (currentQuizCanvasMode() === 'QUIZ_IDENTIFY') {
    setTimeout(() => document.getElementById('quiz-type-input')?.focus(), 140);
  }
}

// ========== SUMMARY SCREEN ==========
function renderSummary() {
  const s = app.summary;
  return `
    <div class="screen">
      <div class="scroll-body no-nav">
        <div class="summary-hero">
          <div class="summary-icon">${uiIcon(s.acc >= 70 ? 'check' : 'target', 28)}</div>
          <h1 style="margin:0;font-size:24px;font-weight:800">Session Complete</h1>
          <div style="font-size:13px;opacity:.82;margin-top:3px">${s.mode === 'TEST' ? 'Quick Test' : 'Practice Mode'} • Best streak ${s.bestStreak}</div>
          <div class="summary-stats">
            <div class="hero-stat"><div class="hero-stat-val">${s.correct}/${s.total}</div><div class="hero-stat-lbl">Score</div></div>
            <div class="hero-stat"><div class="hero-stat-val">${s.acc}%</div><div class="hero-stat-lbl">Accuracy</div></div>
            <div class="hero-stat"><div class="hero-stat-val">${formatTime(s.elapsedSec)}</div><div class="hero-stat-lbl">Time</div></div>
          </div>
        </div>

        ${
          s.missedPoints.length
            ? `<div class="section-head"><h2 class="section-title">Missed Points (${s.missedPoints.length})</h2></div>
               ${s.missedPoints
                 .map((p) => {
                   const st = styleFor(p.subGroup);
                   return `<div class="missed-item">
                     <span class="icon-chip" style="background:${st.soft};color:${st.color}">${svgIcon(st.icon, 18)}</span>
                     <div style="flex:1;min-width:0">
                       <div style="font-size:14px;font-weight:800">${esc(p.name)}</div>
                       <div style="font-size:11.5px;color:var(--text-muted)">${esc(p.chapter)} • ${esc(st.shortTitle)}</div>
                     </div>
                     <span style="font-size:11.5px;font-weight:700;color:var(--danger)">${esc(p.state)}</span>
                   </div>`;
                 })
                 .join('')}`
            : `<div class="empty-state" style="padding:26px 16px">
                 <h3>Perfect run!</h3>
                 <p style="font-size:13.5px;margin:0">Every single location was placed accurately.</p>
               </div>`
        }

        <div style="display:flex;flex-direction:column;gap:10px;margin-top:18px">
          ${s.missedPoints.length ? `<button class="btn btn-danger btn-full" id="summary-revise-btn">${uiIcon('reset', 17)} Revise Missed (${s.missedPoints.length})</button>` : ''}
          <button class="btn btn-soft btn-full" id="summary-home-btn">${uiIcon('home', 17)} Back to Home</button>
        </div>
      </div>
    </div>`;
}

// ========== MODALS ==========
function closeModal() {
  modalRoot.hidden = true;
  modalRoot.innerHTML = '';
}

function openModal({ title, bodyHtml, footHtml = '', wide = false, compact = false, dismissible = true }) {
  modalRoot.innerHTML = `
    <div class="modal-card ${wide ? 'wide' : ''} ${compact ? 'compact' : ''}" role="dialog" aria-modal="true">
      <div class="modal-head">
        <h2>${esc(title)}</h2>
        ${dismissible ? `<button class="icon-btn" id="modal-close-x" aria-label="Close">${uiIcon('close', 20)}</button>` : ''}
      </div>
      <div class="modal-body">${bodyHtml}</div>
      ${footHtml ? `<div class="modal-foot">${footHtml}</div>` : ''}
    </div>`;
  modalRoot.hidden = false;
  modalRoot.onclick = (e) => {
    if (dismissible && e.target === modalRoot) {
      Sound.back();
      closeModal();
    }
  };
  document.getElementById('modal-close-x')?.addEventListener('click', () => {
    Sound.back();
    closeModal();
  });
}

function showDisclaimerModal(requireAgree = false) {
  let checked = false;
  openModal({
    title: 'Important Disclaimer',
    dismissible: !requireAgree,
    bodyHtml: `
      <p style="margin:0">${esc(DISCLAIMER_TEXT)}</p>
      ${
        requireAgree
          ? `<button type="button" class="agree-row" id="disclaimer-check-btn">
               <span class="agree-box" id="disclaimer-box"></span>
               <span style="font-size:13px;font-weight:600">${esc(DISCLAIMER_CHECK_TEXT)}</span>
             </button>`
          : ''
      }`,
    footHtml: requireAgree
      ? `<button class="btn btn-primary btn-full" id="disclaimer-continue-btn" disabled>Continue to PinPoint SST</button>`
      : `<button class="btn btn-primary btn-full" id="disclaimer-ok-btn">Got it</button>`
  });

  if (requireAgree) {
    const checkBtn = document.getElementById('disclaimer-check-btn');
    const box = document.getElementById('disclaimer-box');
    const cont = document.getElementById('disclaimer-continue-btn');
    checkBtn.addEventListener('click', () => {
      checked = !checked;
      Sound.toggle(checked);
      checkBtn.classList.toggle('checked', checked);
      box.classList.toggle('checked', checked);
      box.innerHTML = checked ? uiIcon('check', 14) : '';
      cont.disabled = !checked;
    });
    cont.addEventListener('click', () => {
      if (!checked) return;
      Sound.submit();
      app.prefs.disclaimerAccepted = true;
      savePrefs();
      closeModal();
    });
  } else {
    document.getElementById('disclaimer-ok-btn')?.addEventListener('click', () => {
      Sound.tap();
      closeModal();
    });
  }
}

function showOfficialCurriculumModal() {
  Sound.info();
  openModal({
    title: 'Official CBSE Curriculum (2025-26)',
    wide: true,
    bodyHtml: OFFICIAL_CURRICULUM_HTML,
    footHtml: `<button class="btn btn-primary btn-full" id="doc-close-btn">Close</button>`
  });
  document.getElementById('doc-close-btn')?.addEventListener('click', () => {
    Sound.back();
    closeModal();
  });
}

function showAboutModal() {
  Sound.info();
  openModal({
    title: 'About PinPoint SST',
    bodyHtml: `
      <div style="text-align:center;margin-bottom:12px">
        <img src="./icons/icon-192.png" alt="PinPoint SST" width="68" height="68" style="border-radius:18px;box-shadow:0 6px 18px rgba(15,45,74,0.2)">
        <h3 style="margin:10px 0 2px;font-size:19px">PinPoint SST</h3>
        <div style="font-size:12.5px;color:var(--text-muted);font-weight:700">Version 1.0 • Offline-First PWA</div>
      </div>
      <p style="margin:0 0 10px">PinPoint SST is built for fast, distraction-free CBSE Class 10 Social Science map pointing practice—featuring a crisp 4K India political map, pixel-accurate state & crop belt checking, mistake revision, and 100% offline Airplane Mode support.</p>
      <div style="padding:10px 12px;border-radius:12px;background:var(--bg);border:1px solid var(--border);font-size:13px">
        <div><strong>Creator:</strong> Abhishek Ranjan</div>
        <div><strong>Contact:</strong> abhishekranjangolu2011@gmail.com</div>
      </div>`,
    footHtml: `<button class="btn btn-primary btn-full" id="about-close-btn">Close</button>`
  });
  document.getElementById('about-close-btn')?.addEventListener('click', () => {
    Sound.back();
    closeModal();
  });
}

function showQuizInstructions() {
  Sound.info();
  const cMode = currentQuizCanvasMode();
  const msg =
    cMode === 'QUIZ_PIN_CENTER'
      ? 'Pan and pinch-zoom the map until the fixed teardrop pin sits on the exact location, then tap Check. After a correct answer, a tiny green dot shows the exact point and a tiny blue dot shows your placement.'
      : cMode === 'QUIZ_PIN_HOLD'
        ? 'Press and hold for 1 second directly on the map to drop your pin. Switch to Center Pin mode anytime in Settings.'
        : cMode === 'QUIZ_STATE'
          ? 'Tap the required Indian state(s) directly on the map, then tap Check.'
          : cMode === 'QUIZ_BRUSH'
            ? 'Drag with 1 finger to shade the main soil or crop belt. Use 2 fingers (or mouse wheel) to zoom, then tap Check Area.'
            : 'Look at the marked location or shaded region on the map and type its name below, then tap Check.';
  openModal({
    title: 'How to answer',
    compact: true,
    bodyHtml: `<p style="margin:0">${esc(msg)}</p>`,
    footHtml: `<button class="btn btn-primary btn-full" id="inst-ok-btn">Got it</button>`
  });
  document.getElementById('inst-ok-btn')?.addEventListener('click', () => {
    Sound.tap();
    closeModal();
  });
}

function showLeaveQuizModal() {
  Sound.back();
  openModal({
    title: 'Leave this session?',
    compact: true,
    bodyHtml: `<p style="margin:0;font-size:13.5px">Your current question progress will not be saved.</p>`,
    footHtml: `
      <button class="btn btn-soft" style="flex:1" id="leave-stay-btn">Stay</button>
      <button class="btn btn-danger" style="flex:1" id="leave-yes-btn">Leave</button>`
  });
  document.getElementById('leave-stay-btn')?.addEventListener('click', () => {
    Sound.tap();
    closeModal();
  });
  document.getElementById('leave-yes-btn')?.addEventListener('click', () => {
    Sound.back();
    closeModal();
    stopQuizTimer();
    destroyMap();
    app.quiz = null;
    render();
    restoreScroll();
  });
}

// ========== RENDER DISPATCH ==========
function render() {
  if (app.quiz) {
    appEl.innerHTML = renderQuizOverlay();
    bindQuizEvents();
    return;
  }
  if (app.explore) {
    appEl.innerHTML = renderExploreOverlay();
    bindExploreEvents();
    return;
  }
  if (app.summary) {
    appEl.innerHTML = renderSummary();
    bindSummaryEvents();
    return;
  }

  let html = '';
  if (app.tab === 'home') html = renderHome();
  else if (app.tab === 'maps') html = renderMaps();
  else if (app.tab === 'quiz') html = renderQuizSetup();
  else if (app.tab === 'mistakes') html = renderMistakes();
  else html = renderSettings();

  appEl.innerHTML = html;
  bindTabEvents();
}

function bindTabEvents() {
  // Bottom nav
  appEl.querySelectorAll('[data-nav]').forEach((btn) =>
    btn.addEventListener('click', () => setTab(btn.dataset.nav))
  );

  // Home search
  const searchInput = document.getElementById('home-search');
  if (searchInput) {
    searchInput.addEventListener('input', (e) => {
      app.searchQuery = e.target.value;
      const pos = e.target.selectionStart;
      render();
      const next = document.getElementById('home-search');
      if (next) {
        next.focus();
        next.setSelectionRange(pos, pos);
      }
    });
  }
  document.getElementById('clear-search')?.addEventListener('click', () => {
    Sound.tap();
    app.searchQuery = '';
    render();
  });

  // Quick actions
  appEl.querySelectorAll('[data-quick]').forEach((btn) =>
    btn.addEventListener('click', () => {
      const a = btn.dataset.quick;
      if (a === 'practice') startQuiz(app.points, 'PRACTICE', 'CBSE', true);
      else if (a === 'explore_all') openExplore({ points: app.points, title: 'All Class 10 Locations' });
      else if (a === 'curriculum') showOfficialCurriculumModal();
      else if (a === 'mistakes') setTab('mistakes');
    })
  );

  // Open single point or subgroup in Explore
  appEl.querySelectorAll('[data-open-point]').forEach((btn) =>
    btn.addEventListener('click', () => {
      const pt = app.points.find((p) => p.id === btn.dataset.openPoint);
      if (!pt) return;
      const sgPts = app.points.filter((p) => p.subGroup === pt.subGroup);
      openExplore({ points: sgPts, initialId: pt.id, title: styleFor(pt.subGroup).shortTitle });
    })
  );

  appEl.querySelectorAll('[data-explore-sg]').forEach((btn) =>
    btn.addEventListener('click', () => {
      const sg = btn.dataset.exploreSg;
      openExplore({ points: app.points.filter((p) => p.subGroup === sg), title: styleFor(sg).shortTitle });
    })
  );

  appEl.querySelectorAll('[data-quiz-sg]').forEach((btn) =>
    btn.addEventListener('click', () => {
      const sg = btn.dataset.quizSg;
      startQuiz(app.points.filter((p) => p.subGroup === sg), 'PRACTICE', 'CBSE', true);
    })
  );

  appEl.querySelectorAll('[data-explore-chapter]').forEach((btn) =>
    btn.addEventListener('click', () => {
      const ch = btn.dataset.exploreChapter;
      openExplore({ points: app.points.filter((p) => p.chapter === ch), title: ch });
    })
  );

  appEl.querySelectorAll('[data-quiz-chapter]').forEach((btn) =>
    btn.addEventListener('click', () => {
      const ch = btn.dataset.quizChapter;
      startQuiz(app.points.filter((p) => p.chapter === ch), 'PRACTICE', 'CBSE', true);
    })
  );

  // Maps filter & accordion
  appEl.querySelectorAll('[data-maps-filter]').forEach((btn) =>
    btn.addEventListener('click', () => {
      Sound.tap();
      app.mapsFilter = btn.dataset.mapsFilter;
      render();
    })
  );

  appEl.querySelectorAll('[data-toggle-chapter]').forEach((btn) =>
    btn.addEventListener('click', () => {
      Sound.tap();
      const ch = btn.dataset.toggleChapter;
      if (app.expandedChapters.has(ch)) app.expandedChapters.delete(ch);
      else app.expandedChapters.add(ch);
      saveScroll();
      render();
      restoreScroll();
    })
  );

  document.getElementById('open-curriculum-btn')?.addEventListener('click', showOfficialCurriculumModal);

  // Quiz setup
  appEl.querySelectorAll('[data-qs-mode]').forEach((b) =>
    b.addEventListener('click', () => {
      Sound.tap();
      app.quizSetup.mode = b.dataset.qsMode;
      render();
    })
  );
  appEl.querySelectorAll('[data-qs-style]').forEach((b) =>
    b.addEventListener('click', () => {
      Sound.tap();
      app.quizSetup.style = b.dataset.qsStyle;
      render();
    })
  );
  appEl.querySelectorAll('[data-qs-scope]').forEach((b) =>
    b.addEventListener('click', () => {
      Sound.tap();
      app.quizSetup.scope = b.dataset.qsScope;
      render();
    })
  );
  document.getElementById('qs-chapter-select')?.addEventListener('change', (e) => {
    app.quizSetup.selectedChapter = e.target.value;
    render();
  });
  document.getElementById('qs-sg-select')?.addEventListener('change', (e) => {
    app.quizSetup.selectedSubGroup = e.target.value;
    render();
  });
  appEl.querySelectorAll('[data-qs-multi]').forEach((b) =>
    b.addEventListener('click', () => {
      Sound.tap();
      const ch = b.dataset.qsMulti;
      if (app.quizSetup.selectedMultiChapters.has(ch)) app.quizSetup.selectedMultiChapters.delete(ch);
      else app.quizSetup.selectedMultiChapters.add(ch);
      render();
    })
  );
  document.getElementById('qs-shuffle-toggle')?.addEventListener('click', () => {
    app.quizSetup.shuffle = !app.quizSetup.shuffle;
    Sound.toggle(app.quizSetup.shuffle);
    render();
  });
  document.getElementById('start-quiz-btn')?.addEventListener('click', () => {
    startQuiz(computeSetupPool(), app.quizSetup.mode, app.quizSetup.style, app.quizSetup.shuffle);
  });

  // Mistakes
  document.getElementById('revise-mistakes-btn')?.addEventListener('click', () => {
    startQuiz(app.points.filter((p) => app.prefs.mistakes.includes(p.id)), 'PRACTICE', 'CBSE', true);
  });
  document.getElementById('clear-mistakes-btn')?.addEventListener('click', () => {
    Sound.tap();
    app.prefs.mistakes = [];
    savePrefs();
    render();
    showToast('Mistake bank cleared');
  });
  appEl.querySelectorAll('[data-remove-mistake]').forEach((b) =>
    b.addEventListener('click', () => {
      Sound.tap();
      app.prefs.mistakes = app.prefs.mistakes.filter((id) => id !== b.dataset.removeMistake);
      savePrefs();
      render();
    })
  );

  // Settings
  appEl.querySelectorAll('[data-setting-info]').forEach((b) =>
    b.addEventListener('click', () => {
      const k = b.dataset.settingInfo;
      Sound.info();
      if (app.expandedSettingsInfo.has(k)) app.expandedSettingsInfo.delete(k);
      else app.expandedSettingsInfo.add(k);
      saveScroll();
      render();
      restoreScroll();
    })
  );
  document.getElementById('setting-name-input')?.addEventListener('change', (e) => {
    app.prefs.studentName = e.target.value.trim().slice(0, 32);
    savePrefs();
    showToast('Name saved');
  });
  document.getElementById('setting-theme')?.addEventListener('change', (e) => {
    Sound.tap();
    app.prefs.themeMode = e.target.value;
    savePrefs();
    applyTheme();
  });
  document.getElementById('setting-technique')?.addEventListener('change', (e) => {
    Sound.tap();
    app.prefs.pinPointingMode = e.target.value;
    savePrefs();
  });
  document.getElementById('setting-tolerance')?.addEventListener('change', (e) => {
    Sound.tap();
    app.prefs.hitRadiusLevel = e.target.value;
    savePrefs();
  });
  appEl.querySelectorAll('[data-pref-toggle]').forEach((b) =>
    b.addEventListener('click', () => {
      const k = b.dataset.prefToggle;
      app.prefs[k] = !app.prefs[k];
      if (k === 'soundEnabled') setSoundEnabled(app.prefs.soundEnabled);
      Sound.toggle(app.prefs[k]);
      savePrefs();
      saveScroll();
      render();
      restoreScroll();
    })
  );
  document.getElementById('settings-curriculum')?.addEventListener('click', showOfficialCurriculumModal);
  document.getElementById('settings-disclaimer')?.addEventListener('click', () => showDisclaimerModal(false));
  document.getElementById('settings-about')?.addEventListener('click', showAboutModal);
  document.getElementById('settings-check-update')?.addEventListener('click', () => {
    Sound.tap();
    checkForSwUpdate(true);
  });
  document.getElementById('install-pwa-btn')?.addEventListener('click', async () => {
    if (!app.deferredInstallPrompt) return;
    Sound.tap();
    app.deferredInstallPrompt.prompt();
    const res = await app.deferredInstallPrompt.userChoice.catch(() => null);
    if (res?.outcome === 'accepted') showToast('PinPoint SST installed!');
    app.deferredInstallPrompt = null;
    render();
  });
  document.getElementById('settings-reset')?.addEventListener('click', () => {
    Sound.back();
    openModal({
      title: 'Reset all progress?',
      compact: true,
      bodyHtml: `<p style="margin:0;font-size:13.5px">This clears your accuracy stats, chapter mastery, and mistake bank. Settings remain intact.</p>`,
      footHtml: `
        <button class="btn btn-soft" style="flex:1" id="reset-cancel">Cancel</button>
        <button class="btn btn-danger" style="flex:1" id="reset-confirm">Reset</button>`
    });
    document.getElementById('reset-cancel')?.addEventListener('click', closeModal);
    document.getElementById('reset-confirm')?.addEventListener('click', () => {
      app.prefs.mistakes = [];
      app.prefs.mastery = {};
      app.prefs.totalAnswered = 0;
      app.prefs.totalCorrect = 0;
      app.prefs.bestStreak = 0;
      savePrefs();
      closeModal();
      render();
      showToast('Progress reset');
    });
  });
}

function bindExploreEvents() {
  document.getElementById('explore-back')?.addEventListener('click', () => {
    Sound.back();
    destroyMap();
    app.explore = null;
    render();
    restoreScroll();
  });
  document.getElementById('explore-start-quiz')?.addEventListener('click', () => {
    const pts = getExploreFiltered();
    startQuiz(pts, 'PRACTICE', 'CBSE', true);
  });
  appEl.querySelectorAll('[data-ex-filter]').forEach((b) =>
    b.addEventListener('click', () => {
      Sound.tap();
      app.explore.filterSubGroup = b.dataset.exFilter;
      const visible = getExploreFiltered();
      if (visible.length) app.explore.selectedId = visible[0].id;
      render();
      mountExploreMap();
    })
  );
  document.getElementById('explore-labels-btn')?.addEventListener('click', (e) => {
    app.explore.showLabels = !app.explore.showLabels;
    Sound.toggle(app.explore.showLabels);
    e.currentTarget.classList.toggle('active', app.explore.showLabels);
    app.mapInstance?.setState({ showLabels: app.explore.showLabels });
  });
  document.getElementById('explore-reset-btn')?.addEventListener('click', () => {
    Sound.tap();
    app.mapInstance?.resetZoom(true);
  });
  document.getElementById('explore-prev')?.addEventListener('click', () => {
    const visible = getExploreFiltered();
    const idx = Math.max(0, visible.findIndex((p) => p.id === app.explore.selectedId));
    app.explore.selectedId = visible[(idx - 1 + visible.length) % visible.length].id;
    Sound.tap();
    updateExploreView();
  });
  document.getElementById('explore-next')?.addEventListener('click', () => {
    const visible = getExploreFiltered();
    const idx = Math.max(0, visible.findIndex((p) => p.id === app.explore.selectedId));
    app.explore.selectedId = visible[(idx + 1) % visible.length].id;
    Sound.tap();
    updateExploreView();
  });
}

function bindQuizEvents() {
  const q = app.quiz;
  if (!q) return;
  const item = q.items[q.index];

  document.getElementById('quiz-back')?.addEventListener('click', showLeaveQuizModal);
  document.getElementById('quiz-info-btn')?.addEventListener('click', showQuizInstructions);
  document.getElementById('quiz-reset-btn')?.addEventListener('click', () => {
    Sound.tap();
    app.mapInstance?.resetZoom(true);
  });

  document.getElementById('quiz-hint-btn')?.addEventListener('click', () => {
    Sound.hint();
    q.hintShown = true;
    const dock = document.getElementById('quiz-dock');
    if (dock && !dock.querySelector('.quiz-hint-banner')) {
      const b = document.createElement('div');
      b.className = 'quiz-hint-banner';
      b.textContent =
        currentQuizCanvasMode() === 'QUIZ_BRUSH'
          ? `Hint: ${brushRegionHint(item.point.id)}`
          : item.taskMode === 'IDENTIFY'
            ? hintText(item.point)
            : `Hint: Look in ${item.point.state}`;
      dock.prepend(b);
    }
  });

  document.getElementById('quiz-skip-btn')?.addEventListener('click', () => {
    Sound.skip();
    if (q.mode === 'PRACTICE' && !q.skippedIds.includes(item.point.id)) {
      q.skippedIds.push(item.point.id);
      q.items.push(item);
      showToast('Skipped — added to end for retry');
    } else if (!q.missedPoints.some((m) => m.id === item.point.id)) {
      q.missedPoints.push(item.point);
    }
    nextQuizQuestion();
  });

  // Check fixed center pin
  document.getElementById('quiz-check-pin-btn')?.addEventListener('click', () => {
    if (!app.mapInstance) return;
    Sound.submit();
    submitPinDrop(app.mapInstance.getCenterNorm());
  });

  // Check typed identify answer
  const typeInput = document.getElementById('quiz-type-input');
  const typeBtn = document.getElementById('quiz-check-text-btn');
  if (typeInput) {
    typeInput.addEventListener('input', (e) => {
      q.typedAnswer = e.target.value;
      if (typeBtn) typeBtn.disabled = q.typedAnswer.trim().length < 2;
    });
    typeInput.addEventListener('keydown', (e) => {
      if (e.key === 'Enter' && q.typedAnswer.trim().length >= 2) {
        e.preventDefault();
        Sound.submit();
        const ok = isAnswerMatch(q.typedAnswer, item.point);
        recordAnswer(item, ok, ok ? `Your answer: ${q.typedAnswer.trim()}` : `You entered: ${q.typedAnswer.trim()}`);
      }
    });
  }
  typeBtn?.addEventListener('click', () => {
    Sound.submit();
    const ok = isAnswerMatch(q.typedAnswer, item.point);
    recordAnswer(item, ok, ok ? `Your answer: ${q.typedAnswer.trim()}` : `You entered: ${q.typedAnswer.trim()}`);
  });

  // Check state selection
  document.getElementById('quiz-check-state-btn')?.addEventListener('click', () => {
    Sound.submit();
    const ok = evaluateSelectedStates(q.selectedStateIds, item.point.id);
    recordAnswer(item, ok);
  });

  // Brush controls
  document.getElementById('quiz-undo-btn')?.addEventListener('click', () => {
    Sound.tap();
    q.brushStrokes.pop();
    app.mapInstance?.requestDraw();
    app.mapInstance?.opts.onBrushChange?.();
  });
  document.getElementById('quiz-clear-btn')?.addEventListener('click', () => {
    Sound.tap();
    q.brushStrokes.length = 0;
    app.mapInstance?.requestDraw();
    app.mapInstance?.opts.onBrushChange?.();
  });
  document.getElementById('quiz-check-brush-btn')?.addEventListener('click', () => {
    Sound.submit();
    const flat = q.brushStrokes.flat();
    const { isCorrect, insidePct } = evaluateBrushPoints(flat, item.point.id);
    recordAnswer(item, isCorrect, `${insidePct}% of your shading overlapped the official belt.`);
  });

  document.getElementById('quiz-next-btn')?.addEventListener('click', nextQuizQuestion);
}

function bindSummaryEvents() {
  document.getElementById('summary-revise-btn')?.addEventListener('click', () => {
    const pts = app.summary.missedPoints.slice();
    startQuiz(pts, 'PRACTICE', 'CBSE', true);
  });
  document.getElementById('summary-home-btn')?.addEventListener('click', () => {
    Sound.back();
    app.summary = null;
    app.tab = 'home';
    render();
    restoreScroll();
  });
}

// ========== PWA SERVICE WORKER & AUTO-UPDATE BANNER ==========
function showUpdateBanner(worker) {
  app.waitingWorker = worker;
  updateBannerEl.hidden = false;
}

updateBannerEl.addEventListener('click', () => {
  if (app.waitingWorker) {
    Sound.submit();
    updateBannerEl.disabled = true;
    const txt = updateBannerEl.querySelector('.update-text');
    if (txt) txt.textContent = 'Updating PinPoint SST…';
    app.waitingWorker.postMessage({ type: 'SKIP_WAITING' });
  } else {
    window.location.reload();
  }
});

let swRegistration = null;
let refreshing = false;

async function registerServiceWorker() {
  if (!('serviceWorker' in navigator)) return;
  try {
    swRegistration = await navigator.serviceWorker.register('./sw.js', { updateViaCache: 'none' });

    // If a new worker is already waiting (e.g., downloaded on prior load), show banner immediately
    if (swRegistration.waiting && navigator.serviceWorker.controller) {
      showUpdateBanner(swRegistration.waiting);
    }

    swRegistration.addEventListener('updatefound', () => {
      const installing = swRegistration.installing;
      if (!installing) return;
      installing.addEventListener('statechange', () => {
        if (installing.state === 'installed' && navigator.serviceWorker.controller) {
          // New update downloaded in the background — prompt the user cleanly
          showUpdateBanner(installing);
        }
      });
    });

    // Reload cleanly once the newly activated SW takes control
    navigator.serviceWorker.addEventListener('controllerchange', () => {
      if (refreshing) return;
      refreshing = true;
      window.location.reload();
    });

    // Check for updates whenever the user returns to the app or reconnects online
    document.addEventListener('visibilitychange', () => {
      if (document.visibilityState === 'visible') checkForSwUpdate(false);
    });
    window.addEventListener('online', () => {
      checkForSwUpdate(false);
      if (!app.explore && !app.quiz && !app.summary && app.tab === 'home') render();
    });
    window.addEventListener('offline', () => {
      if (!app.explore && !app.quiz && !app.summary && app.tab === 'home') render();
    });
  } catch (err) {
    console.warn('Service Worker registration failed:', err);
  }
}

async function checkForSwUpdate(manualFeedback) {
  if (!swRegistration) {
    if (manualFeedback) showToast('Offline cache ready.');
    return;
  }
  try {
    await swRegistration.update();
    if (swRegistration.waiting && navigator.serviceWorker.controller) {
      showUpdateBanner(swRegistration.waiting);
    } else if (manualFeedback) {
      showToast(navigator.onLine ? 'You are on the latest version!' : 'Offline — connect once to check updates.');
    }
  } catch {
    if (manualFeedback) showToast('Offline — using cached version.');
  }
}

// Capture Chrome Android install prompt
window.addEventListener('beforeinstallprompt', (e) => {
  e.preventDefault();
  app.deferredInstallPrompt = e;
  if (app.tab === 'settings' && !app.explore && !app.quiz && !app.summary) render();
});

window.addEventListener('appinstalled', () => {
  app.deferredInstallPrompt = null;
  showToast('PinPoint SST added to home screen!');
});

// ========== BOOTSTRAP ==========
async function init() {
  setSoundEnabled(app.prefs.soundEnabled);
  applyTheme();

  try {
    if (splashStatusEl) splashStatusEl.textContent = 'Loading map syllabus…';
    const res = await fetch('./assets/map_data.json');
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    app.points = await res.json();
    buildCatalog();
  } catch (err) {
    console.error('Failed to load map_data.json:', err);
    if (splashStatusEl) splashStatusEl.textContent = 'Could not load map data. Please reload.';
    return;
  }

  // Render UI immediately; decode 800×943 state mask asynchronously in the background
  render();
  appEl.hidden = false;
  requestAnimationFrame(() => {
    splashEl.classList.add('fade-out');
    setTimeout(() => {
      splashEl.hidden = true;
    }, 260);
  });

  // First-visit disclaimer gate
  if (!app.prefs.disclaimerAccepted) {
    showDisclaimerModal(true);
  }

  // Decode state border mask in background for zero launch delay
  loadStateMask('./assets/india_state_mask.png').then(() => {
    app.mapInstance?.requestDraw();
  });

  // Register offline-first Service Worker & auto-update listener
  registerServiceWorker();
}

init();
