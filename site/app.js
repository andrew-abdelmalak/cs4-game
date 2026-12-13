const N = 15;
const HERO_NAMES = [
  "Joel Miller", "Ellie Williams", "Tess", "Riley Abel", "Tommy Miller",
  "Bill", "David", "Henry Burell", "Andrew Beda"
];

const el = (id) => document.getElementById(id);
const model = {
  api: null,
  source: "loading",
  state: null,
  frameIndex: 0,
  reveal: false,
  target: null,
  logs: [],
  fallbackReason: ""
};

const board = el("board");
const status = el("engine-status");
const logBox = el("log");
const picker = el("hero-picker");
const recordControls = el("record-controls");
const recordedFrames = window.LOUL && Array.isArray(window.LOUL.RUN) ? window.LOUL.RUN : [];
el("theme").textContent = document.documentElement.dataset.theme === "dark" ? "Light" : "Dark";

function setStatus(text, real) {
  status.textContent = text;
  status.classList.toggle("real", Boolean(real));
}

function pushLog(text) {
  if (!text) return;
  if (model.logs[model.logs.length - 1] !== text) model.logs.push(text);
  model.logs = model.logs.slice(-12);
}

function jsonState(raw) {
  return typeof raw === "string" ? JSON.parse(raw) : raw;
}

function startReal(index) {
  if (!model.api || typeof model.api.start !== "function") return;
  try {
    model.source = "real";
    model.target = null;
    model.logs = [];
    model.state = jsonState(model.api.start(index));
    pushLog(model.state.message);
    setStatus("Real Java engine", true);
    render();
  } catch (error) {
    useRecorded("TeaVM loaded but the adapter did not start: " + error.message);
  }
}

function useRecorded(reason) {
  model.source = "recorded";
  model.api = null;
  model.frameIndex = 0;
  model.fallbackReason = reason || "The generated TeaVM module is not in this preview.";
  setStatus("Recorded Java run", false);
  renderRecorded();
}

function currentFrame() {
  return recordedFrames[Math.max(0, Math.min(model.frameIndex, recordedFrames.length - 1))];
}

function recordView(frame) {
  const heroes = frame && Array.isArray(frame.heroes) ? frame.heroes : [];
  const cells = [];
  for (let row = 0; row < N; row += 1) {
    for (let column = 0; column < N; column += 1) {
      const index = row * N + column;
      cells.push({
        x: row,
        y: column,
        visible: Boolean(frame && frame.vis && frame.vis[index] === "1"),
        kind: frame && frame.cells ? frame.cells[index] || "." : "."
      });
    }
  }
  return {
    turn: frame ? frame.t : 0,
    active: 0,
    heroes,
    zombies: frame ? frame.z : 0,
    vaccines: 0,
    inventoryVaccines: heroes.reduce((sum, hero) => sum + (hero.v || 0), 0),
    supplies: 0,
    inventorySupplies: heroes.reduce((sum, hero) => sum + (hero.s || 0), 0),
    message: frame ? frame.log : "No recording is available.",
    win: false,
    over: false,
    cells
  };
}

function cellFor(view, row, column) {
  return view.cells.find((cell) => cell.x === row && cell.y === column) || {
    x: row, y: column, visible: false, kind: "."
  };
}

function renderBoard(view) {
  const focused = board.contains(document.activeElement) ? document.activeElement.dataset : null;
  board.replaceChildren();
  for (let row = N - 1; row >= 0; row -= 1) {
    for (let column = 0; column < N; column += 1) {
      const cell = cellFor(view, row, column);
      const hidden = !model.reveal && !cell.visible;
      const shownKind = hidden ? "#" : cell.kind;
      const button = document.createElement("button");
      button.type = "button";
      button.className = "cell " + (hidden ? "fog" : kindClass(cell.kind));
      if (model.target === row + "," + column) button.classList.add("target");
      button.textContent = shownKind;
      button.dataset.row = String(row);
      button.dataset.column = String(column);
      button.setAttribute("role", "gridcell");
      button.setAttribute("aria-label", "Row " + row + ", column " + column + ", " + cellLabel(shownKind, hidden));
      button.addEventListener("click", () => targetCell(row, column, cell));
      board.appendChild(button);
      if (focused && focused.row === String(row) && focused.column === String(column)) button.focus();
    }
  }
}

