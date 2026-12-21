import { getInteractionMode, shortNameOf } from './stateMask.js';

const ALT_ALIASES = {
  hist_calcutta_1920: ['calcutta', 'kolkata', 'calcutta session', 'calcutta sep 1920', 'calcutta september 1920'],
  hist_nagpur_1920: ['nagpur', 'nagpur session', 'nagpur dec 1920', 'nagpur december 1920'],
  hist_madras_1927: ['madras', 'chennai', 'madras session', 'madras 1927'],
  hist_kheda: ['kheda', 'kheda satyagraha', 'kaira'],
  hist_champaran: ['champaran', 'champaran satyagraha'],
  hist_ahmedabad: ['ahmedabad', 'ahmedabad mill', 'ahmedabad mill workers', 'ahmedabad mill strike', 'ahmedabad satyagraha'],
  hist_jallianwala_bagh: ['jallianwala bagh', 'jallianwala', 'jallianwalla bagh', 'amritsar', 'jallianwala bagh amritsar'],
  hist_dandi: ['dandi', 'dandi march', 'salt march', 'navsari'],
  geo_soil_forest: ['forest and mountainous soil', 'forest and mountain soil', 'forest soil', 'mountain soil', 'mountainous soil', 'forest', 'mountain', 'mountainous', 'forest mountainous'],
  geo_soil_alluvial: ['alluvial', 'alluvial soil', 'alluvium'],
  geo_soil_red_yellow: ['red and yellow soil', 'red and yellow', 'red yellow soil', 'red yellow', 'red soil', 'yellow soil'],
  geo_soil_black: ['black', 'black soil', 'regur', 'regur soil', 'cotton soil', 'black cotton soil'],
  geo_soil_laterite: ['laterite', 'laterite soil'],
  geo_soil_arid: ['arid', 'arid soil', 'desert', 'desert soil'],
  geo_agri_rice: ['rice', 'paddy', 'major areas of rice', 'major area of rice', 'rice belt', 'rice area'],
  geo_agri_wheat: ['wheat', 'major areas of wheat', 'major area of wheat', 'wheat belt', 'wheat area'],
  geo_agri_sugarcane: ['sugarcane', 'sugar cane', 'sugar'],
  geo_agri_tea: ['tea'],
  geo_agri_coffee: ['coffee'],
  geo_agri_rubber: ['rubber'],
  geo_agri_cotton: ['cotton'],
  geo_agri_jute: ['jute'],
  geo_iron_mayurbhanj: ['mayurbhanj', 'mayurbhanj mine', 'mayurbhanj iron ore'],
  geo_iron_durg: ['durg', 'durg mine', 'durg iron ore'],
  geo_iron_bailadila: ['bailadila', 'bailadella', 'bailadila mine'],
  geo_iron_bellary: ['bellary', 'ballari', 'bellari', 'balari'],
  geo_iron_kudremukh: ['kudremukh', 'kudremuk', 'kudremukh mine'],
  geo_coal_raniganj: ['raniganj', 'raniganj coal', 'ranigunj'],
  geo_coal_bokaro: ['bokaro', 'bokaro coal'],
  geo_coal_talcher: ['talcher', 'talchir', 'talcher coal'],
  geo_coal_neyveli: ['neyveli', 'naiveli', 'neyveli coal'],
  geo_oil_digboi: ['digboi', 'digboi oil', 'digboi oil field'],
  geo_oil_naharkatia: ['naharkatia', 'naharkatiya', 'nahorkatiya'],
  geo_oil_mumbai_high: ['mumbai high', 'bombay high'],
  geo_oil_bassien: ['bassein', 'bassien', 'vasai', 'bassein oil field'],
  geo_oil_kalol: ['kalol', 'kalol oil field'],
  geo_oil_ankaleshwar: ['ankleshwar', 'ankaleshwar', 'ankleshvar'],
  geo_port_kandla: ['kandla', 'deendayal', 'deendayal port', 'kandla port'],
  geo_port_marmagao: ['marmagao', 'mormugao', 'marmagoa'],
  geo_port_tuticorin: ['tuticorin', 'thoothukudi', 'tuticorn'],
  geo_port_kochi: ['kochi', 'cochin', 'kochchi'],
  geo_port_haldia: ['haldia', 'kolkata', 'calcutta'],
  geo_port_mumbai: ['mumbai', 'bombay'],
  geo_port_chennai: ['chennai', 'madras'],
  geo_port_visakhapatnam: ['vishakhapatnam', 'visakhapatnam', 'vizag'],
  geo_port_new_mangalore: ['new mangalore', 'mangalore', 'mangaluru'],
  geo_port_paradip: ['paradwip', 'paradip', 'paradeep'],
  geo_airport_amritsar: ['amritsar', 'raja sansi', 'sri guru ram dass jee', 'sri guru ram das jee'],
  geo_airport_delhi: ['delhi', 'new delhi', 'indira gandhi', 'indira gandhi international', 'igi'],
  geo_airport_mumbai: ['mumbai', 'chhatrapati shivaji', 'chhatrapati shivaji maharaj', 'bombay'],
  geo_airport_chennai: ['chennai', 'meenam bakkam', 'meenambakkam', 'madras'],
  geo_airport_kolkata: ['kolkata', 'netaji subhash chandra bose', 'netaji', 'dum dum', 'calcutta'],
  geo_airport_hyderabad: ['hyderabad', 'rajiv gandhi', 'rajiv gandhi international', 'shamshabad']
};

