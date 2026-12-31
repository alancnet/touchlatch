// The scene on the demo phone: a fish tank that goes on swimming whether or not touch is locked.
// Drawn on a canvas in its own units, 400 wide, as tall as the canvas asks for.

const WIDTH = 400;
const TAU = Math.PI * 2;

const WATER = ['#2fc0b4', '#13809b', '#0c4a78', '#0a2850'];
const SPECIES = {
  disc: { length: 74, height: 0.74, speed: 20, body: '#ff7a66', stripe: '#fff3ea', fin: '#d94b52', stripes: [-0.5, 0, 0.46] },
  dart: { length: 62, height: 0.36, speed: 34, body: '#ffd057', stripe: '#e8890c', fin: '#f29c1f', stripes: [] },
  tetra: { length: 34, height: 0.4, speed: 42, body: '#f3a6e0', stripe: '#e0409f', fin: '#e0409f', stripes: [] },
  plum: { length: 52, height: 0.58, speed: 26, body: '#a98bff', stripe: '#5c34c4', fin: '#7a50e0', stripes: [0.25] },
};
const SCHOOL = ['disc', 'disc', 'dart', 'dart', 'dart', 'plum', 'plum', 'tetra', 'tetra', 'tetra', 'tetra', 'tetra'];

/** The same tank every time: a small seeded random number generator. */
function dice(seed) {
  return () => {
    seed = (seed * 1664525 + 1013904223) >>> 0;
    return seed / 4294967296;
  };
}

export class Aquarium {
  #ctx;
  #height = 880;
  #fish = [];
  #bubbles = [];
  #ripples = [];
  #random = dice(8);
  #time = 0;
  #last = 0;
  #frame = 0;
  #visible = false;

  /** Swimming, as far as the visitor is concerned; it also rests while out of sight. */
  playing = false;

  constructor(canvas) {
    this.canvas = canvas;
    this.#ctx = canvas.getContext('2d');
    new ResizeObserver(() => this.#fit()).observe(canvas);
    new IntersectionObserver(([entry]) => {
      this.#visible = entry.isIntersecting;
      this.#run();
    }).observe(canvas);
    document.addEventListener('visibilitychange', () => this.#run());
    this.#fit();
    this.#fish = SCHOOL.map((kind, i) => this.#hatch(kind, i));
    this.#draw();
  }

  play() {
    this.playing = true;
    this.#run();
  }

  pause() {
    this.playing = false;
    this.#draw();
  }

  /** A tap on the glass, at a point in the canvas given as fractions. Every fish near it bolts. */
  tap(fx, fy) {
    const x = fx * WIDTH;
    const y = fy * this.#height;
    this.#ripples.push({ x, y, age: 0 });
    for (let i = 0; i < 7; i++) this.#bubbles.push(this.#bubble(x + (this.#random() - 0.5) * 30, y));
    for (const fish of this.#fish) {
      const dx = fish.x - x;
      const dy = fish.y - y;
      const distance = Math.hypot(dx, dy) || 1;
      if (distance > 230) continue;
      const push = 330 * (1 - distance / 260);
      fish.vx += (dx / distance) * push;
      fish.vy += (dy / distance) * push * 0.6;
      if (Math.abs(fish.vx) > 12) fish.heading = Math.sign(fish.vx);
    }
    // Paused, a tap still shows: a third of a second passes at once.
    if (!this.playing) {
      for (let i = 0; i < 20; i++) this.#step(1 / 60);
      this.#draw();
    }
  }

  #hatch(kind, i) {
    const r = this.#random;
    const small = kind === 'tetra';
    return {
      ...SPECIES[kind],
      x: small ? 90 + r() * 130 : 50 + r() * 300,
      y: this.#height * (small ? 0.56 + r() * 0.12 : 0.13 + ((i * 0.618) % 1) * 0.66),
      vx: 0,
      vy: 0,
      heading: small || r() > 0.5 ? 1 : -1,
      facing: 1,
      phase: r() * TAU,
      size: 0.85 + r() * 0.35,
    };
  }

  #bubble(x, y) {
    return { x, y, r: 2 + this.#random() * 5, speed: 40 + this.#random() * 50, phase: this.#random() * TAU };
  }

  #fit() {
    const box = this.canvas.getBoundingClientRect();
    if (!box.width) return;
    const ratio = Math.min(window.devicePixelRatio || 1, 2);
    this.canvas.width = Math.round(box.width * ratio);
    this.canvas.height = Math.round(box.height * ratio);
    this.#height = (WIDTH * box.height) / box.width;
    this.#draw();
  }

