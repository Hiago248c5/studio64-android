// Studio 64 Player for Android: touch controls for the SM64 web engine.
//
// The engine (sm64ex built with Emscripten + SDL2) reads two kinds of input:
//  - a gamepad through the browser's Gamepad API (SDL2 maps any "standard" pad), which gives a
//    real analog stick, and
//  - the keyboard (WASD, Space, J, Shift, Enter, arrows) through window key events.
// This file adds a virtual "standard" gamepad (navigator.getGamepads) driven by the on-screen
// stick and buttons, and also sends the matching keys, so the game gets the input either way.
// When a real controller is connected, the real one is used and the touch controls hide.
(function () {
  'use strict';
  if (window.__s64touch) return;
  const T = (window.__s64touch = {});

  // ---- settings ---------------------------------------------------------------------------
  const DEFAULTS = { size: 1, opacity: 0.55, stick: 'auto', haptics: true, visible: true };
  let cfg = Object.assign({}, DEFAULTS);
  try { Object.assign(cfg, JSON.parse(localStorage.getItem('s64touch.cfg') || '{}')); } catch (e) { /* defaults */ }
  const saveCfg = () => { try { localStorage.setItem('s64touch.cfg', JSON.stringify(cfg)); } catch (e) { /* private mode */ } };

  // ---- texts (the library's language setting, localStorage 's64.lang'; else the phone's) ---
  const TXT = {
    pt: ['Controles de toque', 'Tamanho', 'Opacidade', 'Anal\u00f3gico', 'Autom\u00e1tico', 'Anal\u00f3gico (gamepad)', 'Digital (teclas WASD)', 'Vibra\u00e7\u00e3o', 'Mostrar controles', 'Fases', 'Sair do jogo', 'Fechar', 'Controle Bluetooth tamb\u00e9m funciona: quando um \u00e9 conectado, os bot\u00f5es na tela somem. Bot\u00e3o Voltar do Android: abre a lista de fases; na lista, volta para a biblioteca.'],
    en: ['Touch controls', 'Size', 'Opacity', 'Stick', 'Automatic', 'Analog (gamepad)', 'Digital (WASD keys)', 'Vibration', 'Show controls', 'Levels', 'Leave game', 'Close', 'Bluetooth controllers work too: when one is connected, the on-screen buttons hide. Android Back button: opens the level list; from the list, back to the library.'],
    es: ['Controles t\u00e1ctiles', 'Tama\u00f1o', 'Opacidad', 'Stick', 'Autom\u00e1tico', 'Anal\u00f3gico (gamepad)', 'Digital (teclas WASD)', 'Vibraci\u00f3n', 'Mostrar controles', 'Niveles', 'Salir del juego', 'Cerrar', 'Los mandos Bluetooth tambi\u00e9n funcionan: al conectar uno, los botones en pantalla se ocultan. Bot\u00f3n Atr\u00e1s: abre la lista de niveles; desde la lista, vuelve a la biblioteca.'],
    fr: ['Commandes tactiles', 'Taille', 'Opacit\u00e9', 'Stick', 'Automatique', 'Analogique (manette)', 'Num\u00e9rique (touches WASD)', 'Vibration', 'Afficher les commandes', 'Niveaux', 'Quitter le jeu', 'Fermer', 'Les manettes Bluetooth marchent aussi : quand une est connect\u00e9e, les boutons \u00e0 l\u2019\u00e9cran se cachent. Bouton Retour : ouvre la liste des niveaux ; depuis la liste, retour \u00e0 la biblioth\u00e8que.'],
    de: ['Touch-Steuerung', 'Gr\u00f6\u00dfe', 'Deckkraft', 'Stick', 'Automatisch', 'Analog (Gamepad)', 'Digital (WASD-Tasten)', 'Vibration', 'Steuerung anzeigen', 'Level', 'Spiel verlassen', 'Schlie\u00dfen', 'Bluetooth-Controller funktionieren auch: Ist einer verbunden, verschwinden die Bildschirmtasten. Zur\u00fcck-Taste: \u00f6ffnet die Levelliste; von dort zur\u00fcck zur Bibliothek.'],
    it: ['Comandi touch', 'Dimensione', 'Opacit\u00e0', 'Stick', 'Automatico', 'Analogico (gamepad)', 'Digitale (tasti WASD)', 'Vibrazione', 'Mostra comandi', 'Livelli', 'Esci dal gioco', 'Chiudi', 'Funzionano anche i controller Bluetooth: quando ne colleghi uno, i tasti a schermo spariscono. Tasto Indietro: apre la lista dei livelli; dalla lista, torna alla libreria.'],
    ru: ['\u0421\u0435\u043d\u0441\u043e\u0440\u043d\u043e\u0435 \u0443\u043f\u0440\u0430\u0432\u043b\u0435\u043d\u0438\u0435', '\u0420\u0430\u0437\u043c\u0435\u0440', '\u041f\u0440\u043e\u0437\u0440\u0430\u0447\u043d\u043e\u0441\u0442\u044c', '\u0421\u0442\u0438\u043a', '\u0410\u0432\u0442\u043e\u043c\u0430\u0442\u0438\u0447\u0435\u0441\u043a\u0438', '\u0410\u043d\u0430\u043b\u043e\u0433\u043e\u0432\u044b\u0439 (\u0433\u0435\u0439\u043c\u043f\u0430\u0434)', '\u0426\u0438\u0444\u0440\u043e\u0432\u043e\u0439 (\u043a\u043b\u0430\u0432\u0438\u0448\u0438 WASD)', '\u0412\u0438\u0431\u0440\u0430\u0446\u0438\u044f', '\u041f\u043e\u043a\u0430\u0437\u044b\u0432\u0430\u0442\u044c \u0443\u043f\u0440\u0430\u0432\u043b\u0435\u043d\u0438\u0435', '\u0423\u0440\u043e\u0432\u043d\u0438', '\u0412\u044b\u0439\u0442\u0438 \u0438\u0437 \u0438\u0433\u0440\u044b', '\u0417\u0430\u043a\u0440\u044b\u0442\u044c', 'Bluetooth-\u0433\u0435\u0439\u043c\u043f\u0430\u0434\u044b \u0442\u043e\u0436\u0435 \u0440\u0430\u0431\u043e\u0442\u0430\u044e\u0442: \u043a\u043e\u0433\u0434\u0430 \u043e\u043d \u043f\u043e\u0434\u043a\u043b\u044e\u0447\u0451\u043d, \u043a\u043d\u043e\u043f\u043a\u0438 \u043d\u0430 \u044d\u043a\u0440\u0430\u043d\u0435 \u0441\u043a\u0440\u044b\u0432\u0430\u044e\u0442\u0441\u044f. \u041a\u043d\u043e\u043f\u043a\u0430 \u00ab\u041d\u0430\u0437\u0430\u0434\u00bb: \u043e\u0442\u043a\u0440\u044b\u0432\u0430\u0435\u0442 \u0441\u043f\u0438\u0441\u043e\u043a \u0443\u0440\u043e\u0432\u043d\u0435\u0439; \u0438\u0437 \u0441\u043f\u0438\u0441\u043a\u0430 \u2014 \u043d\u0430\u0437\u0430\u0434 \u0432 \u0431\u0438\u0431\u043b\u0438\u043e\u0442\u0435\u043a\u0443.'],
    ja: ['\u30bf\u30c3\u30c1\u64cd\u4f5c', '\u5927\u304d\u3055', '\u4e0d\u900f\u660e\u5ea6', '\u30b9\u30c6\u30a3\u30c3\u30af', '\u81ea\u52d5', '\u30a2\u30ca\u30ed\u30b0\uff08\u30b2\u30fc\u30e0\u30d1\u30c3\u30c9\uff09', '\u30c7\u30b8\u30bf\u30eb\uff08WASD\u30ad\u30fc\uff09', '\u632f\u52d5', '\u64cd\u4f5c\u30dc\u30bf\u30f3\u3092\u8868\u793a', '\u30b3\u30fc\u30b9', '\u30b2\u30fc\u30e0\u3092\u3084\u3081\u308b', '\u9589\u3058\u308b', 'Bluetooth\u30b3\u30f3\u30c8\u30ed\u30fc\u30e9\u30fc\u3082\u4f7f\u3048\u307e\u3059\u3002\u63a5\u7d9a\u3059\u308b\u3068\u753b\u9762\u306e\u30dc\u30bf\u30f3\u306f\u96a0\u308c\u307e\u3059\u3002Android\u306e\u300c\u623b\u308b\u300d\uff1a\u30b3\u30fc\u30b9\u4e00\u89a7\u3092\u958b\u304d\u3001\u4e00\u89a7\u304b\u3089\u306f\u30e9\u30a4\u30d6\u30e9\u30ea\u306b\u623b\u308a\u307e\u3059\u3002'],
    zh: ['\u89e6\u5c4f\u64cd\u4f5c', '\u5927\u5c0f', '\u4e0d\u900f\u660e\u5ea6', '\u6447\u6746', '\u81ea\u52a8', '\u6a21\u62df\uff08\u624b\u67c4\uff09', '\u6570\u5b57\uff08WASD \u952e\uff09', '\u632f\u52a8', '\u663e\u793a\u6309\u952e', '\u5173\u5361', '\u9000\u51fa\u6e38\u620f', '\u5173\u95ed', '\u84dd\u7259\u624b\u67c4\u4e5f\u53ef\u4ee5\u4f7f\u7528\uff1a\u8fde\u63a5\u540e\u5c4f\u5e55\u6309\u952e\u4f1a\u9690\u85cf\u3002\u5b89\u5353\u8fd4\u56de\u952e\uff1a\u6253\u5f00\u5173\u5361\u5217\u8868\uff1b\u5728\u5217\u8868\u4e2d\u518d\u6309\u5219\u56de\u5230\u6e38\u620f\u5e93\u3002'],
    ko: ['\ud130\uce58 \uc870\uc791', '\ud06c\uae30', '\ubd88\ud22c\uba85\ub3c4', '\uc2a4\ud2f1', '\uc790\ub3d9', '\uc544\ub0a0\ub85c\uadf8 (\uac8c\uc784\ud328\ub4dc)', '\ub514\uc9c0\ud138 (WASD \ud0a4)', '\uc9c4\ub3d9', '\uc870\uc791 \ubc84\ud2bc \ud45c\uc2dc', '\ub808\ubca8', '\uac8c\uc784 \ub098\uac00\uae30', '\ub2eb\uae30', '\ube14\ub8e8\ud22c\uc2a4 \ucee8\ud2b8\ub864\ub7ec\ub3c4 \ub429\ub2c8\ub2e4: \uc5f0\uacb0\ud558\uba74 \ud654\uba74 \ubc84\ud2bc\uc774 \uc0ac\ub77c\uc9d1\ub2c8\ub2e4. \uc548\ub4dc\ub85c\uc774\ub4dc \ub4a4\ub85c \ubc84\ud2bc: \ub808\ubca8 \ubaa9\ub85d\uc744 \uc5f4\uace0, \ubaa9\ub85d\uc5d0\uc11c\ub294 \ub77c\uc774\ube0c\ub7ec\ub9ac\ub85c \ub3cc\uc544\uac11\ub2c8\ub2e4.'],
  };
  function lang() {
    let pref = 'system';
    try { pref = localStorage.getItem('s64.lang') || 'system'; } catch (e) { /* default */ }
    if (pref !== 'system' && TXT[pref]) return pref;
    let sys = [];
    try { if (window.S64Android && S64Android.systemLangs) sys = String(S64Android.systemLangs()).split(','); } catch (e) { /* the browser's */ }
    sys = sys.concat(navigator.languages || [navigator.language || 'en']);
    for (const l of sys) { const c = String(l).toLowerCase().split(/[-_]/)[0]; if (TXT[c]) return c; }
    return 'en';
  }
  const W = TXT[lang()];

  // ---- the virtual gamepad ----------------------------------------------------------------
  // Standard mapping (what SDL2's Emscripten default mapping expects):
  // b0 A, b1 B, b2 X, b3 Y, b4 LB, b5 RB, b6 LT, b7 RT, b8 back, b9 start, b10 L3, b11 R3,
  // b12-15 dpad, b16 guide; a0/a1 left stick, a2/a3 right stick.
  // sm64ex's web binds: N64 A = SDL A (b0), N64 B = SDL X (b2), Z = SDL left stick click (b10),
  // R = right shoulder (b5), Start = b9, C buttons = the right stick past half way.
  const PAD_BTN = { A: 0, B: 2, Z: 10, R: 5, L: 4, START: 9 };
  const mkBtn = () => ({ pressed: false, touched: false, value: 0 });
  const pad = {
    id: 'Studio 64 Touch (STANDARD GAMEPAD Vendor: 5364 Product: 0064)',
    index: 0, connected: true, mapping: 'standard', timestamp: 1,
    axes: [0, 0, 0, 0],
    buttons: Array.from({ length: 17 }, mkBtn),
    vibrationActuator: null, hapticActuators: [],
  };
  let polls = 0;          // how often the engine asked for gamepads (SDL polls every frame)
  let realPad = false;
  const origGet = navigator.getGamepads ? navigator.getGamepads.bind(navigator)
    : navigator.webkitGetGamepads ? navigator.webkitGetGamepads.bind(navigator) : null;
  const getReal = () => {
    if (!origGet) return null;
    try { const r = origGet(); return r && Array.prototype.some.call(r, (g) => g && g.connected !== false) ? r : null; } catch (e) { return null; }
  };
  const getGamepads = function () {
    polls++;
    const r = getReal();
    realPad = !!r;
    if (r) return r;
    return analogOn() ? [pad] : [];
  };
  try { Object.defineProperty(navigator, 'getGamepads', { value: getGamepads, configurable: true, writable: true }); } catch (e) { navigator.getGamepads = getGamepads; }
  try { Object.defineProperty(navigator, 'webkitGetGamepads', { value: getGamepads, configurable: true, writable: true }); } catch (e) { /* not needed */ }

  function touchPad() { pad.timestamp = performance.now() + 1; }
  function setPadButton(i, on) { const b = pad.buttons[i]; b.pressed = b.touched = on; b.value = on ? 1 : 0; touchPad(); }

  // Auto mode: the virtual pad stays on while the engine polls it. If the engine never asks for
  // gamepads after the game started, the stick falls back to WASD (digital, full speed).
  let playingSince = 0;
  function analogOn() {
    if (cfg.stick === 'digital') return false;
    if (cfg.stick === 'analog') return true;
    return !(playingSince && performance.now() - playingSince > 4000 && polls === 0);
  }

  // ---- keys -------------------------------------------------------------------------------
  const KEY = {
    A: ['Space', ' ', 32], B: ['KeyJ', 'j', 74], Z: ['ShiftLeft', 'Shift', 16], R: ['KeyR', 'r', 82],
    START: ['Enter', 'Enter', 13],
    CU: ['ArrowUp', 'ArrowUp', 38], CD: ['ArrowDown', 'ArrowDown', 40], CL: ['ArrowLeft', 'ArrowLeft', 37], CR: ['ArrowRight', 'ArrowRight', 39],
    UP: ['KeyW', 'w', 87], DOWN: ['KeyS', 's', 83], LEFT: ['KeyA', 'a', 65], RIGHT: ['KeyD', 'd', 68],
  };
  const keyDown = new Set();
  function sendKey(name, down) {
    if (down === keyDown.has(name)) return;
    if (down) keyDown.add(name); else keyDown.delete(name);
    const [code, key, kc] = KEY[name];
    const ev = new KeyboardEvent(down ? 'keydown' : 'keyup', { code, key, bubbles: true, cancelable: true });
    try {
      Object.defineProperty(ev, 'keyCode', { get: () => kc });
      Object.defineProperty(ev, 'which', { get: () => kc });
    } catch (e) { /* fine */ }
    T.synthetic = true;
    try { window.dispatchEvent(ev); } finally { T.synthetic = false; }
  }

  // ---- actions (what a control does) ------------------------------------------------------
  function button(name, on) {
    if (name in PAD_BTN) setPadButton(PAD_BTN[name], on);
    if (name === 'CU' || name === 'CD') { pad.axes[3] = on ? (name === 'CU' ? -1 : 1) : (held.has(name === 'CU' ? 'CD' : 'CU') ? pad.axes[3] : 0); touchPad(); }
    if (name === 'CL' || name === 'CR') { pad.axes[2] = on ? (name === 'CL' ? -1 : 1) : (held.has(name === 'CL' ? 'CR' : 'CL') ? pad.axes[2] : 0); touchPad(); }
    if (KEY[name]) sendKey(name, on);
    if (on && cfg.haptics) buzz(name === 'A' ? 14 : 9);
  }
  function stick(x, y) { // x, y in -1..1, y down positive
    pad.axes[0] = x; pad.axes[1] = y; touchPad();
    const digital = !analogOn();
    sendKey('LEFT', digital && x < -0.4); sendKey('RIGHT', digital && x > 0.4);
    sendKey('UP', digital && y < -0.4); sendKey('DOWN', digital && y > 0.4);
  }
  function buzz(ms) {
    try {
      if (window.S64Android && S64Android.vibrate) S64Android.vibrate(ms);
      else if (navigator.vibrate) navigator.vibrate(ms);
    } catch (e) { /* no vibrator */ }
  }
  function releaseAll() {
    for (const n of Array.from(held)) button(n, false);
    held.clear();
    stick(0, 0);
    for (const n of Array.from(keyDown)) sendKey(n, false);
  }

  // ---- the overlay ------------------------------------------------------------------------
  const CSS = `
  #s64t{position:fixed;inset:0;z-index:2147483000;pointer-events:none;-webkit-user-select:none;user-select:none;
    -webkit-touch-callout:none;-webkit-tap-highlight-color:transparent;font-family:system-ui,-apple-system,Roboto,sans-serif;
    --s:calc(var(--k,1) * 1vmin);touch-action:none}
  #s64t[hidden]{display:none}
  #s64t.off .zone,#s64t.off .b{display:none}
  #s64t .zone{position:absolute;left:0;top:18%;bottom:0;width:46%;pointer-events:auto;touch-action:none}
  #s64t .base{position:absolute;width:calc(30*var(--s));height:calc(30*var(--s));margin:calc(-15*var(--s)) 0 0 calc(-15*var(--s));
    border-radius:50%;background:radial-gradient(circle,rgba(255,255,255,.10),rgba(255,255,255,.04) 70%);
    border:2px solid rgba(255,255,255,.35);opacity:var(--o);transition:opacity .15s}
  #s64t .knob{position:absolute;left:50%;top:50%;width:calc(13*var(--s));height:calc(13*var(--s));
    margin:calc(-6.5*var(--s)) 0 0 calc(-6.5*var(--s));border-radius:50%;background:rgba(255,255,255,.75);
    box-shadow:0 2px 10px rgba(0,0,0,.4)}
  #s64t .b{position:absolute;display:flex;align-items:center;justify-content:center;border-radius:50%;
    pointer-events:auto;touch-action:none;color:#fff;font-weight:800;opacity:var(--o);
    border:2px solid rgba(255,255,255,.45);text-shadow:0 1px 2px rgba(0,0,0,.6);box-shadow:0 2px 10px rgba(0,0,0,.35);
    transition:transform .05s,filter .05s}
  #s64t .b.on{transform:scale(.9);filter:brightness(1.5);opacity:calc(var(--o) + .3)}
  #s64t .A{width:calc(19*var(--s));height:calc(19*var(--s));right:calc(5*var(--s) + env(safe-area-inset-right));bottom:calc(12*var(--s));background:rgba(40,110,235,.85);font-size:calc(7*var(--s))}
  #s64t .B{width:calc(15*var(--s));height:calc(15*var(--s));right:calc(25*var(--s) + env(safe-area-inset-right));bottom:calc(4*var(--s));background:rgba(30,160,80,.85);font-size:calc(6*var(--s))}
  #s64t .Z{width:calc(13*var(--s));height:calc(13*var(--s));right:calc(42*var(--s) + env(safe-area-inset-right));bottom:calc(3*var(--s));background:rgba(120,120,135,.85);font-size:calc(5.5*var(--s))}
  #s64t .c{width:calc(9.5*var(--s));height:calc(9.5*var(--s));background:rgba(240,190,20,.85);color:#3a2a00;text-shadow:none;font-size:calc(4.2*var(--s))}
  #s64t .CU{right:calc(18*var(--s) + env(safe-area-inset-right));bottom:calc(52*var(--s))}
  #s64t .CD{right:calc(18*var(--s) + env(safe-area-inset-right));bottom:calc(34*var(--s))}
  #s64t .CL{right:calc(27*var(--s) + env(safe-area-inset-right));bottom:calc(43*var(--s))}
  #s64t .CR{right:calc(9*var(--s) + env(safe-area-inset-right));bottom:calc(43*var(--s))}
  #s64t .pill{border-radius:calc(4*var(--s));height:calc(8*var(--s));background:rgba(20,20,28,.8);font-size:calc(3.6*var(--s))}
  #s64t .START{width:calc(18*var(--s));left:50%;margin-left:calc(-9*var(--s));top:calc(3*var(--s) + env(safe-area-inset-top))}
  #s64t .R{width:calc(13*var(--s));right:calc(6*var(--s) + env(safe-area-inset-right));top:calc(16*var(--s))}
  #s64t .gear{position:absolute;left:calc(3*var(--s) + env(safe-area-inset-left));top:calc(3*var(--s) + env(safe-area-inset-top));
    width:calc(9*var(--s));height:calc(9*var(--s));border-radius:50%;pointer-events:auto;display:flex;align-items:center;justify-content:center;
    background:rgba(20,20,28,.7);border:1px solid rgba(255,255,255,.3);opacity:.6;color:#fff;font-size:calc(5*var(--s))}
  #s64set{position:fixed;inset:0;z-index:2147483001;background:rgba(0,0,0,.55);display:flex;align-items:center;justify-content:center;
    font-family:system-ui,-apple-system,Roboto,sans-serif;color:#eee}
  #s64set[hidden]{display:none}
  #s64set .card{background:#15151d;border:1px solid #333;border-radius:16px;padding:18px 20px;width:min(440px,92vw);max-height:88vh;overflow:auto}
  #s64set h3{margin:0 0 12px;font-size:18px}
  #s64set label{display:flex;align-items:center;justify-content:space-between;gap:12px;margin:12px 0;font-size:15px}
  #s64set input[type=range]{width:55%}
  #s64set select{background:#222;color:#eee;border:1px solid #444;border-radius:8px;padding:6px}
  #s64set .row{display:flex;gap:10px;margin-top:16px;flex-wrap:wrap}
  #s64set button{flex:1;padding:11px;border-radius:10px;border:1px solid #444;background:#24242e;color:#eee;font-size:15px;font-weight:600}
  #s64set button.main{background:#f5b301;color:#2a1c00;border-color:#f5b301}
  #s64set .hint{font-size:12.5px;color:#999;margin-top:10px;line-height:1.4}
  .pl-keys{display:none!important}`;

  const held = new Set();
  let root, base, knob, zone, setBox;

  function build() {
    const st = document.createElement('style');
    st.textContent = CSS;
    document.head.appendChild(st);
    root = document.createElement('div');
    root.id = 's64t';
    root.hidden = true;
    root.innerHTML = `
      <div class="zone"><div class="base"><div class="knob"></div></div></div>
      <div class="b A" data-b="A">A</div><div class="b B" data-b="B">B</div><div class="b Z" data-b="Z">Z</div>
      <div class="b c CU" data-b="CU">\u25b2</div><div class="b c CD" data-b="CD">\u25bc</div>
      <div class="b c CL" data-b="CL">\u25c0</div><div class="b c CR" data-b="CR">\u25b6</div>
      <div class="b pill START" data-b="START">START</div><div class="b pill R" data-b="R">R</div>
      <div class="gear" title="${W[0]}">\u2699</div>`;
    document.body.appendChild(root);
    zone = root.querySelector('.zone');
    base = root.querySelector('.base');
    knob = root.querySelector('.knob');
    applyCfg();
    wireStick();
    wireButtons();
    root.querySelector('.gear').addEventListener('pointerdown', (e) => { e.preventDefault(); openSettings(); });
    buildSettings();
  }

  function restBase() {
    const r = zone.getBoundingClientRect();
    base.style.left = Math.max(r.width * 0.36, 1) + 'px';
    base.style.top = Math.max(r.height * 0.62, 1) + 'px';
    knob.style.transform = '';
  }

  function applyCfg() {
    root.style.setProperty('--k', cfg.size);
    root.style.setProperty('--o', cfg.opacity);
    restBase();
  }

  // the stick: appears under the thumb anywhere in the left part of the screen
  function wireStick() {
    let id = null, cx = 0, cy = 0;
    const radius = () => base.getBoundingClientRect().width * 0.5;
    zone.addEventListener('pointerdown', (e) => {
      if (id !== null) return;
      e.preventDefault();
      id = e.pointerId;
      try { zone.setPointerCapture(id); } catch (err) { /* ok */ }
      const r = zone.getBoundingClientRect();
      cx = e.clientX; cy = e.clientY;
      base.style.left = (cx - r.left) + 'px';
      base.style.top = (cy - r.top) + 'px';
      base.style.opacity = Math.min(1, cfg.opacity + 0.3);
      move(e);
    });
    const move = (e) => {
      if (e.pointerId !== id) return;
      e.preventDefault();
      const R = radius() || 1;
      let dx = e.clientX - cx, dy = e.clientY - cy;
      const d = Math.hypot(dx, dy);
      if (d > R) { dx *= R / d; dy *= R / d; }
      knob.style.transform = `translate(${dx}px,${dy}px)`;
      stick(dx / R, dy / R);
    };
    const end = (e) => {
      if (e.pointerId !== id) return;
      id = null;
      base.style.opacity = '';
      stick(0, 0);
      restBase();
    };
    zone.addEventListener('pointermove', move);
    zone.addEventListener('pointerup', end);
    zone.addEventListener('pointercancel', end);
    window.addEventListener('resize', () => { if (id === null) restBase(); });
  }

  // buttons: a finger can slide from one button to the next (A to B, along the C buttons)
  function wireButtons() {
    const fingers = new Map(); // pointerId -> button name
    const nameAt = (x, y) => {
      const el = document.elementFromPoint(x, y);
      const b = el && el.closest && el.closest('#s64t .b');
      return b ? b.dataset.b : null;
    };
    const refresh = () => {
      const want = new Set(fingers.values());
      want.delete(null);
      for (const n of Array.from(held)) if (!want.has(n)) { held.delete(n); button(n, false); mark(n, false); }
      for (const n of want) if (!held.has(n)) { held.add(n); button(n, true); mark(n, true); }
    };
    const mark = (n, on) => { const el = root.querySelector(`.b[data-b="${n}"]`); if (el) el.classList.toggle('on', on); };
    root.querySelectorAll('.b').forEach((el) => {
      el.addEventListener('pointerdown', (e) => {
        e.preventDefault();
        try { el.releasePointerCapture(e.pointerId); } catch (err) { /* ok */ }
        fingers.set(e.pointerId, el.dataset.b);
        refresh();
      });
    });
    window.addEventListener('pointermove', (e) => {
      if (!fingers.has(e.pointerId)) return;
      const n = nameAt(e.clientX, e.clientY);
      // sliding works among the action buttons, not onto START / R
      if (n && n !== fingers.get(e.pointerId) && n !== 'START' && n !== 'R' && fingers.get(e.pointerId) !== 'START') { fingers.set(e.pointerId, n); refresh(); }
    });
    const up = (e) => { if (fingers.delete(e.pointerId)) refresh(); };
    window.addEventListener('pointerup', up, true);
    window.addEventListener('pointercancel', up, true);
    T.dropFingers = () => { fingers.clear(); refresh(); };
  }

  // ---- settings panel ---------------------------------------------------------------------
  function buildSettings() {
    setBox = document.createElement('div');
    setBox.id = 's64set';
    setBox.hidden = true;
    setBox.innerHTML = `<div class="card">
      <h3>${W[0]}</h3>
      <label>${W[1]} <input type="range" min="0.7" max="1.4" step="0.05" data-k="size"></label>
      <label>${W[2]} <input type="range" min="0.15" max="1" step="0.05" data-k="opacity"></label>
      <label>${W[3]} <select data-k="stick">
        <option value="auto">${W[4]}</option><option value="analog">${W[5]}</option><option value="digital">${W[6]}</option></select></label>
      <label>${W[7]} <input type="checkbox" data-k="haptics"></label>
      <label>${W[8]} <input type="checkbox" data-k="visible"></label>
      <div class="row"><button data-act="levels">${W[9]}</button><button data-act="exit">${W[10]}</button></div>
      <div class="row"><button class="main" data-act="close">${W[11]}</button></div>
      <div class="hint">${W[12]}</div></div>`;
    document.body.appendChild(setBox);
    setBox.querySelectorAll('[data-k]').forEach((inp) => {
      const k = inp.dataset.k;
      if (inp.type === 'checkbox') inp.checked = !!cfg[k]; else inp.value = cfg[k];
      inp.addEventListener('input', () => {
        cfg[k] = inp.type === 'checkbox' ? inp.checked : inp.type === 'range' ? Number(inp.value) : inp.value;
        saveCfg(); applyCfg();
      });
    });
    setBox.addEventListener('click', (e) => {
      const act = e.target.dataset && e.target.dataset.act;
      if (e.target === setBox || act === 'close') closeSettings();
      else if (act === 'levels') { closeSettings(); const b = document.getElementById('levels-btn'); if (b) b.click(); }
      else if (act === 'exit') { closeSettings(); T.exit(); }
    });
  }
  function openSettings() { releaseAll(); if (T.dropFingers) T.dropFingers(); setBox.hidden = false; }
  function closeSettings() { setBox.hidden = true; }
  T.exit = () => {
    try { if (window.S64Android && S64Android.exitGame) { S64Android.exitGame(); return; } } catch (e) { /* fall through */ }
    history.back();
  };

  // ---- when to show the controls ----------------------------------------------------------
  function shouldShow() {
    const p = window.studioPlayer;
    if (p) {
      const crash = document.getElementById('crash');
      return !!p.playing && !p.menu && !(crash && !crash.hidden);
    }
    return !!document.querySelector('canvas'); // another page with a game canvas
  }
  function tick() {
    const p = window.studioPlayer;
    if (p && p.playing && !playingSince) playingSince = performance.now();
    if (origGet && polls % 30 === 0) realPad = !!getReal();
    const show = shouldShow();
    if (root.hidden === show) {
      root.hidden = !show;
      if (!show) { releaseAll(); if (T.dropFingers) T.dropFingers(); }
      else restBase();
    }
    const off = !cfg.visible || realPad;
    if (root.classList.contains('off') !== off) { root.classList.toggle('off', off); if (off) { releaseAll(); if (T.dropFingers) T.dropFingers(); } }
  }

  // the Android back button: open the level list while playing; from the list (or the title
  // card) leave the game. Returns 'handled' when it did something here.
  window.__s64back = function () {
    if (setBox && !setBox.hidden) { closeSettings(); return 'handled'; }
    const p = window.studioPlayer;
    if (p && p.playing && !p.menu) { const b = document.getElementById('levels-btn'); if (b) { b.click(); return 'handled'; } }
    return '';
  };

  // the app went to the background: let go of everything (no stuck run to the left)
  document.addEventListener('visibilitychange', () => { if (document.hidden) { releaseAll(); if (T.dropFingers) T.dropFingers(); } });
  window.addEventListener('blur', () => { releaseAll(); if (T.dropFingers) T.dropFingers(); });
  // a long press on the page must not open the text selection / context menu
  window.addEventListener('contextmenu', (e) => e.preventDefault(), true);

  function start() {
    build();
    setInterval(tick, 200);
    tick();
  }
  if (document.body) start(); else document.addEventListener('DOMContentLoaded', start);

  T.cfg = () => cfg;
  T.pad = pad;
  T.stats = () => ({ polls, realPad, analog: analogOn() });
})();
