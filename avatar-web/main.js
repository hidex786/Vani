import * as THREE from 'three';
import { GLTFLoader } from 'three/examples/jsm/loaders/GLTFLoader.js';
import { VRMLoaderPlugin, VRMUtils } from '@pixiv/three-vrm';

const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
document.body.appendChild(renderer.domElement);
const scene = new THREE.Scene();
const camera = new THREE.PerspectiveCamera(24, 1, 0.1, 50);
const sun = new THREE.DirectionalLight(0xffffff, 2);
sun.position.set(1, 2, 2);
scene.add(sun, new THREE.AmbientLight(0xffffff, 0.8));

let vrm = null;
let height = 1.6;
const state = { speaking: false, word: '', emotion: 'NORMAL', intensity: 50 };
let wordStart = 0;
let gesture = null;

// The whole body, head to toe, with room for raised arms.
function frame() {
  const w = window.innerWidth || 1;
  const h = window.innerHeight || 1;
  renderer.setSize(w, h);
  camera.aspect = w / h;
  const tall = height * 1.12;
  const wide = height * 0.75;
  const half = Math.tan(THREE.MathUtils.degToRad(camera.fov / 2));
  const distance = Math.max(tall / 2 / half, wide / 2 / half / camera.aspect);
  camera.position.set(0, height / 2, distance);
  camera.lookAt(0, height / 2, 0);
  camera.updateProjectionMatrix();
}
window.addEventListener('resize', frame);

// Arm poses as [upperZ, upperY, upperX, elbow] for the right arm; the left arm mirrors them.
const REST = [1.25, 0, 0, 0.15];
const GESTURES = {
  WAVE: { time: 2.0, right: [-0.3, 0.2, 0, 1.7], shake: 'elbow' },
  POINT: { time: 1.6, right: [0.35, 1.1, 0, 0.2] },
  NOD: { time: 1.2 },
  CLAP: { time: 1.8, right: [1.0, 1.0, 0, 1.3], left: [1.0, 1.0, 0, 1.3], shake: 'clap' },
  THINK: { time: 2.2, right: [1.2, 0.7, 0, 2.3] },
  EXPLAIN: { time: 2.0, right: [1.0, 0.5, 0, 1.4], left: [1.0, 0.5, 0, 1.4] },
  BOW: { time: 1.8 },
  THUMBS_UP: { time: 1.8, right: [0.95, 1.0, 0, 1.5], fist: true },
};

// emotion -> [expression, weight, head pitch, spine pitch]; positive pitch leans forward
const MOODS = {
  NORMAL: ['neutral', 0, 0, 0],
  HAPPY: ['happy', 0.8, -0.04, 0],
  SAD: ['sad', 0.9, 0.28, 0.08],
  ANGRY: ['angry', 0.9, 0.08, 0.06],
  FEAR: ['surprised', 0.5, 0.1, -0.08],
  SURPRISED: ['surprised', 1, -0.1, -0.04],
  EXCITED: ['happy', 1, -0.08, -0.02],
  CALM: ['relaxed', 0.8, 0.02, 0],
  SERIOUS: ['angry', 0.25, 0.03, 0],
  PROUD: ['relaxed', 0.6, -0.14, -0.07],
  LOVE: ['happy', 0.6, 0.02, 0],
  ENCOURAGING: ['happy', 0.7, -0.03, 0.03],
  CURIOUS: ['surprised', 0.3, 0, 0.04],
  WHISPER: ['relaxed', 0.4, 0.1, 0.1],
};

const VOWELS = [
  ['aa', /[aअआाऑॉ]/], ['ih', /[iइईिी]/], ['ou', /[uwउऊुू]/], ['ee', /[eएऐेै]/], ['oh', /[oओऔोौ]/],
];
function shapes(word) {
  const out = [];
  for (const c of word.toLowerCase()) {
    if (/[pbmपफबभम]/.test(c)) out.push(null);
    else {
      const v = VOWELS.find(([, re]) => re.test(c));
      if (v) out.push(v[0]);
      else if (/[क-ह]/.test(c)) out.push('aa'); // inherent vowel
    }
  }
  return out.length ? out : ['aa', 'ih', null, 'oh'];
}

const current = {};
function ease(key, target, dt, speed = 10) {
  const value = current[key] ?? target;
  current[key] = value + (target - value) * Math.min(1, dt * speed);
  return current[key];
}

function bone(name) {
  return vrm.humanoid.getNormalizedBoneNode(name);
}

function arm(side, pose, dt) {
  const sign = side === 'right' ? 1 : -1;
  const upper = bone(side + 'UpperArm');
  const lower = bone(side + 'LowerArm');
  if (!upper || !lower) return;
  upper.rotation.z = sign * ease(side + 'z', pose[0], dt, 7);
  upper.rotation.y = sign * ease(side + 'y', pose[1], dt, 7);
  upper.rotation.x = ease(side + 'x', pose[2], dt, 7);
  lower.rotation.y = sign * ease(side + 'e', pose[3], dt, 7);
}

