import {PRIORITY_SEED} from './prioritySeed.js';

// The 80 municipalities of Macedonia: [code used by the API, Macedonian name, English name, Albanian name].
// Listed in Macedonian alphabetical order (А Б В Г Д Ѓ Е Ж З Ѕ И Ј К Л Љ М Н Њ О П Р С Т Ќ У Ф Х Ц Ч Џ Ш).
export const MUNICIPALITIES = [
    ['AERODROM', 'Аеродром', 'Aerodrom', 'Aerodrom'],
    ['ARACINOVO', 'Арачиново', 'Aračinovo', 'Haraçinë'],
    ['BEROVO', 'Берово', 'Berovo', 'Berovë'],
    ['BITOLA', 'Битола', 'Bitola', 'Manastir'],
    ['BOGDANCI', 'Богданци', 'Bogdanci', 'Bogdanc'],
    ['BOGOVINJE', 'Боговиње', 'Bogovinje', 'Bogovinë'],
    ['BOSILOVO', 'Босилово', 'Bosilovo', 'Bosilovë'],
    ['BRVENICA', 'Брвеница', 'Brvenica', 'Bërvenicë'],
    ['BUTEL', 'Бутел', 'Butel', 'Butel'],
    ['VALANDOVO', 'Валандово', 'Valandovo', 'Vallandovë'],
    ['VASILEVO', 'Василево', 'Vasilevo', 'Vasilevë'],
    ['VEVCANI', 'Вевчани', 'Vevčani', 'Vevçan'],
    ['VELES', 'Велес', 'Veles', 'Veles'],
    ['VINICA', 'Виница', 'Vinica', 'Vinicë'],
    ['VRAPCISTE', 'Врапчиште', 'Vrapčište', 'Vrapçisht'],
    ['GAZI_BABA', 'Гази Баба', 'Gazi Baba', 'Gazi Babë'],
    ['GEVGELIJA', 'Гевгелија', 'Gevgelija', 'Gjevgjeli'],
    ['GOSTIVAR', 'Гостивар', 'Gostivar', 'Gostivar'],
    ['GRADSKO', 'Градско', 'Gradsko', 'Gradsko'],
    ['DEBAR', 'Дебар', 'Debar', 'Dibër'],
    ['DEBARCA', 'Дебарца', 'Debarca', 'Debarcë'],
    ['DELCEVO', 'Делчево', 'Delčevo', 'Dellçevë'],
    ['DEMIR_KAPIJA', 'Демир Капија', 'Demir Kapija', 'Demir Kapi'],
    ['DEMIR_HISAR', 'Демир Хисар', 'Demir Hisar', 'Demir Hisar'],
    ['DOJRAN', 'Дојран', 'Dojran', 'Dojran'],
    ['DOLNENI', 'Долнени', 'Dolneni', 'Dollnen'],
    ['GJORCE_PETROV', 'Ѓорче Петров', 'Gjorče Petrov', 'Gjorçe Petrov'],
    ['ZELINO', 'Желино', 'Želino', 'Zhelinë'],
    ['ZELENIKOVO', 'Зелениково', 'Zelenikovo', 'Zelenikovë'],
    ['ZRNOVCI', 'Зрновци', 'Zrnovci', 'Zërnovc'],
    ['ILINDEN', 'Илинден', 'Ilinden', 'Ilinden'],
    ['JEGUNOVCE', 'Јегуновце', 'Jegunovce', 'Jegunoc'],
    ['KAVADARCI', 'Кавадарци', 'Kavadarci', 'Kavadar'],
    ['KARBINCI', 'Карбинци', 'Karbinci', 'Karbinc'],
    ['KARPOS', 'Карпош', 'Karpoš', 'Karposh'],
    ['KISELA_VODA', 'Кисела Вода', 'Kisela Voda', 'Kisela Vodë'],
    ['KICEVO', 'Кичево', 'Kičevo', 'Kërçovë'],
    ['KONCE', 'Конче', 'Konče', 'Konçe'],
    ['KOCANI', 'Кочани', 'Kočani', 'Koçan'],
    ['KRATOVO', 'Кратово', 'Kratovo', 'Kratovë'],
    ['KRIVA_PALANKA', 'Крива Паланка', 'Kriva Palanka', 'Kriva Pallankë'],
    ['KRIVOGASTANI', 'Кривогаштани', 'Krivogaštani', 'Krivogashtan'],
    ['KRUSEVO', 'Крушево', 'Kruševo', 'Krushevë'],
    ['KUMANOVO', 'Куманово', 'Kumanovo', 'Kumanovë'],
    ['LIPKOVO', 'Липково', 'Lipkovo', 'Likovë'],
    ['LOZOVO', 'Лозово', 'Lozovo', 'Llozovë'],
    ['MAVROVO_I_ROSTUSA', 'Маврово и Ростуша', 'Mavrovo and Rostuša', 'Mavrovë dhe Rostushë'],
    ['MAKEDONSKA_KAMENICA', 'Македонска Каменица', 'Makedonska Kamenica', 'Makedonska Kamenicë'],
    ['MAKEDONSKI_BROD', 'Македонски Брод', 'Makedonski Brod', 'Makedonski Brod'],
    ['MOGILA', 'Могила', 'Mogila', 'Mogillë'],
    ['NEGOTINO', 'Неготино', 'Negotino', 'Negotinë'],
    ['NOVACI', 'Новаци', 'Novaci', 'Novac'],
    ['NOVO_SELO', 'Ново Село', 'Novo Selo', 'Novo Sellë'],
    ['OHRID', 'Охрид', 'Ohrid', 'Ohër'],
    ['PETROVEC', 'Петровец', 'Petrovec', 'Petrovec'],
    ['PEHCEVO', 'Пехчево', 'Pehčevo', 'Pehçevë'],
    ['PLASNICA', 'Пласница', 'Plasnica', 'Plasnicë'],
    ['PRILEP', 'Прилеп', 'Prilep', 'Përlep'],
    ['PROBISTIP', 'Пробиштип', 'Probištip', 'Probishtip'],
    ['RADOVIS', 'Радовиш', 'Radoviš', 'Radovish'],
    ['RANKOVCE', 'Ранковце', 'Rankovce', 'Rankoc'],
    ['RESEN', 'Ресен', 'Resen', 'Resnjë'],
    ['ROSOMAN', 'Росоман', 'Rosoman', 'Rosoman'],
    ['SARAJ', 'Сарај', 'Saraj', 'Saraj'],
    ['SVETI_NIKOLE', 'Свети Николе', 'Sveti Nikole', 'Shën Nikollë'],
    ['SOPISTE', 'Сопиште', 'Sopište', 'Sopisht'],
    ['STARO_NAGORICANE', 'Старо Нагоричане', 'Staro Nagoričane', 'Nagoriçan i Vjetër'],
    ['STRUGA', 'Струга', 'Struga', 'Strugë'],
    ['STRUMICA', 'Струмица', 'Strumica', 'Strumicë'],
    ['STUDENICANI', 'Студеничани', 'Studeničani', 'Studeniçan'],
    ['TEARCE', 'Теарце', 'Tearce', 'Tearcë'],
    ['TETOVO', 'Тетово', 'Tetovo', 'Tetovë'],
    ['CENTAR', 'Центар', 'Centar', 'Qendër'],
    ['CENTAR_ZUPA', 'Центар Жупа', 'Centar Župa', 'Qendër Zhupë'],
    ['CAIR', 'Чаир', 'Čair', 'Çair'],
    ['CASKA', 'Чашка', 'Čaška', 'Çashkë'],
    ['CESINOVO_OBLESEVO', 'Чешиново-Облешево', 'Češinovo-Obleševo', 'Çeshinovë-Obleshevë'],
    ['CUCER_SANDEVO', 'Чучер-Сандево', 'Čučer-Sandevo', 'Çuçer-Sandevë'],
    ['STIP', 'Штип', 'Štip', 'Shtip'],
    ['SUTO_ORIZARI', 'Шуто Оризари', 'Šuto Orizari', 'Shuto Orizarë'],
];

