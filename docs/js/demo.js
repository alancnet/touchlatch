// TouchLatch on the demo phone. It follows the app: LockController, Padlock, Menu, Placement, SettingsActivity.
// Nothing the visitor enters is stored or sent; the code lives in a variable until the page is closed.

import { Aquarium } from './aquarium.js';
import { patternEntry } from './pattern.js';
import { pinEntry } from './pin.js';

// The app's own values, from Config.kt. Sizes are in dp: the phone is 411.4 dp wide.
const TIMEOUTS = [5, 10, 15, 30];
const TRANSPARENCIES = [0, 25, 50, 75];
const PHONE_DP = 411.4;
const TOUCH_DP = 50;
const MARGIN_DP = 12;
const SLOP_DP = 8;
const STATUS_BAR_DP = 54;
const NAV_BAR_DP = 48;
const MENU_GAP_DP = 12;
const GLIDE_MS = 220;
const TURN_MS = 9000;

const METHODS = {
  pattern: {
    name: 'pattern',
    entry: patternEntry,
    allowed: (code) => code.split('-').length >= 4,
    rule: 'Connect at least 4 dots',
  },
  pin: { name: 'PIN', entry: pinEntry, allowed: (code) => code.length >= 4, rule: 'Use at least 4 digits' },
};

const calm = matchMedia('(prefers-reduced-motion: reduce)');
const clamp = (value, low, high) => Math.min(Math.max(value, low), Math.max(low, high));

