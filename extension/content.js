const BUSY_PHRASES = ["players ahead", "position in queue", "finding next", "next available",
  "graczy przed", "pozycja w kolejce", "szukam następnego"];
let settings = { ...DEFAULTS };
let host = null;
let root = null;
let fetchedAt = 0;
let snapshot;

function isBusy() {
  // The game stream is a WebRTC video, which uses srcObject; promo videos use src.
  const streaming = [...document.querySelectorAll("video")].some(
    (v) => v.srcObject && v.clientWidth > innerWidth / 2 && v.clientHeight > innerHeight / 2);
  if (streaming) return true;
  const text = document.body.innerText.toLowerCase();
  return BUSY_PHRASES.some((phrase) => text.includes(phrase));
}

function show() {
  host = document.createElement("div");
  host.id = "gfn-queue-overlay";
  root = host.attachShadow({ mode: "open" });
  root.innerHTML = `<style>
    .card { position: fixed; top: 80px; right: 16px; z-index: 2147483647; width: 304px; box-sizing: border-box;
      padding: 4px 0 8px 14px; border-radius: 14px; background: #101418ed; color: #f4f7f8;
      font: 14px system-ui, sans-serif; font-variant-numeric: tabular-nums; }
    .row { display: flex; align-items: center; }
    .queue { min-width: 56px; text-align: center; }
    .position { color: #76e4a6; font-size: 36px; font-weight: 700; line-height: 1; }
    .muted { color: #b8c4cc; }
    .label { font-size: 12px; }
    .divider { width: 1px; height: 40px; margin: 0 10px; background: #ffffff24; }
    .info { flex: 1; min-width: 0; }
    .info div, .footer { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
    .eta { font-size: 19px; font-weight: 700; }
    button { width: 44px; height: 52px; border: 0; border-radius: 8px; background: none; color: #b8c4cc;
      font-size: 24px; cursor: pointer; }
    button:hover, button:focus-visible { background: #ffffff33; }
    .footer { font-size: 12px; padding-right: 14px; }
  </style>
  <div class="card">
    <div class="row">
      <div class="queue"><div class="position"></div><div class="muted label"></div></div>
      <div class="divider"></div>
      <div class="info"><div class="eta"></div><div class="muted server"></div></div>
      <button type="button">×</button>
    </div>
    <div class="muted footer"></div>
  </div>`;
  root.querySelector("button").onclick = () => chrome.storage.local.set({ enabled: false });
  document.documentElement.append(host);
}

function render() {
  const language = languageOf(settings.language);
  const t = TEXT[language];
  const set = (selector, value) => (root.querySelector(selector).textContent = value);
  const region = (REGIONS[settings.region] || REGIONS.EU)[nameIndex(language)];
  root.querySelector("button").setAttribute("aria-label", t.hide);
  set(".label", t.queue);
  set(".position", snapshot ? snapshot.position : "—");
  set(".eta", snapshot ? `ETA ${formatEta(snapshot.eta)}` : snapshot === null ? t.noData : t.loading);
  set(".server", snapshot
    ? SERVERS[serverKey(snapshot.id)]?.[nameIndex(language)] ?? t.unknown
    : snapshot === null ? t.check : region);
  set(".footer", snapshot ? t.updated(formatDistance(snapshot.distance), formatUpdated(snapshot.updated)) : "");
}

async function refresh() {
  fetchedAt = Date.now();
  const region = settings.region;
  const reply = await chrome.runtime.sendMessage({ type: "queue", region }).catch(() => null);
  if (region !== settings.region) return;
  snapshot = reply?.snapshot ?? null;
  if (host) render();
}

function tick() {
  // After the extension is reloaded, the old script loses its connection.
  if (!chrome.runtime?.id) return host?.remove();
  if (!settings.enabled || isBusy()) {
    host?.remove();
    host = null;
    return;
  }
  const appeared = !host;
  if (appeared) {
    show();
    render();
  }
  if (appeared || Date.now() - fetchedAt >= 90000) refresh();
}

chrome.storage.onChanged.addListener((changes) => {
  for (const [key, { newValue }] of Object.entries(changes)) settings[key] = newValue;
  if (changes.region) {
    snapshot = undefined;
    refresh();
  }
  if (host) render();
  tick();
});

chrome.storage.local.get(DEFAULTS).then((stored) => {
  settings = stored;
  tick();
  setInterval(tick, 1000);
});
