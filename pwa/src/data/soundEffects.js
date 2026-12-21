// Offline Web Audio API warm pentatonic marimba/bell sounds (zero external audio files needed)
let ctx = null;
export let soundEnabled = true;

export function setSoundEnabled(v) {
  soundEnabled = Boolean(v);
}

function getCtx() {
  if (!soundEnabled) return null;
  if (!ctx && typeof window !== 'undefined') {
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (AudioCtx) ctx = new AudioCtx();
  }
  if (ctx && ctx.state === 'suspended') {
    ctx.resume().catch(() => {});
  }
  return ctx;
}

function playNotes(notes) {
  const ac = getCtx();
  if (!ac) return;
  const base = ac.currentTime + 0.005;
  for (const [freq, startSec, durSec, peak] of notes) {
    const osc = ac.createOscillator();
    const gain = ac.createGain();
    osc.type = 'sine';
    osc.frequency.setValueAtTime(freq, base + startSec);
    gain.gain.setValueAtTime(0.0001, base + startSec);
    gain.gain.linearRampToValueAtTime(peak, base + startSec + 0.008);
    gain.gain.exponentialRampToValueAtTime(0.0001, base + startSec + durSec);
    osc.connect(gain);
    gain.connect(ac.destination);
    osc.start(base + startSec);
    osc.stop(base + startSec + durSec + 0.02);
  }
}

export const Sound = {
  tap: () => playNotes([[523.25, 0, 0.055, 0.16]]),
  nav: () => playNotes([[440.0, 0, 0.06, 0.13], [587.33, 0.032, 0.08, 0.14]]),
  back: () => playNotes([[493.88, 0, 0.055, 0.12], [392.0, 0.03, 0.075, 0.11]]),
  toggle: (on) =>
    playNotes(
      on
        ? [[523.25, 0, 0.05, 0.13], [659.25, 0.026, 0.075, 0.14]]
        : [[587.33, 0, 0.05, 0.12], [440.0, 0.026, 0.075, 0.11]]
    ),
  info: () => playNotes([[659.25, 0, 0.095, 0.12]]),
  hint: () => playNotes([[523.25, 0, 0.12, 0.14], [659.25, 0.065, 0.13, 0.14]]),
  skip: () => playNotes([[392.0, 0, 0.055, 0.12], [493.88, 0.032, 0.07, 0.11]]),
  submit: () => playNotes([[523.25, 0, 0.08, 0.15], [783.99, 0.052, 0.12, 0.16]]),
  holdDone: () => playNotes([[659.25, 0, 0.12, 0.18]]),
  correct: () => playNotes([[523.25, 0, 0.18, 0.16], [659.25, 0.065, 0.18, 0.16], [783.99, 0.13, 0.22, 0.18]]),
  wrong: () => playNotes([[329.63, 0, 0.14, 0.15], [261.63, 0.105, 0.18, 0.16]]),
  fanfare: () => playNotes([[523.25, 0, 0.2, 0.15], [659.25, 0.08, 0.2, 0.15], [783.99, 0.16, 0.22, 0.16], [1046.5, 0.25, 0.28, 0.17]])
};