function kindClass(kind) {
  return {
    H: "hero",
    Z: "zombie",
    V: "vaccine",
    S: "supply",
    T: "trap"
  }[kind] || "";
}

function cellLabel(kind, hidden) {
  if (hidden) return "fog";
  return {
    H: "hero",
    Z: "zombie",
    V: "vaccine",
    S: "supply",
    T: "hidden trap",
    ".": "empty"
  }[kind] || "unknown";
}

function targetCell(row, column, cell) {
  if (model.source !== "real") {
    pushLog("Recorded mode shows saved Java states. Start the Pages build with the TeaVM module to play.");
    renderLog();
    return;
  }
  if (cell.kind !== "H" && cell.kind !== "Z") {
    pushLog("Targeting requires a character cell.");
    renderLog();
    return;
  }
  model.target = row + "," + column;
  try {
    model.state = jsonState(model.api.targetAt(row, column));
    pushLog(model.state.message);
    render();
  } catch (error) {
    pushLog("Target error: " + error.message);
    renderLog();
  }
}

function act(action) {
  if (model.source !== "real" || !model.api) {
    pushLog("Recorded mode is read-only.");
    renderLog();
    return;
  }
  try {
    model.state = jsonState(model.api.act(action));
    pushLog(model.state.message);
    render();
  } catch (error) {
    pushLog("Engine error: " + error.message);
    renderLog();
  }
}

function targetNearest() {
  if (model.source !== "real" || !model.state) return;
  const hero = model.state.heroes[model.state.active];
  if (!hero) return;
  const candidates = model.state.cells
    .filter((cell) => cell.kind === "Z" && cell.visible)
    .map((cell) => ({
      cell,
      distance: Math.abs(cell.x - hero.x) + Math.abs(cell.y - hero.y)
    }))
    .sort((a, b) => a.distance - b.distance);
  if (candidates[0]) targetCell(candidates[0].cell.x, candidates[0].cell.y, candidates[0].cell);
  else {
    pushLog("No visible zombie is available to target.");
    renderLog();
  }
}

function renderHud(view) {
  const hero = view.heroes[view.active] || view.heroes[0];
  el("hud-name").textContent = hero ? hero.n || hero.name : "No living heroes";
  el("hud-class").textContent = hero ? hero.c || hero.className : "None";
  el("hud-pos").textContent = hero ? "(" + hero.x + ", " + hero.y + ")" : "None";
  el("hud-hp").textContent = hero ? (hero.hp || 0) + " / " + (hero.mhp || hero.maxHp || 0) : "None";
  el("hud-ap").textContent = hero ? (hero.ap || 0) + " / " + (hero.map || hero.maxAp || 0) : "None";
  el("hud-inventory").textContent = hero ? (hero.v || hero.vaccines || 0) + " V · " + (hero.s || hero.supplies || 0) + " S" : "None";
  el("hud-turn").textContent = String(view.turn || 0);
  el("hud-counts").textContent = (view.heroes.length || 0) + " H · " + (view.zombies || 0) + " Z";
}

function renderPicker() {
  picker.replaceChildren();
  const heading = document.createElement("h3");
  heading.textContent = model.source === "real" ? "Restart with a heroes.csv row" : "Starting hero choices";
  picker.appendChild(heading);
  HERO_NAMES.forEach((name, index) => {
    const button = document.createElement("button");
    button.type = "button";
    button.className = "hero-choice";
    button.textContent = name;
    button.title = "Start a new game as " + name;
    button.disabled = model.source !== "real";
    button.setAttribute("aria-pressed", "false");
    button.addEventListener("click", () => startReal(index));
    picker.appendChild(button);
  });
}

function renderLog() {
  logBox.replaceChildren();
  model.logs.forEach((line) => {
    const paragraph = document.createElement("p");
    paragraph.textContent = line;
    logBox.appendChild(paragraph);
  });
  logBox.scrollTop = logBox.scrollHeight;
}

