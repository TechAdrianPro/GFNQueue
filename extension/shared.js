// Ported from the Android app: ServerRegions.kt, ServerGeo.kt, Formatters.kt, strings.xml.
const DEFAULTS = { enabled: true, region: "EU", countryAuto: true, language: "system" };

// id: [Polish name, English name, API regions, server prefix, prefer fastest]
const REGIONS = {
  EU: ["Europa — najlepszy serwer", "Europe — best server", ["EU"], "", true],
  AMERICAS: ["Ameryka — najlepszy serwer", "Americas — best server", ["US", "CA"], "", true],
  ASIA: ["Azja — najlepszy serwer", "Asia — best server", ["JP", "IN", "KR", "THAI", "MY"], "", true],
  PL: ["Polska", "Poland", ["EU"], "NP-WAW"],
  DE: ["Niemcy", "Germany", ["EU"], "NP-FRK"],
  FR: ["Francja", "France", ["EU"], "NP-PAR"],
  GB: ["Wielka Brytania", "United Kingdom", ["EU"], "NP-LON"],
  NL: ["Holandia", "Netherlands", ["EU"], "NP-AMS"],
  SE: ["Szwecja", "Sweden", ["EU"], "NP-STH"],
  BG: ["Bułgaria", "Bulgaria", ["EU"], "NP-SOF"],
  US: ["Stany Zjednoczone", "United States", ["US"], ""],
  CA: ["Kanada", "Canada", ["CA"], ""],
  JP: ["Japonia", "Japan", ["JP"], ""],
  IN: ["Indie", "India", ["IN"], ""],
  KR: ["Korea Południowa", "South Korea", ["KR"], ""],
  THAI: ["Tajlandia", "Thailand", ["THAI"], ""],
  MY: ["Malezja", "Malaysia", ["MY"], ""],
};

// server key: [Polish name, English name, latitude, longitude]
const SERVERS = {
  "NP-WAW": ["Polska", "Poland", 52.2297, 21.0122],
  "NP-LON": ["Wielka Brytania", "United Kingdom", 51.5074, -0.1278],
  "NP-LON-05": ["Wielka Brytania 2", "United Kingdom 2", 51.5074, -0.1278],
  "NP-LON-06": ["Wielka Brytania 2", "United Kingdom 2", 51.5074, -0.1278],
  "NP-LON-07": ["Wielka Brytania 1", "United Kingdom 1", 51.5074, -0.1278],
  "NP-LON-08": ["Wielka Brytania 1", "United Kingdom 1", 51.5074, -0.1278],
  "NP-AMS": ["Holandia Północna", "Netherlands North", 52.3676, 4.9041],
  "NP-AMS-05": ["Holandia Południowa", "Netherlands South", 52.3676, 4.9041],
  "NP-AMS-07": ["Holandia Południowa", "Netherlands South", 52.3676, 4.9041],
  "NP-FRK": ["Niemcy", "Germany", 50.1109, 8.6821],
  "NP-PAR": ["Francja", "France", 48.8566, 2.3522],
  "NP-PAR-04": ["Francja 2", "France 2", 48.8566, 2.3522],
  "NP-PAR-05": ["Francja 1", "France 1", 48.8566, 2.3522],
  "NP-PAR-06": ["Francja 1", "France 1", 48.8566, 2.3522],
  "NP-PAR-07": ["Francja 1", "France 1", 48.8566, 2.3522],
  "NP-STH": ["Szwecja", "Sweden", 59.3293, 18.0686],
  "NP-SOF": ["Bułgaria", "Bulgaria", 42.6977, 23.3219],
  "NP-DAL": ["Teksas", "Texas", 32.7767, -96.797],
  "NP-ASH": ["Wirginia", "Virginia", 39.0438, -77.4874],
  "NP-CHI": ["Illinois", "Illinois", 41.8781, -87.6298],
  "NP-NWK": ["New Jersey", "New Jersey", 40.7357, -74.1724],
  "NP-PDX": ["Oregon", "Oregon", 45.5152, -122.6784],
  "NP-ATL": ["Georgia (USA)", "Georgia (USA)", 33.749, -84.388],
  "NP-MIA": ["Floryda", "Florida", 25.7617, -80.1918],
  "NP-LAX": ["Kalifornia Południowa", "Southern California", 34.0522, -118.2437],
  "NP-PHX": ["Arizona", "Arizona", 33.4484, -112.074],
  "NP-SJC6": ["Kalifornia Północna", "Northern California", 37.3382, -121.8863],
  "NP-YYZ": ["Ontario", "Ontario", 43.6532, -79.3832],
  "NP-MON": ["Quebec", "Quebec", 45.5019, -73.5674],
  "NP-TYO": ["Japonia", "Japan", 35.6762, 139.6503],
  "NP-BOM": ["Mumbaj", "Mumbai", 19.076, 72.8777],
  "NPA-GKR-SEL": ["Korea Południowa", "South Korea", 37.5665, 126.978],
  "NPA-BPC-BKK": ["Tajlandia", "Thailand", 13.7563, 100.5018],
  "NPA-YES-KUL": ["Malezja", "Malaysia", 3.139, 101.6869],
};