function curl(side, amount) {
  for (const finger of ['Index', 'Middle', 'Ring', 'Little']) {
    for (const part of ['Proximal', 'Intermediate', 'Distal']) {
      const b = bone(side + finger + part);
      if (b) b.rotation.z = (side === 'right' ? 1 : -1) * amount;
    }
  }
}

const clock = new THREE.Clock();
let time = 0;
let blinkAt = 2;

function animate() {
  requestAnimationFrame(animate);
  const dt = Math.min(clock.getDelta(), 0.1);
  time += dt;
  if (!vrm) return;
  const strength = Math.min(1, state.intensity / 70);
  const [face, weight, headPitch, spinePitch] = MOODS[state.emotion] || MOODS.NORMAL;

  let g = null;
  let t = 0;
  if (gesture) {
    g = GESTURES[gesture.name];
    t = time - gesture.start;
    if (!g || t > g.time) { gesture = null; g = null; }
  }

  let right = (g && g.right) || REST;
  let left = (g && g.left) || REST;
  if (g && g.shake === 'elbow') right = [right[0], right[1], right[2], right[3] + Math.sin(t * 10) * 0.35];
  if (g && g.shake === 'clap') {
    const beat = Math.abs(Math.sin(t * 9)) * 0.35;
    right = [right[0], right[1] + beat, right[2], right[3]];
    left = [left[0], left[1] + beat, left[2], left[3]];
  }
  arm('right', right, dt);
  arm('left', left, dt);
  curl('right', g && g.fist ? 1.4 : 0.15);
  curl('left', 0.15);

  const swell = g ? Math.sin(Math.PI * t / g.time) : 0;
  const bow = gesture && gesture.name === 'BOW' ? swell * 0.55 : 0;
  const nod = gesture && gesture.name === 'NOD' ? Math.sin(t * 9) * 0.15 * swell : 0;
  const tilt = gesture && gesture.name === 'THINK' ? swell * 0.18 : 0;

  // Idle breathing and sway, with the mood's posture on top.
  const spine = bone('spine');
  if (spine) {
    spine.rotation.x = ease('spine', spinePitch * strength, dt, 4) + bow + Math.sin(time * 1.6) * 0.012;
    spine.rotation.z = Math.sin(time * 0.7) * 0.015;
  }
  const head = bone('head');
  if (head) {
    head.rotation.x = ease('head', headPitch * strength, dt, 4) + nod + bow * 0.4;
    head.rotation.y = Math.sin(time * 0.5) * 0.05;
    head.rotation.z = tilt + Math.sin(time * 0.9) * 0.015;
  }

  const faces = vrm.expressionManager;
  if (faces) {
    for (const name of ['happy', 'angry', 'sad', 'relaxed', 'surprised']) {
      faces.setValue(name, ease(name, name === face ? weight * strength : 0, dt, 6));
    }
    let blink = 0;
    if (time > blinkAt) {
      blink = 1;
      if (time > blinkAt + 0.12) blinkAt = time + 2 + Math.random() * 3;
    }
    faces.setValue('blink', blink);

    let mouth = null;
    if (state.speaking) {
      const list = shapes(state.word);
      mouth = list[Math.floor((time - wordStart) * 10) % list.length];
    }
    const open = state.emotion === 'WHISPER' ? 0.35 : 0.8;
    for (const name of ['aa', 'ih', 'ou', 'ee', 'oh']) {
      faces.setValue(name, ease(name, name === mouth ? open : 0, dt, 25));
    }
  }
  vrm.update(dt);
  renderer.render(scene, camera);
}

window.teacher = {
  set(next) {
    if (next.word !== state.word) wordStart = time;
    Object.assign(state, next);
  },
  gesture(name) {
    if (GESTURES[name]) gesture = { name, start: time };
  },
};

const loader = new GLTFLoader();
loader.register((parser) => new VRMLoaderPlugin(parser));
loader.load(
  new URLSearchParams(location.search).get('model') || 'teacher.vrm',
  (gltf) => {
    vrm = gltf.userData.vrm;
    if (!vrm) { window.Android && window.Android.failed(); return; }
    VRMUtils.rotateVRM0(vrm); // turns old VRM 0 models to face the camera
    vrm.scene.traverse((o) => { o.frustumCulled = false; });
    scene.add(vrm.scene);
    height = new THREE.Box3().setFromObject(vrm.scene).max.y || height;
    frame();
    window.Android && window.Android.ready();
  },
  undefined,
  () => window.Android && window.Android.failed(),
);
frame();
animate();