function renderControls() {
  const disabled = model.source !== "real";
  document.querySelectorAll("[data-action]").forEach((button) => {
    button.disabled = disabled;
  });
  recordControls.classList.toggle("visible", model.source === "recorded");
}

function render() {
  if (!model.state) return;
  renderBoard(model.state);
  renderHud(model.state);
  renderPicker();
  renderControls();
  if (model.state.win) pushLog("Win condition reached.");
  if (model.state.over && !model.state.win) pushLog("The engine reports game over.");
  renderLog();
}

function renderRecorded() {
  if (!recordedFrames.length) {
    model.state = recordView(null);
    model.logs = [model.fallbackReason];
  } else {
    const frame = currentFrame();
    model.state = recordView(frame);
    model.logs = recordedFrames.slice(0, model.frameIndex + 1).map((entry) => entry.log);
    if (model.fallbackReason) model.logs.unshift(model.fallbackReason);
  }
  render();
  el("board-note").textContent = "Recorded Java run, read-only. Use Previous or Next to step through saved states from ConsoleMain --demo.";
}

function renderEngineNote() {
  if (model.source === "real") {
    el("board-note").textContent = "Real engine state. Click a character cell to target it. Keyboard: arrows or WASD move, T targets, X attacks, C cures, U uses a special, E ends the turn.";
  }
}

function updateRecorded(step) {
  if (!recordedFrames.length) return;
  model.frameIndex = Math.max(0, Math.min(recordedFrames.length - 1, model.frameIndex + step));
  renderRecorded();
}

function toggleTheme() {
  const next = document.documentElement.dataset.theme === "dark" ? "light" : "dark";
  document.documentElement.dataset.theme = next;
  try { localStorage.setItem("loul-theme", next); } catch (ignored) {}
  el("theme").textContent = next === "dark" ? "Light" : "Dark";
}

document.querySelectorAll("[data-action]").forEach((button) => {
  button.addEventListener("click", () => act(button.dataset.action));
});

el("reset").addEventListener("click", () => {
  if (model.source === "real") startReal(0);
  else {
    model.frameIndex = 0;
    renderRecorded();
  }
});
el("record-prev").addEventListener("click", () => updateRecorded(-1));
el("record-next").addEventListener("click", () => updateRecorded(1));
el("record-reset").addEventListener("click", () => {
  model.frameIndex = 0;
  renderRecorded();
});
el("theme").addEventListener("click", toggleTheme);
el("reveal").addEventListener("click", () => {
  model.reveal = !model.reveal;
  el("reveal").setAttribute("aria-pressed", String(model.reveal));
  el("reveal").textContent = model.reveal ? "Hide layout" : "Show hidden layout";
  render();
});

board.addEventListener("keydown", (event) => {
  if (!board.contains(event.target) && event.target !== board) return;
  const actions = {
    ArrowUp: "UP", w: "UP", W: "UP",
    ArrowDown: "DOWN", s: "DOWN", S: "DOWN",
    ArrowLeft: "LEFT", a: "LEFT", A: "LEFT",
    ArrowRight: "RIGHT", d: "RIGHT", D: "RIGHT",
    x: "ATTACK", X: "ATTACK", c: "CURE", C: "CURE",
    u: "SPECIAL", U: "SPECIAL", e: "END", E: "END"
  };
  if (event.key === "t" || event.key === "T") {
    event.preventDefault();
    targetNearest();
    return;
  }
  if (!actions[event.key]) return;
  event.preventDefault();
  act(actions[event.key]);
});

(async function loadModule() {
  try {
    const loaded = await import("./teavm/engine.js");
    model.api = loaded.default || loaded;
    if (typeof model.api.start !== "function" || typeof model.api.act !== "function") {
      throw new Error("expected exported adapter methods were not found");
    }
    startReal(0);
    renderEngineNote();
  } catch (error) {
    useRecorded("TeaVM module unavailable in this preview. " + error.message);
  }
}());

