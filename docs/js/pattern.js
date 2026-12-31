// The pattern entry of the demo phone, with the app's own rules (PatternPath.kt and PatternView.kt).

const SIZE = 3;
const SVG = 'http://www.w3.org/2000/svg';

/** How near a dot counts as on it, next to the space between dots. */
const REACH = 0.32;

/** Adds a dot to a path, and first any unvisited dot exactly halfway on the way to it. */
export function connect(path, dot) {
  if (path.includes(dot)) return path;
  const next = [...path];
  const last = path.at(-1);
  if (last !== undefined) {
    const rows = Math.floor(last / SIZE) + Math.floor(dot / SIZE);
    const columns = (last % SIZE) + (dot % SIZE);
    const middle = (rows / 2) * SIZE + columns / 2;
    if (rows % 2 === 0 && columns % 2 === 0 && !next.includes(middle)) next.push(middle);
  }
  next.push(dot);
  return next;
}

const column = (dot) => (dot % SIZE) * 100 + 50;
const row = (dot) => Math.floor(dot / SIZE) * 100 + 50;

/** A 3 by 3 grid to draw through, or to walk with the keys 1 to 9 and Enter. Calls onCode with a string like "0-3-6". */
export function patternEntry(onCode) {
  let path = [];
  let finger = null;

  const svg = document.createElementNS(SVG, 'svg');
  svg.setAttribute('viewBox', '0 0 300 300');
  svg.setAttribute('class', 'pattern');
  svg.setAttribute('tabindex', '0');
  svg.setAttribute('role', 'application');
  svg.setAttribute(
    'aria-label',
    'Pattern entry. Press 1 to 9 to connect dots, numbered from the top left, row by row. Press Enter when done.',
  );
  const line = document.createElementNS(SVG, 'polyline');
  svg.append(line);
  const dots = Array.from({ length: SIZE * SIZE }, (_, dot) => {
    const circle = document.createElementNS(SVG, 'circle');
    circle.setAttribute('cx', column(dot));
    circle.setAttribute('cy', row(dot));
    circle.setAttribute('r', 8);
    svg.append(circle);
    return circle;
  });

  const draw = () => {
    const points = path.map((dot) => `${column(dot)},${row(dot)}`);
    if (finger && path.length) points.push(finger.join());
    line.setAttribute('points', points.join(' '));
    dots.forEach((circle, dot) => circle.setAttribute('r', path.includes(dot) ? 12 : 8));
  };
  const clear = () => {
    path = [];
    finger = null;
    draw();
  };
  const finish = () => {
    finger = null;
    draw();
    if (path.length) onCode(path.join('-'));
  };
  const visit = (event) => {
    const box = svg.getBoundingClientRect();
    const x = ((event.clientX - box.left) / box.width) * 300;
    const y = ((event.clientY - box.top) / box.height) * 300;
    finger = [x, y];
    const near = dots.findIndex((_, dot) => Math.hypot(x - column(dot), y - row(dot)) < 100 * REACH);
    if (near >= 0) path = connect(path, near);
    draw();
  };

  let drawing = null;
  svg.addEventListener('pointerdown', (event) => {
    if (drawing !== null || event.button) return;
    drawing = event.pointerId;
    svg.setPointerCapture(event.pointerId);
    clear();
    visit(event);
  });
  svg.addEventListener('pointermove', (event) => {
    if (event.pointerId !== drawing) return;
    const steps = event.getCoalescedEvents?.() ?? [];
    (steps.length ? steps : [event]).forEach(visit);
  });
  svg.addEventListener('pointerup', (event) => {
    if (event.pointerId !== drawing) return;
    drawing = null;
    finish();
  });
  svg.addEventListener('pointercancel', (event) => {
    if (event.pointerId !== drawing) return;
    drawing = null;
    clear();
  });
  svg.addEventListener('keydown', (event) => {
    if (event.ctrlKey || event.metaKey || event.altKey) return;
    if (/^[1-9]$/.test(event.key)) path = connect(path, Number(event.key) - 1);
    else if (event.key === 'Enter') return void (event.preventDefault(), finish());
    else if (event.key === 'Backspace') path = path.slice(0, -1);
    else return;
    event.preventDefault();
    draw();
  });

  return { element: svg, clear, focus: () => svg.focus({ preventScroll: true }) };
}