export function startDemo(root, { onLockChange }) {
  const $ = (name) => root.querySelector(`[data-demo="${name}"]`);
  const screen = $('screen');
  const under = $('under');
  const padlock = $('padlock');
  const menu = $('menu');
  const entryLayer = $('entry');
  const say = (text) => ($('status').textContent = text);

  const code = { method: 'pattern', value: '0-3-6-7-8', isExample: true };
  let timeout = 10;
  let transparency = 0;
  let state = 'unlocked'; // unlocked, locked, entering
  let place = 'tank'; // what is in front: tank, home, settings
  let open = true; // the padlock is showing
  let rest = { left: false, y: 0.3 };
  let center = { x: 0, y: 0 };
  let heldBack = 0;
  let entry = null;
  let clock = 0;

  // ---- What runs on the phone ----

  const tank = new Aquarium($('tank'));
  const motionButton = $('motion');
  const setPlaying = (on) => {
    on ? tank.play() : tank.pause();
    motionButton.textContent = on ? 'Pause the fish' : 'Start the fish';
  };
  motionButton.addEventListener('click', () => setPlaying(!tank.playing));
  setPlaying(!calm.matches);

  $('glass').addEventListener('click', (event) => {
    const box = $('glass').getBoundingClientRect();
    const byKey = event.detail === 0;
    tank.tap(byKey ? 0.5 : (event.clientX - box.left) / box.width, byKey ? 0.45 : (event.clientY - box.top) / box.height);
    say('The fish felt that. Now lock it and try again.');
  });

  const goTo = (where) => {
    if (place === 'settings' && where !== 'settings') entry = null;
    place = where;
    for (const name of ['tank', 'home', 'settings']) $(`${name}-screen`).hidden = name !== where;
    screen.dataset.place = where;
  };
  const goBack = () => {
    if (place !== 'settings') return goTo('home');
    if (entry) return showSettings();
    goTo('tank');
  };
  $('back').addEventListener('click', goBack);
  $('home').addEventListener('click', () => goTo('home'));
  $('open-tank').addEventListener('click', () => goTo('tank'));
  $('open-app').addEventListener('click', () => {
    open = true;
    render();
    padlock.focus({ preventScroll: true });
    say('The padlock is back. Tap it for its menu.');
  });

  // The shield: while locked, nothing on the phone but the padlock hears a click.
  under.addEventListener(
    'click',
    (event) => {
      if (state === 'unlocked') return;
      event.preventDefault();
      event.stopPropagation();
      heldBack++;
      $('held').textContent = heldBack;
      say('Held back. The fish never noticed.');
      root.dispatchEvent(new CustomEvent('heldback'));
    },
    true,
  );

  // ---- The lock ----

  const setState = (next) => {
    const wasLocked = state !== 'unlocked';
    state = next;
    const locked = state !== 'unlocked';
    render();
    if (locked !== wasLocked) {
      stir();
      onLockChange(locked);
    }
  };

  const beginEntry = () => {
    if (state !== 'locked') return;
    setState('entering');
    const inside = METHODS[code.method].entry((attempt) => {
      if (attempt === code.value) {
        endEntry('unlocked');
        say('Unlocked. The glass is yours again.');
      } else {
        inside.clear();
        shake(inside.element);
        say('That isn’t the code. The clock keeps running.');
      }
    });
    entryLayer.replaceChildren(inside.element);
    entryLayer.hidden = false;
    inside.focus();

    // The time runs from here, however many attempts are made.
    const end = performance.now() + timeout * 1000;
    say(`${codeHint()} You have ${timeout} seconds.`);
    const tick = () => {
      const left = end - performance.now();
      $('left').textContent = left > 0 ? `${Math.ceil(left / 1000)} s` : '';
      if (left > 0) return;
      endEntry('locked');
      say('Time’s up. Still locked: tap the padlock to try again.');
    };
    tick();
    clock = setInterval(tick, 200);
  };

  const endEntry = (next) => {
    clearInterval(clock);
    $('left').textContent = '';
    const hadFocus = entryLayer.contains(document.activeElement);
    entryLayer.hidden = true;
    entryLayer.replaceChildren();
    setState(next);
    if (hadFocus) padlock.focus({ preventScroll: true });
  };

  const codeHint = () => {
    if (!code.isExample) return `Enter the ${METHODS[code.method].name} you chose.`;
    return 'Draw an L from the top left (or type 1 4 7 8 9, Enter).';
  };

  const shake = (element) => {
    if (calm.matches) return;
    const far = 12 * dp();
    element.animate(
      { transform: [0, far, -far, far, -far, far / 2, 0].map((x) => `translateX(${x}px)`) },
      { duration: 350 },
    );
  };

  // ---- The padlock ----

  const dp = () => screen.clientWidth / PHONE_DP;
  const area = () => ({
    left: 0,
    top: STATUS_BAR_DP * dp(),
    right: screen.clientWidth,
    bottom: screen.clientHeight - NAV_BAR_DP * dp(),
  });
  const keepInside = ({ x, y }) => {
    const inset = (TOUCH_DP / 2 + MARGIN_DP) * dp();
    const { left, top, right, bottom } = area();
    return { x: clamp(x, left + inset, right - inset), y: clamp(y, top + inset, bottom - inset) };
  };
  const restingPoint = () => {
    const { left, top, right, bottom } = area();
    return keepInside({ x: rest.left ? left : right, y: top + rest.y * (bottom - top) });
  };
  const moveTo = (point) => {
    center = point;
    padlock.style.translate = `calc(${point.x}px - 50%) calc(${point.y}px - 50%)`;
  };

  let glide = 0;
  const glideToRest = () => {
    const from = center;
    const to = restingPoint();
    if (calm.matches) return moveTo(to);
    const start = performance.now();
    const step = (now) => {
      const t = Math.min(Math.max((now - start) / GLIDE_MS, 0), 1);
      const at = 1 - (1 - t) ** 2;
      moveTo({ x: from.x + (to.x - from.x) * at, y: from.y + (to.y - from.y) * at });
      glide = t < 1 ? requestAnimationFrame(step) : 0;
    };
    glide = requestAnimationFrame(step);
  };
  const drop = () => {
    const { left, top, right, bottom } = area();
    rest = { left: center.x < (left + right) / 2, y: clamp((center.y - top) / (bottom - top), 0, 1) };
    glideToRest();
  };

  /** Turns the colors once and breathes, ending where it began. */
  const stir = () => {
    if (calm.matches) return;
    const body = padlock.querySelector('.padlock-body');
    const ball = padlock.querySelector('.padlock-ball');
    for (const part of [body, ball]) part.getAnimations().forEach((animation) => animation.cancel());
    body.animate({ rotate: ['0deg', '360deg'] }, { duration: TURN_MS });
    ball.animate({ scale: [1, 1.06, 1, 1.06, 1] }, { duration: TURN_MS, easing: 'ease-in-out' });
  };

  let grab = null;
  let dragged = false;
  padlock.addEventListener('pointerdown', (event) => {
    if (event.button || grab) return;
    padlock.setPointerCapture(event.pointerId);
    grab = { id: event.pointerId, x: event.clientX, y: event.clientY, from: center, wasGliding: glide !== 0 };
    cancelAnimationFrame(glide);
    glide = 0;
    dragged = false;
    stir();
  });
  padlock.addEventListener('pointermove', (event) => {
    if (event.pointerId !== grab?.id) return;
    const dx = event.clientX - grab.x;
    const dy = event.clientY - grab.y;
    if (!dragged && Math.hypot(dx, dy) <= SLOP_DP * dp()) return;
    if (!dragged) closeMenu();
    dragged = true;
    moveTo(keepInside({ x: grab.from.x + dx, y: grab.from.y + dy }));
  });
  const letGo = (event) => {
    if (event.pointerId !== grab?.id) return;
    if (dragged) {
      drop();
      if (state === 'locked') say('It moves while locked, too. Tap it to enter the code.');
    } else if (grab.wasGliding) glideToRest();
    grab = null;
  };
  padlock.addEventListener('pointerup', letGo);
  padlock.addEventListener('pointercancel', letGo);

  const tapPadlock = (byKey) => {
    if (state === 'locked') beginEntry();
    else if (state === 'unlocked') menu.hidden ? openMenu(byKey) : closeMenu();
  };
  padlock.addEventListener('click', (event) => {
    if (!dragged) tapPadlock(event.detail === 0);
    dragged = false;
  });
  // A finger is answered here: browsers may leave out the click of a tap that comes soon after a drag.
  // Without the click, nothing that opens under the finger gets pressed, either.
  padlock.addEventListener('touchend', (event) => {
    if (!event.cancelable) return;
    event.preventDefault();
    if (!dragged) tapPadlock(false);
    dragged = false;
  });

  // The arrow keys do what a drag does.
  padlock.addEventListener('keydown', (event) => {
    const move = { ArrowLeft: [true, 0], ArrowRight: [false, 0], ArrowUp: [null, -0.08], ArrowDown: [null, 0.08] }[event.key];
    if (!move) return;
    event.preventDefault();
    closeMenu();
    rest = { left: move[0] ?? rest.left, y: clamp(rest.y + move[1], 0, 1) };
    cancelAnimationFrame(glide);
    glideToRest();
  });

  // ---- The menu ----

  const items = [...menu.querySelectorAll('button')];
  const openMenu = (byKey) => {
    menu.hidden = false;
    padlock.setAttribute('aria-expanded', 'true');
    const { left, top, right, bottom } = area();
    const half = (TOUCH_DP / 2) * dp();
    const gap = MENU_GAP_DP * dp();
    const width = menu.offsetWidth;
    const height = menu.offsetHeight;
    const toRight = center.x < (left + right) / 2;
    const down = center.y < (top + bottom) / 2;
    const x = clamp(toRight ? center.x + half + gap : center.x - half - gap - width, left, right - width);
    const y = clamp(down ? center.y - half : center.y + half - height, top, bottom - height);
    menu.style.left = `${x}px`;
    menu.style.top = `${y}px`;
    menu.style.transformOrigin = `${clamp(center.x - x, 0, width)}px ${clamp(center.y - y, 0, height)}px`;
    if (!calm.matches) {
      menu.animate({ opacity: [0, 1], scale: [0.5, 1] }, { duration: 220, easing: 'cubic-bezier(.3,1.5,.6,1)' });
    }
    if (byKey) items[0].focus({ preventScroll: true });
  };
  const closeMenu = () => {
    if (menu.hidden) return;
    if (menu.contains(document.activeElement)) padlock.focus({ preventScroll: true });
    menu.hidden = true;
    padlock.setAttribute('aria-expanded', 'false');
  };
  document.addEventListener('pointerdown', (event) => {
    if (!menu.contains(event.target) && !padlock.contains(event.target)) closeMenu();
  });
  menu.addEventListener('keydown', (event) => {
    const step = { ArrowDown: 1, ArrowUp: -1 }[event.key];
    if (event.key === 'Escape' || event.key === 'Tab') closeMenu();
    if (!step) return;
    event.preventDefault();
    items.at((items.indexOf(document.activeElement) + step) % items.length).focus({ preventScroll: true });
  });

  $('lock').addEventListener('click', () => {
    closeMenu();
    setState('locked');
    say('Locked. Tap anything you like: the fish won’t mind.');
  });
  $('settings').addEventListener('click', () => {
    closeMenu();
    showSettings();
  });
  $('close').addEventListener('click', () => {
    closeMenu();
    open = false;
    render();
    say('Closed. Open TouchLatch from the home screen to bring the padlock back.');
    goTo('home');
    $('open-app').focus({ preventScroll: true });
  });

  // ---- Settings ----

  const message = $('settings-message');
  const choices = $('settings-choices');
  const settingsEntry = $('settings-entry');

  const showSettings = () => {
    goTo('settings');
    entry = null;
    settingsEntry.replaceChildren();
    settingsEntry.hidden = true;
    choices.hidden = false;
    message.textContent = `Unlocks with: ${METHODS[code.method].name}`;
    for (const button of choices.querySelectorAll('[data-method]')) {
      const { method } = button.dataset;
      button.textContent = `${method === code.method ? 'Change' : 'Use a'} ${METHODS[method].name}`;
    }
  };
  const enterCode = (id) => {
    const method = METHODS[id];
    let first = null;
    const ask = (text) => {
      message.textContent = text;
      entry.clear();
    };
    entry = method.entry((entered) => {
      if (first === null && !method.allowed(entered)) {
        shake(entry.element);
        ask(method.rule);
      } else if (first === null) {
        first = entered;
        ask(`Enter the same ${method.name} again`);
      } else if (first !== entered) {
        first = null;
        shake(entry.element);
        ask(`That didn’t match. Enter a new ${method.name}`);
      } else {
        Object.assign(code, { method: id, value: entered, isExample: false });
        showSettings();
        $('code').textContent = `the ${method.name} you just set`;
        say('Saved, on this page only. Lock it and try your code.');
      }
    });
    choices.hidden = true;
    settingsEntry.hidden = false;
    settingsEntry.replaceChildren(entry.element);
    ask(`Enter a new ${method.name}`);
    entry.focus();
  };
  choices.querySelectorAll('[data-method]').forEach((button) => {
    button.addEventListener('click', () => enterCode(button.dataset.method));
  });

  const addChoice = (name, options, chosen, label, onChange) => {
    const group = $(name);
    for (const option of options) {
      const item = document.createElement('label');
      item.innerHTML = `<input type="radio" name="demo-${name}"><span></span>`;
      item.lastElementChild.textContent = label(option);
      item.firstElementChild.checked = option === chosen;
      item.firstElementChild.addEventListener('change', () => onChange(option));
      group.append(item);
    }
  };
  addChoice('timeouts', TIMEOUTS, timeout, (s) => `${s} s`, (s) => (timeout = s));
  addChoice('transparencies', TRANSPARENCIES, transparency, (t) => (t ? `${t}%` : 'Solid'), (t) => {
    transparency = t;
    render();
  });

  // ---- Making the phone match the state ----

  function render() {
    const locked = state !== 'unlocked';
    root.dataset.lock = locked ? 'locked' : 'unlocked';
    padlock.hidden = !open;
    // Behind the code entry, the padlock can't be reached, as in the app.
    padlock.inert = state === 'entering';
    padlock.setAttribute('aria-label', `TouchLatch, touch is ${locked ? 'locked' : 'unlocked'}`);
    if (locked) padlock.removeAttribute('aria-haspopup');
    else padlock.setAttribute('aria-haspopup', 'menu');
    padlock.querySelector('use').setAttribute('href', locked ? '#i-lock' : '#i-lock-open');
    padlock.querySelector('.padlock-ball').style.opacity = 1 - transparency / 100;
  }

  new ResizeObserver(() => {
    closeMenu();
    if (!grab) moveTo(restingPoint());
  }).observe(screen);
  goTo('tank');
  render();
  moveTo(restingPoint());
}