// The ten municipalities that make up the City of Skopje
export const SKOPJE_CITY = [
    'AERODROM', 'BUTEL', 'CAIR', 'CENTAR', 'GAZI_BABA', 'GJORCE_PETROV', 'KARPOS', 'KISELA_VODA', 'SARAJ', 'SUTO_ORIZARI',
];

// Filter value meaning "any of the City of Skopje's municipalities"
export const SKOPJE_CITY_FILTER = 'SKOPJE';

const NAMES = new Map(MUNICIPALITIES.map(([code, mk, en, sq]) => [code, {mk, en, sq}]));

export function municipalityName(code, language) {
    return NAMES.get(code)?.[language] ?? code;
}

// [code, name] pairs for a dropdown, in the alphabetical order of the language
export function municipalityOptions(language) {
    return inOrder(MUNICIPALITIES, language);
}

// The lists are kept in Macedonian order; other languages are sorted by their own alphabet
function inOrder(places, language) {
    const index = {mk: 1, en: 2, sq: 3}[language] ?? 2;
    const options = places.map(place => [place[0], place[index]]);
    return language === 'mk' ? options : options.sort((a, b) => a[1].localeCompare(b[1], language));
}

// Where a seller is, roughly (City.java): the City of Skopje as one, plus every municipality outside it,
// in Macedonian alphabetical order like MUNICIPALITIES
const SKOPJE = ['SKOPJE', 'Скопје', 'Skopje', 'Shkup'];
export const CITIES = MUNICIPALITIES.filter(([code]) => !SKOPJE_CITY.includes(code)).flatMap(
    municipality => (municipality[0] === 'SOPISTE' ? [SKOPJE, municipality] : [municipality]));

const CITY_NAMES = new Map(CITIES.map(([code, mk, en, sq]) => [code, {mk, en, sq}]));

export function cityName(code, language) {
    return CITY_NAMES.get(code)?.[language] ?? code;
}

export function cityOptions(language) {
    return inOrder(CITIES, language);
}

// The search parameters the API should get: "City of Skopje" becomes its ten municipalities, and the tab's seed
// for the order of the priority listings is added
export function apiSearchParams(searchParams) {
    const params = new URLSearchParams(searchParams);
    params.set('seed', PRIORITY_SEED);
    if (params.get('municipality') === SKOPJE_CITY_FILTER) {
        params.delete('municipality');
        SKOPJE_CITY.forEach(code => params.append('municipality', code));
    }
    return params;
}
