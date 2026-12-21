// Interactive 4K Canvas 2D India Political Map renderer with smooth pan, pinch-zoom,
// state shading, clipped brush painting, 1s hold-to-pin, fixed center crosshair, and
// exact precision dots for correct pin-drop answers.

import {
  AREA_COLOR_BY_POINT_ID,
  COVERED_STATES_BY_BRUSH_ID,
  PRODUCER_STATES_BY_POINT_ID,
  STATE_CENTER_COORDS,
  STATE_SHORT_NAMES,
  buildClippedBrushCanvas,
  buildStateOverlayCanvas,
  getInteractionMode,
  hexToRgba,
  stateIdAt
} from './data/stateMask.js';
import { styleFor } from './data/subGroups.js';
import { Sound } from './data/soundEffects.js';

const MAP_ASPECT = 1600 / 1886;
const MIN_ZOOM = 1;
const MAX_ZOOM = 6.5;

export class IndiaMapCanvas {
  constructor(canvas, opts = {}) {
    this.canvas = canvas;
    this.ctx = canvas.getContext('2d');
    this.opts = opts;

    this.mapImg = new Image();
    this.mapReady = false;
    this.mapImg.onload = () => {
      this.mapReady = true;
      this.requestDraw();
      opts.onMapReady?.();
    };
    this.mapImg.src = opts.mapSrc || './assets/india_political_map.png';

    // Camera state (zoom >= 1, panX/panY in CSS pixels from center)
    this.zoom = 1;
    this.panX = 0;
    this.panY = 0;
    this.viewW = 1;
    this.viewH = 1;
    this.dpr = Math.min(window.devicePixelRatio || 1, 2);
    this.animId = null;
    this.drawQueued = false;

    // Scene state
    this.state = {
      mode: 'EXPLORE', // EXPLORE | QUIZ_PIN_CENTER | QUIZ_PIN_HOLD | QUIZ_STATE | QUIZ_BRUSH | QUIZ_IDENTIFY
      points: [],
      selectedPointId: null,
      showLabels: true,
      targetPoint: null,
      quizResult: null, // { isCorrect, userDrop: {x,y} | null, distPct }
      tolerancePct: 3.5,
      selectedStateIds: new Set(),
      exploreStateId: 0,
      brushStrokes: [], // Array<Array<[nx, ny]>>
      showTargetAreaReveal: false,
      revealLabel: false,
      isDark: false
    };

    // Gesture state
    this.pointers = new Map();
    this.lastPinchDist = 0;
    this.lastPinchMid = null;
    this.dragMoved = false;
    this.downInfo = null;
    this.holdTimer = null;
    this.holdStartMs = 0;
    this.holdScreenPt = null;
    this.holdRaf = null;
    this.activeBrushStroke = null;
    this.lastTapTime = 0;

    this._resizeObserver = new ResizeObserver(() => this.resize());
    this._resizeObserver.observe(canvas);
    this._bindEvents();
    this.resize();
  }

  destroy() {
    this._cancelHold();
    if (this.animId) cancelAnimationFrame(this.animId);
    this._resizeObserver.disconnect();
    this.canvas.removeEventListener('pointerdown', this._onPointerDown);
    this.canvas.removeEventListener('pointermove', this._onPointerMove);
    this.canvas.removeEventListener('pointerup', this._onPointerUp);
    this.canvas.removeEventListener('pointercancel', this._onPointerUp);
    this.canvas.removeEventListener('wheel', this._onWheel);
  }

  setState(patch) {
    Object.assign(this.state, patch);
    this.requestDraw();
  }

  resize() {
    const rect = this.canvas.getBoundingClientRect();
    this.viewW = Math.max(1, rect.width);
    this.viewH = Math.max(1, rect.height);
    this.dpr = Math.min(window.devicePixelRatio || 1, 2);
    this.canvas.width = Math.round(this.viewW * this.dpr);
    this.canvas.height = Math.round(this.viewH * this.dpr);
    this._clampPan();
    this.requestDraw();
  }