function normalize(raw) {
  return String(raw || '')
    .toLowerCase()
    .replace(/&/g, ' and ')
    .replace(/[^a-z0-9\s]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

function levenshtein(a, b) {
  if (a === b) return 0;
  if (!a.length) return b.length;
  if (!b.length) return a.length;
  let prev = Array.from({ length: b.length + 1 }, (_, i) => i);
  let curr = new Array(b.length + 1);
  for (let i = 1; i <= a.length; i++) {
    curr[0] = i;
    for (let j = 1; j <= b.length; j++) {
      const cost = a[i - 1] === b[j - 1] ? 0 : 1;
      curr[j] = Math.min(curr[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost);
    }
    const tmp = prev;
    prev = curr;
    curr = tmp;
  }
  return prev[b.length];
}

function buildCandidates(point) {
  const out = new Set();
  out.add(normalize(point.name));
  out.add(normalize(shortNameOf(point)));
  const m = /\(([^)]+)\)/.exec(point.name);
  if (m && m[1] && !/19|major|sep|dec/i.test(m[1])) {
    out.add(normalize(m[1]));
  }
  for (const a of ALT_ALIASES[point.id] || []) out.add(normalize(a));
  out.delete('');
  return Array.from(out);
}

export function isAnswerMatch(rawInput, point) {
  const input = normalize(rawInput);
  if (input.length < 2) return false;
  const candidates = buildCandidates(point);
  if (candidates.includes(input)) return true;

  const maxDist = input.length >= 9 ? 2 : input.length >= 5 ? 1 : 0;
  if (maxDist > 0 && candidates.some((c) => c.length >= 5 && Math.abs(c.length - input.length) <= maxDist && levenshtein(input, c) <= maxDist)) {
    return true;
  }
  if (getInteractionMode(point) !== 'PIN_DROP') {
    const words = input.split(' ');
    if (candidates.some((c) => c.length >= 4 && (words.includes(c) || input.includes(c)) && input.length <= c.length + 14)) {
      return true;
    }
  }
  return false;
}

export function hintText(point) {
  const first = shortNameOf(point).charAt(0).toUpperCase();
  if (point.subGroup === 'Major Soil Types') return `Hint: Starts with '${first}' • Soil type found in shaded belt`;
  if (point.subGroup === 'Major Crop Areas') return `Hint: Starts with '${first}' • Major food crop belt`;
  if (point.subGroup === 'Major Producer States') return `Hint: Starts with '${first}' • Major crop grown in ${point.state}`;
  if (point.subGroup === 'Iron Ore Mines') return `Hint: Starts with '${first}' • Iron ore mine in ${point.state}`;
  if (point.subGroup === 'Coal Mines') return `Hint: Starts with '${first}' • Coal mine in ${point.state}`;
  if (point.subGroup === 'Oil Fields') return `Hint: Starts with '${first}' • Oil field in ${point.state}`;
  return `Hint: Starts with '${first}' • Located in ${point.state}`;
}

export function promptTitle(point) {
  const map = {
    'Major Soil Types': 'Identify this shaded soil type',
    'Major Crop Areas': 'Identify this major crop belt',
    'Major Producer States': 'Which crop is majorly produced here?',
    'Iron Ore Mines': 'Identify this Iron Ore Mine',
    'Coal Mines': 'Identify this Coal Mine',
    'Oil Fields': 'Identify this Oil Field',
    'Congress Sessions': 'Identify this INC Session',
    'Satyagraha Movements': 'Identify this Satyagraha centre',
    'Jallianwala Bagh': 'Identify this historic site',
    'Dandi March': 'Identify this coastal march site',
    'Major Dams': 'Identify this Dam',
    'Thermal Power Plants': 'Identify this Thermal Plant',
    'Nuclear Power Plants': 'Identify this Nuclear Plant',
    'Cotton Textile Industries': 'Identify this Cotton Textile centre',
    'Iron and Steel Plants': 'Identify this Steel Plant',
    'Software Technology Parks': 'Identify this Software Tech Park',
    'Major Sea Ports': 'Identify this Sea Port',
    'International Airports': 'Identify this International Airport'
  };
  return map[point.subGroup] || 'Identify the marked location';
}

export function placeholderText(point) {
  if (point.subGroup === 'Major Soil Types') return 'e.g., Black Soil, Alluvial…';
  if (point.subGroup === 'Major Crop Areas') return 'e.g., Rice or Wheat';
  if (point.subGroup === 'Major Producer States') return 'e.g., Tea, Coffee, Cotton…';
  return 'Type the name here…';
}
