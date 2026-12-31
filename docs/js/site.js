import { startDemo } from './demo.js';

const calm = matchMedia('(prefers-reduced-motion: reduce)');
const wall = document.getElementById('wall');
const exhibit = document.getElementById('demo');

// ---- The rope in front of the phone: hung up while locked, let down while not ----

const cord = exhibit.querySelectorAll('.cord, .twist');
const hook = exhibit.querySelector('.hook');
const rope = { at: 0, goal: 0, speed: 0, swing: 0, wobble: 0, frame: 0, last: 0 };

function drawRope() {
  const mix = (from, to) => from + (to - from) * rope.at;
  const x = mix(54, 440);
  const y = mix(122, 40);
  const bendX = mix(62, 240) + rope.swing * 0.4;
  const bendY = mix(96, 172) + rope.swing;
  cord.forEach((path) => path.setAttribute('d', `M40 40Q${bendX} ${bendY} ${x} ${y}`));
  hook.setAttribute('cx', x);
  hook.setAttribute('cy', y);
}

function moveRope(now) {
  const dt = Math.min((now - rope.last) / 1000, 0.03);
  rope.last = now;
  rope.speed += ((rope.goal - rope.at) * 90 - rope.speed * 11) * dt;
  rope.at += rope.speed * dt;
  rope.wobble += (-rope.swing * 260 - rope.wobble * 7) * dt;
  rope.swing += rope.wobble * dt;
  const still = Math.abs(rope.goal - rope.at) + Math.abs(rope.speed) + Math.abs(rope.swing) + Math.abs(rope.wobble) / 20 < 0.02;
  if (still) Object.assign(rope, { at: rope.goal, speed: 0, swing: 0, wobble: 0, frame: 0 });
  else rope.frame = requestAnimationFrame(moveRope);
  drawRope();
}

function wakeRope() {
  if (calm.matches) {
    rope.at = rope.goal;
    return drawRope();
  }
  if (rope.frame) return;
  rope.last = performance.now();
  rope.frame = requestAnimationFrame(moveRope);
}

startDemo(exhibit, {
  onLockChange(locked) {
    wall.classList.toggle('locked', locked);
    rope.goal = locked ? 1 : 0;
    wakeRope();
  },
});
exhibit.addEventListener('heldback', () => {
  rope.wobble = 190;
  wakeRope();
});

// ---- The headline doesn't like to be touched: its letters shy away from the pointer ----

const letters = [];
for (const word of document.querySelectorAll('h1 .shy')) {
  const text = [...word.textContent];
  word.textContent = '';
  for (const character of text) {
    const letter = document.createElement('i');
    letter.textContent = character;
    word.append(letter);
    letters.push({ letter, x: 0, y: 0, dx: 0, dy: 0 });
  }
}
const title = document.querySelector('h1');
let homes = null;
let pointer = null;
let shying = 0;

function shy() {
  let moving = false;
  const reach = homes.size * 1.1;
  for (const item of letters) {
    let toX = 0;
    let toY = 0;
    if (pointer) {
      const x = item.x - pointer.x;
      const y = item.y - pointer.y;
      const distance = Math.hypot(x, y) || 1;
      if (distance < reach) {
        const push = (1 - distance / reach) ** 1.5 * homes.size * 0.55;
        toX = (x / distance) * push;
        toY = (y / distance) * push;
      }
    }
    item.dx += (toX - item.dx) * 0.16;
    item.dy += (toY - item.dy) * 0.16;
    if (Math.abs(toX - item.dx) + Math.abs(toY - item.dy) > 0.05) moving = true;
    item.letter.style.transform = `translate(${item.dx.toFixed(2)}px, ${item.dy.toFixed(2)}px) rotate(${(item.dx * 0.18).toFixed(2)}deg)`;
  }
  shying = moving ? requestAnimationFrame(shy) : 0;
}

function flinch(event) {
  if (calm.matches) return;
  if (!homes) {
    // Where the letters belong, on the page, measured with none of them moved.
    for (const item of letters) item.letter.style.transform = '';
    for (const item of letters) {
      const box = item.letter.getBoundingClientRect();
      item.x = box.left + box.width / 2 + scrollX;
      item.y = box.top + box.height / 2 + scrollY;
    }
    homes = { size: parseFloat(getComputedStyle(title).fontSize) };
  }
  pointer = event && { x: event.pageX, y: event.pageY };
  shying ||= requestAnimationFrame(shy);
}
const area = title.closest('.pitch');
area.addEventListener('pointermove', flinch);
area.addEventListener('pointerdown', flinch);
area.addEventListener('pointerleave', () => homes && flinch(null));
addEventListener('resize', () => (homes = null));
document.fonts.ready.then(() => (homes = null));