  #run() {
    cancelAnimationFrame(this.#frame);
    if (!this.playing || !this.#visible || document.hidden) return;
    this.#last = performance.now();
    const tick = (now) => {
      this.#step(Math.min((now - this.#last) / 1000, 0.05));
      this.#last = now;
      this.#draw();
      this.#frame = requestAnimationFrame(tick);
    };
    this.#frame = requestAnimationFrame(tick);
  }

  #step(dt) {
    this.#time += dt;
    const floor = this.#height - 130;
    for (const fish of this.#fish) {
      if (fish.x < 45) fish.heading = 1;
      if (fish.x > WIDTH - 45) fish.heading = -1;
      const cruise = fish.speed * fish.heading;
      const ease = 1 - Math.exp(-1.6 * dt);
      fish.vx += (cruise - fish.vx) * ease;
      fish.vy += (Math.sin(this.#time * 0.5 + fish.phase) * 9 - fish.vy) * ease;
      fish.x = Math.min(Math.max(fish.x + fish.vx * dt, 20), WIDTH - 20);
      fish.y = Math.min(Math.max(fish.y + fish.vy * dt, 90), floor);
      fish.facing += (fish.heading - fish.facing) * (1 - Math.exp(-7 * dt));
      fish.phase += dt * (3 + Math.min(Math.hypot(fish.vx, fish.vy), 260) * 0.07);
    }
    for (const bubble of this.#bubbles) {
      bubble.y -= bubble.speed * dt;
      bubble.phase += dt * 4;
    }
    this.#bubbles = this.#bubbles.filter((bubble) => bubble.y > -10);
    if (this.#random() < dt * 0.9) this.#bubbles.push(this.#bubble(318 + this.#random() * 8, this.#height - 96));
    for (const ripple of this.#ripples) ripple.age += dt;
    this.#ripples = this.#ripples.filter((ripple) => ripple.age < 0.8);
  }

  #draw() {
    const c = this.#ctx;
    const h = this.#height;
    const scale = this.canvas.width / WIDTH;
    c.setTransform(scale, 0, 0, scale, 0, 0);

    const water = c.createLinearGradient(0, 0, 0, h);
    WATER.forEach((color, i) => water.addColorStop(i / (WATER.length - 1), color));
    c.fillStyle = water;
    c.fillRect(0, 0, WIDTH, h);

    this.#light(c, h);
    this.#weeds(c, h, [[36, 250, 0], [62, 190, 1.4], [352, 300, 2.2], [380, 220, 0.7]], '#0d3f6b', 13);
    this.#rocks(c, h);
    [...this.#fish].sort((a, b) => a.length * a.size - b.length * b.size).forEach((fish) => this.#swim(c, fish));
    this.#weeds(c, h, [[14, 150, 2], [96, 104, 0.3], [390, 130, 1.1]], '#17a08c', 11);
    this.#sand(c, h);

    c.lineWidth = 1.4;
    for (const { x, y, r, phase } of this.#bubbles) {
      c.strokeStyle = 'rgba(255,255,255,.6)';
      c.fillStyle = 'rgba(255,255,255,.14)';
      c.beginPath();
      c.arc(x + Math.sin(phase) * 3, y, r, 0, TAU);
      c.fill();
      c.stroke();
    }
    for (const { x, y, age } of this.#ripples) {
      c.strokeStyle = `rgba(255,255,255,${0.75 * (1 - age / 0.8)})`;
      c.lineWidth = 3;
      for (const lag of [0, 0.14]) {
        if (age < lag) continue;
        c.beginPath();
        c.arc(x, y, 8 + (age - lag) * 95, 0, TAU);
        c.stroke();
      }
    }
  }

  #light(c, h) {
    c.save();
    c.globalCompositeOperation = 'screen';
    for (let i = 0; i < 4; i++) {
      const x = 20 + i * 105 + Math.sin(this.#time * 0.22 + i * 1.7) * 24;
      const beam = c.createLinearGradient(0, 0, 0, h * 0.72);
      beam.addColorStop(0, 'rgba(190,255,235,.26)');
      beam.addColorStop(1, 'rgba(190,255,235,0)');
      c.fillStyle = beam;
      c.beginPath();
      c.moveTo(x, -10);
      c.lineTo(x + 34 + i * 6, -10);
      c.lineTo(x - 60 + i * 8, h * 0.72);
      c.lineTo(x - 150 + i * 8, h * 0.72);
      c.fill();
    }
    c.restore();
  }

  #weeds(c, h, stems, color, thickness) {
    c.strokeStyle = color;
    c.lineCap = 'round';
    for (const [x, tall, phase] of stems) {
      const base = h - 60;
      const sway = (at) => Math.sin(this.#time * 0.9 + phase + at * 2.4) * 16 * at;
      for (let i = 0; i < 9; i++) {
        const from = i / 9;
        const to = (i + 1) / 9;
        c.lineWidth = thickness * (1 - from * 0.7);
        c.beginPath();
        c.moveTo(x + sway(from), base - tall * from);
        c.lineTo(x + sway(to), base - tall * to);
        c.stroke();
        if (i % 2) {
          const side = i % 4 === 1 ? 1 : -1;
          c.beginPath();
          c.moveTo(x + sway(from), base - tall * from);
          c.quadraticCurveTo(x + sway(from) + side * 16, base - tall * from - 4, x + sway(to) + side * 20, base - tall * to - 8);
          c.stroke();
        }
      }
    }
  }

  #rocks(c, h) {
    c.fillStyle = '#123a63';
    c.beginPath();
    c.moveTo(180, h);
    c.bezierCurveTo(196, h - 150, 262, h - 190, 292, h - 118);
    c.bezierCurveTo(318, h - 152, 372, h - 120, 384, h);
    c.fill();
    c.fillStyle = '#1b4f7c';
    c.beginPath();
    c.moveTo(214, h - 86);
    c.bezierCurveTo(226, h - 142, 258, h - 160, 274, h - 128);
    c.bezierCurveTo(250, h - 134, 232, h - 112, 214, h - 86);
    c.fill();
  }

  #sand(c, h) {
    c.fillStyle = '#e6b68c';
    c.beginPath();
    c.moveTo(0, h);
    c.lineTo(0, h - 74);
    c.bezierCurveTo(90, h - 104, 170, h - 52, 262, h - 70);
    c.bezierCurveTo(320, h - 82, 360, h - 92, WIDTH, h - 78);
    c.lineTo(WIDTH, h);
    c.fill();
    c.fillStyle = '#c98e6d';
    for (const [x, y] of [[40, 52], [92, 66], [130, 40], [210, 50], [246, 32], [300, 58], [352, 44], [378, 62]]) {
      c.beginPath();
      c.ellipse(x, h - y, 4, 2, 0, 0, TAU);
      c.fill();
    }
  }

  #swim(c, fish) {
    const { length, height, body, stripe, fin, stripes } = fish;
    const half = length / 2;
    const tall = (length * height) / 2;
    const wag = Math.sin(fish.phase * 2);
    c.save();
    c.translate(fish.x, fish.y);
    c.scale(fish.size * (Math.abs(fish.facing) < 0.12 ? 0.12 : fish.facing), fish.size);
    c.rotate(Math.max(-0.5, Math.min(0.5, Math.atan2(fish.vy, Math.abs(fish.vx) + 14))));

    // Tail, then the fins above and below, then the body over their roots.
    c.fillStyle = fin;
    c.beginPath();
    c.moveTo(-half * 0.72, 0);
    c.quadraticCurveTo(-half * 1.1, -tall * 0.4, -half * 1.55, -tall * 0.85 + wag * 5);
    c.quadraticCurveTo(-half * 1.28, wag * 3, -half * 1.55, tall * 0.85 + wag * 5);
    c.quadraticCurveTo(-half * 1.1, tall * 0.4, -half * 0.72, 0);
    c.fill();
    c.beginPath();
    c.moveTo(half * 0.35, -tall * 0.7);
    c.quadraticCurveTo(-half * 0.2, -tall * 1.65, -half * 0.6, -tall * 1.2);
    c.lineTo(-half * 0.55, -tall * 0.4);
    c.moveTo(half * 0.1, tall * 0.7);
    c.quadraticCurveTo(-half * 0.25, tall * 1.55, -half * 0.55, tall * 1.1);
    c.lineTo(-half * 0.5, tall * 0.4);
    c.fill();

    const shape = new Path2D();
    shape.moveTo(half, 0);
    shape.bezierCurveTo(half * 0.75, -tall * 1.15, -half * 0.45, -tall * 1.25, -half * 0.85, 0);
    shape.bezierCurveTo(-half * 0.45, tall * 1.25, half * 0.75, tall * 1.15, half, 0);
    c.fillStyle = body;
    c.fill(shape);
    c.save();
    c.clip(shape);
    c.fillStyle = stripe;
    if (stripes.length) {
      for (const at of stripes) {
        c.beginPath();
        c.ellipse(half * at, 0, half * 0.12, tall * 1.3, 0.12, 0, TAU);
        c.fill();
      }
    } else {
      c.fillRect(-half, -tall * 0.02, length, tall * 0.3);
    }
    c.fillStyle = 'rgba(10,20,60,.14)';
    c.beginPath();
    c.ellipse(0, tall * 1.05, half * 1.1, tall * 0.7, 0, 0, TAU);
    c.fill();
    c.restore();

    c.fillStyle = fin;
    c.beginPath();
    c.ellipse(half * 0.12, tall * 0.28, half * 0.22, tall * 0.2, 0.5 + wag * 0.35, 0, TAU);
    c.fill();

    const eye = Math.max(2.6, tall * 0.2);
    c.fillStyle = '#fff';
    c.beginPath();
    c.arc(half * 0.62, -tall * 0.2, eye, 0, TAU);
    c.fill();
    c.fillStyle = '#1c0e29';
    c.beginPath();
    c.arc(half * 0.66, -tall * 0.2, eye * 0.58, 0, TAU);
    c.fill();
    c.restore();
  }
}