  // Geometry of the fitted map rect in CSS pixels
  _getMapRect() {
    const vw = this.viewW;
    const vh = this.viewH;
    let baseW = vw;
    let baseH = baseW / MAP_ASPECT;
    if (baseH > vh) {
      baseH = vh;
      baseW = baseH * MAP_ASPECT;
    }
    const w = baseW * this.zoom;
    const h = baseH * this.zoom;
    const left = (vw - w) / 2 + this.panX;
    const top = (vh - h) / 2 + this.panY;
    return { left, top, w, h, baseW, baseH };
  }

  normToScreen(nx, ny) {
    const r = this._getMapRect();
    return {
      x: r.left + (nx / 100) * r.w,
      y: r.top + (ny / 100) * r.h
    };
  }

  screenToNorm(sx, sy) {
    const r = this._getMapRect();
    return {
      x: ((sx - r.left) / r.w) * 100,
      y: ((sy - r.top) / r.h) * 100
    };
  }

  getCenterNorm() {
    return this.screenToNorm(this.viewW / 2, this.viewH / 2);
  }

  getToleranceRadiusPx(pct) {
    const r = this._getMapRect();
    return (pct / 100) * r.w;
  }

  _clampPan() {
    const r = this._getMapRect();
    const maxX = Math.max(0, (r.w - this.viewW) / 2 + this.viewW * 0.42);
    const maxY = Math.max(0, (r.h - this.viewH) / 2 + this.viewH * 0.42);
    this.panX = Math.max(-maxX, Math.min(maxX, this.panX));
    this.panY = Math.max(-maxY, Math.min(maxY, this.panY));
  }

  resetZoom(animate = true) {
    this._animateTo(1, 0, 0, animate ? 220 : 0);
  }

