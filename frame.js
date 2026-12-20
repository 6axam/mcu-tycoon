const NAME = 'mcu-tycoon';
function launchParam(name) {
  return new URLSearchParams(location.hash.slice(1)).get(name);
}

const saved = {
  get(key, fallback) {
    try {
      const v = JSON.parse(localStorage.getItem(`omarchy-game:${NAME}:${key}`));
      return v ?? fallback;
    } catch {
      return fallback;
    }
  },
  set(key, value) {
    try {
      localStorage.setItem(`omarchy-game:${NAME}:${key}`, JSON.stringify(value));
    } catch {}
  },
  remove(key) {
    try {
      localStorage.removeItem(`omarchy-game:${NAME}:${key}`);
    } catch {}
  },
};

// Seeded randomness, so #seed=1 plays the same round on every run.
const FIXED_SEED = launchParam('seed') !== null;
let _seed = Number(launchParam('seed') ?? Date.now()) >>> 0;
function random() {
  _seed = (_seed + 0x6d2b79f5) >>> 0;
  let t = Math.imul(_seed ^ (_seed >>> 15), _seed | 1);
  t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
  return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
}

let _audio = null,
  _muted = saved.get('muted', false);
function _unlockSound() {
  try {
    _audio ??= new AudioContext();
    _audio.resume();
  } catch {}
}
function sound(freq = 440, seconds = 0.1, type = 'square', slideTo = freq, volume = 0.15) {
  if (_muted || _audio?.state !== 'running') return;
  const t = _audio.currentTime,
    osc = _audio.createOscillator(),
    gain = _audio.createGain();
  osc.type = type;
  osc.frequency.setValueAtTime(freq, t);
  osc.frequency.exponentialRampToValueAtTime(Math.max(1, slideTo), t + seconds);
  gain.gain.setValueAtTime(volume, t);
  gain.gain.exponentialRampToValueAtTime(0.0001, t + seconds);
  osc.connect(gain).connect(_audio.destination);
  osc.start(t);
  osc.stop(t + seconds);
}
const $ = (id) => document.getElementById(id);