const TEXT = {
  pl: { queue: "w kolejce", loading: "Ładowanie…", noData: "Brak danych", check: "Sprawdź połączenie", unknown: "Nieznana lokalizacja",
    hide: "Ukryj okienko kolejki", updated: (d, t) => `${d} od PL · akt. ${t}`, region: "Region", language: "Język",
    overlay: "Nakładka w GeForce NOW", system: "Systemowy" },
  en: { queue: "in queue", loading: "Loading…", noData: "No data", check: "Check connection", unknown: "Unknown location",
    hide: "Hide queue window", updated: (d, t) => `${d} from PL · updated ${t}`, region: "Region", language: "Language",
    overlay: "Overlay in GeForce NOW", system: "System" },
};

const languageOf = (setting) =>
  setting === "system" ? (navigator.language.startsWith("pl") ? "pl" : "en") : setting;
const nameIndex = (language) => (language === "pl" ? 0 : 1);

function serverKey(id) {
  const asia = ["NPA-BPC-BKK", "NPA-GKR-SEL", "NPA-YES-KUL"].find((k) => id.startsWith(k.slice(0, 7)));
  if (asia) return asia;
  const numbered = Object.keys(SERVERS).find((k) => /-\d\d$/.test(k) && id.startsWith(k));
  return numbered || id.split("-").slice(0, 2).join("-");
}

function distanceFromPoland(id) {
  const geo = SERVERS[serverKey(id)];
  if (!geo) return null;
  const rad = (deg) => (deg * Math.PI) / 180;
  const a = Math.sin(rad(geo[2] - 52.2297) / 2) ** 2 +
    Math.cos(rad(52.2297)) * Math.cos(rad(geo[2])) * Math.sin(rad(geo[3] - 21.0122) / 2) ** 2;
  return Math.round((2 * 6371 * Math.asin(Math.sqrt(a))) / 10) * 10;
}

function formatEta(seconds) {
  const hours = Math.floor(seconds / 3600);
  const minutes = Math.floor((seconds % 3600) / 60);
  if (hours > 0) return `${hours} h ${minutes} min`;
  return minutes > 0 ? `${minutes} min` : "<1 min";
}

const formatDistance = (km) => (km === null ? "—" : km === 0 ? "0 km" : `~${km} km`);
const formatUpdated = (epoch) =>
  new Date(epoch * 1000).toLocaleTimeString("pl-PL", { hour: "2-digit", minute: "2-digit" });

function selectServer(data, regionId) {
  const [, , apiRegions, prefix, fastest] = REGIONS[regionId] || REGIONS.EU;
  const now = Math.floor(Date.now() / 1000);
  const list = [];
  for (const [id, item] of Object.entries(data)) {
    if (!apiRegions.includes(item.Region) || !id.startsWith(prefix)) continue;
    const updated = Number(item["Last Updated"]) || 0;
    const position = Number(item.QueuePosition ?? -1);
    if (updated <= 0 || now - updated > 1800 || updated > now + 300 || !(position >= 0)) continue;
    const eta = Number(item.eta ?? -1);
    list.push({
      id, position, updated,
      eta: eta >= 0 ? Math.floor(eta / 1000) : 120 + position * (position < 100 ? 6 : 25),
      distance: distanceFromPoland(id),
    });
  }
  if (!list.length) return null;
  const km = (s) => s.distance ?? Infinity;
  if (fastest) return list.sort((a, b) => a.eta - b.eta || a.position - b.position || km(a) - km(b))[0];
  const min = Math.min(...list.map((s) => s.position));
  const limit = min + Math.max(3, Math.floor(min / 10));
  return list.filter((s) => s.position <= limit).sort((a, b) => km(a) - km(b) || a.position - b.position)[0];
}
