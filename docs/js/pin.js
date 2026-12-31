// The PIN pad of the demo phone, laid out like the app's (PinPadView.kt).

const MAX_DIGITS = 12;

const icon = (id) => `<svg viewBox="0 0 24 24" aria-hidden="true"><use href="#${id}"/></svg>`;

/** A number pad under a row of dots, one for each digit. The keyboard's digits, Backspace and Enter work too. */
export function pinEntry(onCode) {
  let digits = '';
  const element = document.createElement('div');
  element.className = 'pin';
  element.tabIndex = -1;
  element.setAttribute('role', 'group');
  element.setAttribute('aria-label', 'PIN entry');
  element.innerHTML = `<div class="pin-dots" role="img"></div>`;
  const dots = element.firstElementChild;

  const show = () => {
    dots.innerHTML = '<i></i>'.repeat(digits.length);
    dots.setAttribute('aria-label', `${digits.length} digits entered`);
  };
  const press = (key) => {
    if (key === 'Enter') return digits && onCode(digits);
    if (key === 'Backspace') digits = digits.slice(0, -1);
    else if (digits.length < MAX_DIGITS) digits += key;
    show();
  };
  for (const key of ['1', '2', '3', '4', '5', '6', '7', '8', '9', 'Backspace', '0', 'Enter']) {
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'key';
    if (key === 'Backspace') button.innerHTML = icon('i-backspace');
    else if (key === 'Enter') button.innerHTML = icon('i-check');
    else button.textContent = key;
    if (key.length > 1) button.setAttribute('aria-label', key === 'Enter' ? 'Done' : 'Delete');
    button.addEventListener('click', () => press(key));
    element.append(button);
  }
  element.addEventListener('keydown', (event) => {
    if (event.ctrlKey || event.metaKey || event.altKey) return;
    // Enter on a key other than the pad itself presses that key, as anywhere.
    const typed = /^[0-9]$/.test(event.key) || event.key === 'Backspace' || (event.key === 'Enter' && event.target === element);
    if (!typed) return;
    event.preventDefault();
    press(event.key);
  });
  show();

  return {
    element,
    clear: () => {
      digits = '';
      show();
    },
    focus: () => element.focus({ preventScroll: true }),
  };
}
