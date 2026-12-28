importScripts("shared.js");

let cache = { at: 0, data: null };

async function queueData() {
  if (cache.data && Date.now() - cache.at < 10000) return cache.data;
  const response = await fetch("https://api.printedwaste.com/gfn/queue/", { signal: AbortSignal.timeout(10000) });
  if (!response.ok) throw new Error(`HTTP ${response.status}`);
  const json = await response.json();
  if (!json.status || !json.data) throw new Error("API returned an error");
  cache = { at: Date.now(), data: json.data };
  return json.data;
}

chrome.runtime.onMessage.addListener((message, sender, reply) => {
  if (message.type !== "queue") return false;
  queueData()
    .then((data) => reply({ snapshot: selectServer(data, message.region) }))
    .catch(() => reply({ snapshot: null }));
  return true;
});

chrome.runtime.onInstalled.addListener(async () => {
  if (!(await chrome.storage.local.get(DEFAULTS)).countryAuto) return;
  let country = navigator.language.split("-")[1];
  try {
    const json = await (await fetch("https://ipwho.is/", { signal: AbortSignal.timeout(5000) })).json();
    if (json.success && json.country_code) country = json.country_code;
  } catch {
    // Keep the browser's region.
  }
  const region = { UK: "GB", TH: "THAI" }[country] || country;
  if (REGIONS[region]) await chrome.storage.local.set({ region });
});
