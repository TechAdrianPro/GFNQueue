const byId = (id) => document.getElementById(id);

async function render() {
  const settings = await chrome.storage.local.get(DEFAULTS);
  const language = languageOf(settings.language);
  const t = TEXT[language];
  byId("overlayText").textContent = t.overlay;
  byId("regionText").textContent = t.region;
  byId("languageText").textContent = t.language;
  byId("language").options[0].textContent = t.system;
  byId("region").replaceChildren(
    ...Object.entries(REGIONS).map(([id, names]) => new Option(names[nameIndex(language)], id)));
  byId("enabled").checked = settings.enabled;
  byId("region").value = settings.region;
  byId("language").value = settings.language;
}

byId("enabled").onchange = (e) => chrome.storage.local.set({ enabled: e.target.checked });
byId("region").onchange = (e) => chrome.storage.local.set({ region: e.target.value, countryAuto: false });
byId("language").onchange = async (e) => {
  await chrome.storage.local.set({ language: e.target.value });
  render();
};
render();