  zoomBy(factor) {
    const nextZoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, this.zoom * factor));
    const ratio = nextZoom / this.zoom;
    this.zoom = nextZoom;
    this.panX *= ratio;
    this.panY *= ratio;
    this._clampPan();
    this.requestDraw();
    this.opts.onZoomChange?.(this.zoom);
  }

  focusOn(nx, ny, targetZoom = null, duration = 260) {
    const z = targetZoom != null ? Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, targetZoom)) : this.zoom;
    const baseW = Math.min(this.viewW, this.viewH * MAP_ASPECT);
    const baseH = baseW / MAP_ASPECT;
    const w = baseW * z;
    const h = baseH * z;
    const desiredPanX = -((nx / 100 - 0.5) * w);
    const desiredPanY = -((ny / 100 - 0.5) * h);
    this._animateTo(z, desiredPanX, desiredPanY, duration);
  }

  _animateTo(targetZoom, targetPanX, targetPanY, duration) {
    if (this.animId) cancelAnimationFrame(this.animId);
    if (duration <= 0) {
      this.zoom = targetZoom;
      this.panX = targetPanX;
      this.panY = targetPanY;
      this._clampPan();
      this.requestDraw();
      this.opts.onZoomChange?.(this.zoom);
      return;
    }
    const sZ = this.zoom;
    const sX = this.panX;
    const sY = this.panY;
    const start = performance.now();
    const step = (now) => {
      const t = Math.min(1, (now - start) / duration);
      const ease = 1 - Math.pow(1 - t, 3);
      this.zoom = sZ + (targetZoom - sZ) * ease;
      this.panX = sX + (targetPanX - sX) * ease;
      this.panY = sY + (targetPanY - sY) * ease;
      this._clampPan();
      this.requestDraw();
      if (t < 1) {
        this.animId = requestAnimationFrame(step);
      } else {
        this.animId = null;
        this.opts.onZoomChange?.(this.zoom);
      }
    };
    this.animId = requestAnimationFrame(step);
  }

  _bindEvents() {
    this._onPointerDown = this._handleDown.bind(this);
    this._onPointerMove = this._handleMove.bind(this);
    this._onPointerUp = this._handleUp.bind(this);
    this._onWheel = this._handleWheel.bind(this);
    this.canvas.addEventListener('pointerdown', this._onPointerDown);
    this.canvas.addEventListener('pointermove', this._onPointerMove);
    this.canvas.addEventListener('pointerup', this._onPointerUp);
    this.canvas.addEventListener('pointercancel', this._onPointerUp);
    this.canvas.addEventListener('wheel', this._onWheel, { passive: false });
  }

  _localPt(e) {
    const rect = this.canvas.getBoundingClientRect();
    return { x: e.clientX - rect.left, y: e.clientY - rect.top };
  }

  _handleDown(e) {
    if (this.animId) {
      cancelAnimationFrame(this.animId);
      this.animId = null;
    }
    this.canvas.setPointerCapture?.(e.pointerId);
    const pt = this._localPt(e);
    this.pointers.set(e.pointerId, pt);

    if (this.pointers.size === 2) {
      this._cancelHold();
      this.activeBrushStroke = null;
      const [a, b] = Array.from(this.pointers.values());
      this.lastPinchDist = Math.hypot(b.x - a.x, b.y - a.y);
      this.lastPinchMid = { x: (a.x + b.x) / 2, y: (a.y + b.y) / 2 };
      this.dragMoved = true;
      return;
    }

    if (this.pointers.size === 1) {
      this.dragMoved = false;
      this.downInfo = { x: pt.x, y: pt.y, time: performance.now() };

      // Freehand brush mode starts painting immediately on 1 finger
      if (this.state.mode === 'QUIZ_BRUSH' && !this.state.quizResult) {
        const n = this.screenToNorm(pt.x, pt.y);
        if (n.x >= 0 && n.x <= 100 && n.y >= 0 && n.y <= 100) {
          this.activeBrushStroke = [[n.x, n.y]];
          this.state.brushStrokes.push(this.activeBrushStroke);
          this.requestDraw();
          this.opts.onBrushChange?.();
        }
        return;
      }

      // 1-second Hold-to-Pin mode
      if (this.state.mode === 'QUIZ_PIN_HOLD' && !this.state.quizResult) {
        this.holdScreenPt = pt;
        this.holdStartMs = performance.now();
        const tickHold = () => {
          if (!this.holdScreenPt) return;
          const p = Math.min(1, (performance.now() - this.holdStartMs) / 1000);
          this.requestDraw();
          if (p >= 1) {
            const norm = this.screenToNorm(this.holdScreenPt.x, this.holdScreenPt.y);
            this._cancelHold();
            Sound.holdDone();
            this.opts.onPinDrop?.(norm);
            return;
          }
          this.holdRaf = requestAnimationFrame(tickHold);
        };
        this.holdRaf = requestAnimationFrame(tickHold);
      }
    }
  }

  _handleMove(e) {
    if (!this.pointers.has(e.pointerId)) return;
    const prev = this.pointers.get(e.pointerId);
    const pt = this._localPt(e);
    this.pointers.set(e.pointerId, pt);

    if (this.pointers.size === 2) {
      const [a, b] = Array.from(this.pointers.values());
      const dist = Math.hypot(b.x - a.x, b.y - a.y);
      const mid = { x: (a.x + b.x) / 2, y: (a.y + b.y) / 2 };
      if (this.lastPinchDist > 8 && this.lastPinchMid) {
        const scale = dist / this.lastPinchDist;
        const nextZoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, this.zoom * scale));
        const actualScale = nextZoom / this.zoom;
        const cx = this.viewW / 2;
        const cy = this.viewH / 2;
        const dx = mid.x - this.lastPinchMid.x;
        const dy = mid.y - this.lastPinchMid.y;
        this.panX = (this.panX + cx - this.lastPinchMid.x) * actualScale - (cx - mid.x) + dx * 0;
        this.panY = (this.panY + cy - this.lastPinchMid.y) * actualScale - (cy - mid.y) + dy * 0;
        this.zoom = nextZoom;
        this._clampPan();
        this.requestDraw();
        this.opts.onZoomChange?.(this.zoom);
      }
      this.lastPinchDist = dist;
      this.lastPinchMid = mid;
      return;
    }

    if (this.pointers.size === 1) {
      // Brush stroke
      if (this.activeBrushStroke) {
        const n = this.screenToNorm(pt.x, pt.y);
        const last = this.activeBrushStroke[this.activeBrushStroke.length - 1];
        if (!last || Math.hypot(n.x - last[0], n.y - last[1]) >= 0.45) {
          this.activeBrushStroke.push([
            Math.max(0, Math.min(100, n.x)),
            Math.max(0, Math.min(100, n.y))
          ]);
          this.requestDraw();
          this.opts.onBrushChange?.();
        }
        return;
      }

      const distFromDown = this.downInfo ? Math.hypot(pt.x - this.downInfo.x, pt.y - this.downInfo.y) : 0;
      if (distFromDown > 7) {
        this.dragMoved = true;
        this._cancelHold();
      }
      if (this.dragMoved) {
        this.panX += pt.x - prev.x;
        this.panY += pt.y - prev.y;
        this._clampPan();
        this.requestDraw();
      }
    }
  }

  _handleUp(e) {
    const pt = this._localPt(e);
    this.pointers.delete(e.pointerId);
    this._cancelHold();

    if (this.activeBrushStroke) {
      this.activeBrushStroke = null;
      this.requestDraw();
      this.opts.onBrushChange?.();
      return;
    }

    if (this.pointers.size === 0) {
      this.lastPinchDist = 0;
      this.lastPinchMid = null;
      if (!this.dragMoved && this.downInfo) {
        this._handleTap(pt);
      }
      this.downInfo = null;
    }
  }

  _handleWheel(e) {
    e.preventDefault();
    const pt = this._localPt(e);
    const factor = e.deltaY < 0 ? 1.18 : 1 / 1.18;
    const nextZoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, this.zoom * factor));
    const ratio = nextZoom / this.zoom;
    const cx = this.viewW / 2;
    const cy = this.viewH / 2;
    this.panX = (this.panX + cx - pt.x) * ratio - (cx - pt.x);
    this.panY = (this.panY + cy - pt.y) * ratio - (cy - pt.y);
    this.zoom = nextZoom;
    this._clampPan();
    this.requestDraw();
    this.opts.onZoomChange?.(this.zoom);
  }

  _cancelHold() {
    if (this.holdRaf) {
      cancelAnimationFrame(this.holdRaf);
      this.holdRaf = null;
    }
    this.holdScreenPt = null;
    this.requestDraw();
  }

  _handleTap(pt) {
    const now = performance.now();
    // Explore mode pin hit-test first
    if (this.state.mode === 'EXPLORE') {
      const hitPin = this._findPinAt(pt.x, pt.y);
      if (hitPin) {
        Sound.tap();
        this.opts.onSelectPoint?.(hitPin);
        return;
      }
      // Double-tap zooms in/out
      if (now - this.lastTapTime < 280) {
        this.lastTapTime = 0;
        const n = this.screenToNorm(pt.x, pt.y);
        if (this.zoom < 1.8) this.focusOn(n.x, n.y, 2.6, 220);
        else this.resetZoom(true);
        return;
      }
      this.lastTapTime = now;
      // Check if selected point is a state/area explore card -> tap state to inspect
      const norm = this.screenToNorm(pt.x, pt.y);
      const sid = stateIdAt(norm.x, norm.y);
      if (sid) this.opts.onTapState?.(sid);
      return;
    }

    if (this.state.mode === 'QUIZ_STATE' && !this.state.quizResult) {
      const norm = this.screenToNorm(pt.x, pt.y);
      const sid = stateIdAt(norm.x, norm.y);
      if (sid) {
        Sound.tap();
        this.opts.onTapState?.(sid);
      }
      return;
    }

    // Double-tap zoom during quiz pin modes too
    if (now - this.lastTapTime < 280) {
      this.lastTapTime = 0;
      const n = this.screenToNorm(pt.x, pt.y);
      if (this.zoom < 1.8) this.focusOn(n.x, n.y, 2.6, 220);
      else this.resetZoom(true);
      return;
    }
    this.lastTapTime = now;
  }

  _findPinAt(sx, sy) {
    let best = null;
    let bestD = 30;
    for (const p of this.state.points) {
      if (getInteractionMode(p) !== 'PIN_DROP') continue;
      const sp = this.normToScreen(p.x, p.y);
      // Pin tip is at (sp.x, sp.y), head sits slightly above
      const d = Math.min(
        Math.hypot(sx - sp.x, sy - sp.y),
        Math.hypot(sx - sp.x, sy - (sp.y - 16))
      );
      if (d < bestD) {
        bestD = d;
        best = p;
      }
    }
    return best;
  }

  requestDraw() {
    if (this.drawQueued) return;
    this.drawQueued = true;
    requestAnimationFrame(() => {
      this.drawQueued = false;
      this.draw();
    });
  }

  draw() {
    const ctx = this.ctx;
    ctx.save();
    ctx.scale(this.dpr, this.dpr);

    // Fill background with exact ocean color of map
    ctx.fillStyle = '#C7FEFF';
    ctx.fillRect(0, 0, this.viewW, this.viewH);

    const r = this._getMapRect();

    // 1. High-resolution India political map
    if (this.mapReady) {
      ctx.imageSmoothingEnabled = true;
      ctx.imageSmoothingQuality = 'high';
      ctx.drawImage(this.mapImg, r.left, r.top, r.w, r.h);
    }

    // 2. State shading & clipped area brush overlays
    this._drawOverlays(ctx, r);

    // 3. Freehand user brush strokes (in BRUSH_AREA quiz mode)
    if (this.state.brushStrokes && this.state.brushStrokes.length > 0) {
      ctx.save();
      ctx.lineCap = 'round';
      ctx.lineJoin = 'round';
      ctx.strokeStyle = 'rgba(2, 132, 199, 0.55)';
      ctx.lineWidth = Math.max(12, r.w * 0.042);
      for (const stroke of this.state.brushStrokes) {
        if (!stroke.length) continue;
        ctx.beginPath();
        stroke.forEach(([nx, ny], i) => {
          const px = r.left + (nx / 100) * r.w;
          const py = r.top + (ny / 100) * r.h;
          if (i === 0) ctx.moveTo(px, py);
          else ctx.lineTo(px, py);
        });
        if (stroke.length === 1) {
          const [nx, ny] = stroke[0];
          ctx.lineTo(r.left + (nx / 100) * r.w + 0.5, r.top + (ny / 100) * r.h);
        }
        ctx.stroke();
      }
      ctx.restore();
    }

    // 4. Pins / labels / quiz feedback indicators
    if (this.state.mode === 'EXPLORE') {
      this._drawExplorePins(ctx);
    } else {
      this._drawQuizMarkers(ctx, r);
    }

    // 5. Hold-to-pin circular progress ring (1s hold)
    if (this.holdScreenPt) {
      const progress = Math.min(1, (performance.now() - this.holdStartMs) / 1000);
      const { x, y } = this.holdScreenPt;
      ctx.save();
      ctx.beginPath();
      ctx.arc(x, y, 26, 0, Math.PI * 2);
      ctx.fillStyle = 'rgba(15, 45, 74, 0.14)';
      ctx.fill();
      ctx.lineWidth = 4;
      ctx.strokeStyle = 'rgba(255,255,255,0.85)';
      ctx.stroke();

      ctx.beginPath();
      ctx.arc(x, y, 26, -Math.PI / 2, -Math.PI / 2 + Math.PI * 2 * progress);
      ctx.lineWidth = 4.5;
      ctx.strokeStyle = '#DC2626';
      ctx.lineCap = 'round';
      ctx.stroke();

      ctx.beginPath();
      ctx.arc(x, y, 4.5, 0, Math.PI * 2);
      ctx.fillStyle = '#DC2626';
      ctx.fill();
      ctx.restore();
    }

    ctx.restore();
  }

  _drawOverlays(ctx, r) {
    const selectedPt =
      this.state.mode === 'EXPLORE'
        ? this.state.points.find((p) => p.id === this.state.selectedPointId) || null
        : this.state.targetPoint;

    if (this.state.mode === 'EXPLORE' && selectedPt) {
      const mode = getInteractionMode(selectedPt);
      if (mode === 'BRUSH_AREA') {
        const brush = buildClippedBrushCanvas(selectedPt.id);
        if (brush) ctx.drawImage(brush, r.left, r.top, r.w, r.h);
        const sids = COVERED_STATES_BY_BRUSH_ID[selectedPt.id] || [];
        this._drawStateLabelPills(ctx, sids);
      } else if (mode === 'STATE_SELECT') {
        const sids = PRODUCER_STATES_BY_POINT_ID[selectedPt.id] || [];
        const rgba = AREA_COLOR_BY_POINT_ID[selectedPt.id] || hexToRgba(styleFor(selectedPt.subGroup).color, 160);
        const colors = {};
        sids.forEach((id) => { colors[id] = rgba; });
        const ov = buildStateOverlayCanvas(colors);
        if (ov) ctx.drawImage(ov, r.left, r.top, r.w, r.h);
        this._drawStateLabelPills(ctx, sids);
      } else if (this.state.exploreStateId) {
        const ov = buildStateOverlayCanvas({ [this.state.exploreStateId]: [2, 132, 199, 75] });
        if (ov) ctx.drawImage(ov, r.left, r.top, r.w, r.h);
      }
      return;
    }

    // Quiz overlays
    const tp = this.state.targetPoint;
    if (!tp) return;
    const mode = getInteractionMode(tp);
    const res = this.state.quizResult;

    if (this.state.mode === 'QUIZ_IDENTIFY') {
      if (mode === 'BRUSH_AREA') {
        const brush = buildClippedBrushCanvas(
          tp.id,
          res ? (res.isCorrect ? [21, 128, 61, 175] : [220, 38, 38, 170]) : null
        );
        if (brush) ctx.drawImage(brush, r.left, r.top, r.w, r.h);
      } else if (mode === 'STATE_SELECT') {
        const sids = PRODUCER_STATES_BY_POINT_ID[tp.id] || [];
        const color = res
          ? (res.isCorrect ? [21, 128, 61, 170] : [220, 38, 38, 160])
          : (AREA_COLOR_BY_POINT_ID[tp.id] || [124, 58, 237, 165]);
        const colors = {};
        sids.forEach((id) => { colors[id] = color; });
        const ov = buildStateOverlayCanvas(colors);
        if (ov) ctx.drawImage(ov, r.left, r.top, r.w, r.h);
      }
      return;
    }

    if (this.state.mode === 'QUIZ_STATE') {
      const colors = {};
      if (!res) {
        for (const id of this.state.selectedStateIds) colors[id] = [2, 132, 199, 145];
      } else {
        const valid = new Set(PRODUCER_STATES_BY_POINT_ID[tp.id] || []);
        for (const id of this.state.selectedStateIds) {
          colors[id] = valid.has(id) ? [21, 128, 61, 175] : [220, 38, 38, 160];
        }
        for (const id of valid) {
          if (!colors[id]) colors[id] = [21, 128, 61, 155];
        }
      }
      const ov = buildStateOverlayCanvas(colors);
      if (ov) ctx.drawImage(ov, r.left, r.top, r.w, r.h);
      this._drawStateLabelPills(ctx, Array.from(Object.keys(colors).map(Number)));
      return;
    }

    if (this.state.mode === 'QUIZ_BRUSH' && (res || this.state.showTargetAreaReveal)) {
      const brush = buildClippedBrushCanvas(tp.id, res?.isCorrect ? [21, 128, 61, 170] : [22, 163, 74, 155]);
      if (brush) ctx.drawImage(brush, r.left, r.top, r.w, r.h);
      const sids = COVERED_STATES_BY_BRUSH_ID[tp.id] || [];
      this._drawStateLabelPills(ctx, sids);
    }
  }

  _drawStateLabelPills(ctx, sids) {
    if (!sids.length) return;
    ctx.save();
    ctx.font = '700 10.5px system-ui, sans-serif';
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    for (const id of sids) {
      const coords = STATE_CENTER_COORDS[id];
      const lbl = STATE_SHORT_NAMES[id];
      if (!coords || !lbl) continue;
      const p = this.normToScreen(coords[0], coords[1]);
      const tw = ctx.measureText(lbl).width;
      const pw = tw + 10;
      const ph = 18;
      ctx.fillStyle = 'rgba(255,255,255,0.92)';
      this._roundRect(ctx, p.x - pw / 2, p.y - ph / 2, pw, ph, 6);
      ctx.fill();
      ctx.strokeStyle = 'rgba(15,23,42,0.22)';
      ctx.lineWidth = 1;
      ctx.stroke();
      ctx.fillStyle = '#0F172A';
      ctx.fillText(lbl, p.x, p.y + 0.5);
    }
    ctx.restore();
  }

  _drawExplorePins(ctx) {
    const selectedId = this.state.selectedPointId;
    const pinPts = this.state.points.filter((p) => getInteractionMode(p) === 'PIN_DROP');
    // Draw unselected first so selected pin stays cleanly on top
    pinPts.sort((a, b) => (a.id === selectedId ? 1 : b.id === selectedId ? -1 : 0));

    for (const p of pinPts) {
      const sp = this.normToScreen(p.x, p.y);
      const st = styleFor(p.subGroup);
      const selected = p.id === selectedId;
      this._drawTeardropPin(ctx, sp.x, sp.y, st.color, selected ? 1.25 : 0.92, selected);
      if (this.state.showLabels || selected) {
        this._drawLabelPill(ctx, sp.x, sp.y + 10, p.name.split(' (')[0], selected, st.color);
      }
    }
  }

  _drawQuizMarkers(ctx, r) {
    const tp = this.state.targetPoint;
    if (!tp) return;
    const res = this.state.quizResult;
    const mode = getInteractionMode(tp);

    // Pre-marked pin in IDENTIFY mode
    if (this.state.mode === 'QUIZ_IDENTIFY' && mode === 'PIN_DROP') {
      const sp = this.normToScreen(tp.x, tp.y);
      const color = res ? (res.isCorrect ? '#15803D' : '#DC2626') : '#DC2626';
      this._drawPulseRing(ctx, sp.x, sp.y, color, res ? 16 : 22);
      this._drawTeardropPin(ctx, sp.x, sp.y, color, 1.18, true);
      if (res || this.state.revealLabel) {
        this._drawLabelPill(ctx, sp.x, sp.y + 11, tp.name.split(' (')[0], true, color);
      }
      return;
    }

    // Pin-drop quiz modes (before and after submit)
    if (!res) return;
    const tpScreen = this.normToScreen(tp.x, tp.y);
    const tolPx = (this.state.tolerancePct / 100) * r.w;

    // Tolerance radius dotted circle (preserved for both correct and wrong answers)
    ctx.save();
    ctx.beginPath();
    ctx.arc(tpScreen.x, tpScreen.y, tolPx, 0, Math.PI * 2);
    ctx.fillStyle = res.isCorrect ? 'rgba(21, 128, 61, 0.13)' : 'rgba(21, 128, 61, 0.10)';
    ctx.fill();
    ctx.setLineDash([6, 5]);
    ctx.lineWidth = 2;
    ctx.strokeStyle = '#15803D';
    ctx.stroke();
    ctx.restore();

    if (res.isCorrect) {
      // Main green pin (existing indicator preserved)
      this._drawTeardropPin(ctx, tpScreen.x, tpScreen.y, '#15803D', 1.1, true);
      this._drawLabelPill(ctx, tpScreen.x, tpScreen.y + 12, tp.name.split(' (')[0], true, '#15803D');

      // Subtle exact vs user-placed precision dots (only tiny indicators so focus stays clean)
      if (res.userDrop) {
        const up = this.normToScreen(res.userDrop.x, res.userDrop.y);
        const dist = Math.hypot(up.x - tpScreen.x, up.y - tpScreen.y);
        if (dist > 3) {
          ctx.save();
          ctx.beginPath();
          ctx.moveTo(up.x, up.y);
          ctx.lineTo(tpScreen.x, tpScreen.y);
          ctx.setLineDash([3, 3]);
          ctx.lineWidth = 1.4;
          ctx.strokeStyle = 'rgba(15, 23, 42, 0.55)';
          ctx.stroke();
          ctx.restore();
        }
        // Tiny green exact point dot
        this._drawMiniDot(ctx, tpScreen.x, tpScreen.y, '#15803D', 4);
        // Tiny blue user placed dot
        this._drawMiniDot(ctx, up.x, up.y, '#2563EB', 4);
      }
    } else {
      // Wrong answer: red user pin + dashed connector + green exact target pin
      if (res.userDrop) {
        const up = this.normToScreen(res.userDrop.x, res.userDrop.y);
        ctx.save();
        ctx.beginPath();
        ctx.moveTo(up.x, up.y);
        ctx.lineTo(tpScreen.x, tpScreen.y);
        ctx.setLineDash([5, 5]);
        ctx.lineWidth = 2.2;
        ctx.strokeStyle = '#DC2626';
        ctx.stroke();
        ctx.restore();
        this._drawTeardropPin(ctx, up.x, up.y, '#DC2626', 0.96, false);
      }
      this._drawTeardropPin(ctx, tpScreen.x, tpScreen.y, '#15803D', 1.15, true);
      this._drawLabelPill(ctx, tpScreen.x, tpScreen.y + 12, tp.name.split(' (')[0], true, '#15803D');
    }
  }

  _drawMiniDot(ctx, x, y, color, radius) {
    ctx.save();
    ctx.beginPath();
    ctx.arc(x, y, radius + 1.5, 0, Math.PI * 2);
    ctx.fillStyle = '#FFFFFF';
    ctx.fill();
    ctx.beginPath();
    ctx.arc(x, y, radius, 0, Math.PI * 2);
    ctx.fillStyle = color;
    ctx.fill();
    ctx.restore();
  }

  _drawPulseRing(ctx, x, y, color, radius) {
    ctx.save();
    ctx.beginPath();
    ctx.arc(x, y, radius, 0, Math.PI * 2);
    ctx.fillStyle = color === '#15803D' ? 'rgba(21,128,61,0.18)' : 'rgba(220,38,38,0.18)';
    ctx.fill();
    ctx.lineWidth = 2;
    ctx.strokeStyle = color;
    ctx.stroke();
    ctx.restore();
  }

  _drawTeardropPin(ctx, x, y, color, scale = 1, emphasize = false) {
    ctx.save();
    ctx.translate(x, y);
    ctx.scale(scale, scale);

    // Ground shadow ellipse
    ctx.beginPath();
    ctx.ellipse(0, 1, 5.5, 2.3, 0, 0, Math.PI * 2);
    ctx.fillStyle = 'rgba(0,0,0,0.22)';
    ctx.fill();

    // Teardrop silhouette pointing cleanly to (0, 0)
    ctx.beginPath();
    ctx.moveTo(0, 0);
    ctx.bezierCurveTo(-1.5, -6, -11, -13, -11, -20);
    ctx.arc(0, -20, 11, Math.PI, 0, false);
    ctx.bezierCurveTo(11, -13, 1.5, -6, 0, 0);
    ctx.closePath();

    ctx.fillStyle = color;
    ctx.fill();
    ctx.lineWidth = emphasize ? 2.2 : 1.7;
    ctx.strokeStyle = '#FFFFFF';
    ctx.stroke();

    // Inner dot
    ctx.beginPath();
    ctx.arc(0, -20, 4.2, 0, Math.PI * 2);
    ctx.fillStyle = '#FFFFFF';
    ctx.fill();

    ctx.restore();
  }

  _drawLabelPill(ctx, cx, topY, text, active, borderColor) {
    const clean = String(text || '').trim();
    if (!clean) return;
    ctx.save();
    ctx.font = active ? '800 11.5px system-ui, sans-serif' : '700 10.5px system-ui, sans-serif';
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    const maxLen = 22;
    const shown = clean.length > maxLen ? `${clean.slice(0, maxLen - 1)}…` : clean;
    const tw = ctx.measureText(shown).width;
    const pw = tw + 11;
    const ph = active ? 20 : 18;
    const rx = cx - pw / 2;
    const ry = topY - ph / 2;

    ctx.fillStyle = active ? '#0F172A' : 'rgba(255,255,255,0.93)';
    this._roundRect(ctx, rx, ry, pw, ph, 6);
    ctx.fill();
    ctx.lineWidth = active ? 1.5 : 1;
    ctx.strokeStyle = active ? borderColor : 'rgba(15,23,42,0.18)';
    ctx.stroke();

    ctx.fillStyle = active ? '#FFFFFF' : '#0F172A';
    ctx.fillText(shown, cx, topY + 0.5);
    ctx.restore();
  }

  _roundRect(ctx, x, y, w, h, r) {
    ctx.beginPath();
    ctx.moveTo(x + r, y);
    ctx.lineTo(x + w - r, y);
    ctx.quadraticCurveTo(x + w, y, x + w, y + r);
    ctx.lineTo(x + w, y + h - r);
    ctx.quadraticCurveTo(x + w, y + h, x + w - r, y + h);
    ctx.lineTo(x + r, y + h);
    ctx.quadraticCurveTo(x, y + h, x, y + h - r);
    ctx.lineTo(x, y + r);
    ctx.quadraticCurveTo(x, y, x + r, y);
    ctx.closePath();
  }
}
