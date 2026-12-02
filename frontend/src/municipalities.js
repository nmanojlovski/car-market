// The 80 municipalities of North Macedonia: [code used by the API, Macedonian name, English name].
// Listed in Macedonian alphabetical order (А Б В Г Д Ѓ Е Ж З Ѕ И Ј К Л Љ М Н Њ О П Р С Т Ќ У Ф Х Ц Ч Џ Ш).
export const MUNICIPALITIES = [
    ['AERODROM', 'Аеродром', 'Aerodrom'],
    ['ARACINOVO', 'Арачиново', 'Aračinovo'],
    ['BEROVO', 'Берово', 'Berovo'],
    ['BITOLA', 'Битола', 'Bitola'],
    ['BOGDANCI', 'Богданци', 'Bogdanci'],
    ['BOGOVINJE', 'Боговиње', 'Bogovinje'],
    ['BOSILOVO', 'Босилово', 'Bosilovo'],
    ['BRVENICA', 'Брвеница', 'Brvenica'],
    ['BUTEL', 'Бутел', 'Butel'],
    ['VALANDOVO', 'Валандово', 'Valandovo'],
    ['VASILEVO', 'Василево', 'Vasilevo'],
    ['VEVCANI', 'Вевчани', 'Vevčani'],
    ['VELES', 'Велес', 'Veles'],
    ['VINICA', 'Виница', 'Vinica'],
    ['VRAPCISTE', 'Врапчиште', 'Vrapčište'],
    ['GAZI_BABA', 'Гази Баба', 'Gazi Baba'],
    ['GEVGELIJA', 'Гевгелија', 'Gevgelija'],
    ['GOSTIVAR', 'Гостивар', 'Gostivar'],
    ['GRADSKO', 'Градско', 'Gradsko'],
    ['DEBAR', 'Дебар', 'Debar'],
    ['DEBARCA', 'Дебарца', 'Debarca'],
    ['DELCEVO', 'Делчево', 'Delčevo'],
    ['DEMIR_KAPIJA', 'Демир Капија', 'Demir Kapija'],
    ['DEMIR_HISAR', 'Демир Хисар', 'Demir Hisar'],
    ['DOJRAN', 'Дојран', 'Dojran'],
    ['DOLNENI', 'Долнени', 'Dolneni'],
    ['GJORCE_PETROV', 'Ѓорче Петров', 'Gjorče Petrov'],
    ['ZELINO', 'Желино', 'Želino'],
    ['ZELENIKOVO', 'Зелениково', 'Zelenikovo'],
    ['ZRNOVCI', 'Зрновци', 'Zrnovci'],
    ['ILINDEN', 'Илинден', 'Ilinden'],
    ['JEGUNOVCE', 'Јегуновце', 'Jegunovce'],
    ['KAVADARCI', 'Кавадарци', 'Kavadarci'],
    ['KARBINCI', 'Карбинци', 'Karbinci'],
    ['KARPOS', 'Карпош', 'Karpoš'],
    ['KISELA_VODA', 'Кисела Вода', 'Kisela Voda'],
    ['KICEVO', 'Кичево', 'Kičevo'],
    ['KONCE', 'Конче', 'Konče'],
    ['KOCANI', 'Кочани', 'Kočani'],
    ['KRATOVO', 'Кратово', 'Kratovo'],
    ['KRIVA_PALANKA', 'Крива Паланка', 'Kriva Palanka'],
    ['KRIVOGASTANI', 'Кривогаштани', 'Krivogaštani'],
    ['KRUSEVO', 'Крушево', 'Kruševo'],
    ['KUMANOVO', 'Куманово', 'Kumanovo'],
    ['LIPKOVO', 'Липково', 'Lipkovo'],
    ['LOZOVO', 'Лозово', 'Lozovo'],
    ['MAVROVO_I_ROSTUSA', 'Маврово и Ростуша', 'Mavrovo and Rostuša'],
    ['MAKEDONSKA_KAMENICA', 'Македонска Каменица', 'Makedonska Kamenica'],
    ['MAKEDONSKI_BROD', 'Македонски Брод', 'Makedonski Brod'],
    ['MOGILA', 'Могила', 'Mogila'],
    ['NEGOTINO', 'Неготино', 'Negotino'],
    ['NOVACI', 'Новаци', 'Novaci'],
    ['NOVO_SELO', 'Ново Село', 'Novo Selo'],
    ['OHRID', 'Охрид', 'Ohrid'],
    ['PETROVEC', 'Петровец', 'Petrovec'],
    ['PEHCEVO', 'Пехчево', 'Pehčevo'],
    ['PLASNICA', 'Пласница', 'Plasnica'],
    ['PRILEP', 'Прилеп', 'Prilep'],
    ['PROBISTIP', 'Пробиштип', 'Probištip'],
    ['RADOVIS', 'Радовиш', 'Radoviš'],
    ['RANKOVCE', 'Ранковце', 'Rankovce'],
    ['RESEN', 'Ресен', 'Resen'],
    ['ROSOMAN', 'Росоман', 'Rosoman'],
    ['SARAJ', 'Сарај', 'Saraj'],
    ['SVETI_NIKOLE', 'Свети Николе', 'Sveti Nikole'],
    ['SOPISTE', 'Сопиште', 'Sopište'],
    ['STARO_NAGORICANE', 'Старо Нагоричане', 'Staro Nagoričane'],
    ['STRUGA', 'Струга', 'Struga'],
    ['STRUMICA', 'Струмица', 'Strumica'],
    ['STUDENICANI', 'Студеничани', 'Studeničani'],
    ['TEARCE', 'Теарце', 'Tearce'],
    ['TETOVO', 'Тетово', 'Tetovo'],
    ['CENTAR', 'Центар', 'Centar'],
    ['CENTAR_ZUPA', 'Центар Жупа', 'Centar Župa'],
    ['CAIR', 'Чаир', 'Čair'],
    ['CASKA', 'Чашка', 'Čaška'],
    ['CESINOVO_OBLESEVO', 'Чешиново-Облешево', 'Češinovo-Obleševo'],
    ['CUCER_SANDEVO', 'Чучер-Сандево', 'Čučer-Sandevo'],
    ['STIP', 'Штип', 'Štip'],
    ['SUTO_ORIZARI', 'Шуто Оризари', 'Šuto Orizari'],
];

// The ten municipalities that make up the City of Skopje
export const SKOPJE_CITY = [
    'AERODROM', 'BUTEL', 'CAIR', 'CENTAR', 'GAZI_BABA', 'GJORCE_PETROV', 'KARPOS', 'KISELA_VODA', 'SARAJ', 'SUTO_ORIZARI',
];

// Filter value meaning "any of the City of Skopje's municipalities"
export const SKOPJE_CITY_FILTER = 'SKOPJE';

const NAMES = new Map(MUNICIPALITIES.map(([code, mk, en]) => [code, {mk, en}]));

export function municipalityName(code, language) {
    return NAMES.get(code)?.[language] ?? code;
}

// [code, name] pairs for a dropdown, in the alphabetical order of the language
export function municipalityOptions(language) {
    const options = MUNICIPALITIES.map(([code, mk, en]) => [code, language === 'mk' ? mk : en]);
    return language === 'mk' ? options : options.sort((a, b) => a[1].localeCompare(b[1], 'en'));
}

// Where a seller is, roughly (City.java): the City of Skopje as one, plus every municipality outside it,
// in Macedonian alphabetical order like MUNICIPALITIES
const SKOPJE = ['SKOPJE', 'Скопје', 'Skopje'];
export const CITIES = MUNICIPALITIES.filter(([code]) => !SKOPJE_CITY.includes(code)).flatMap(
    municipality => (municipality[0] === 'SOPISTE' ? [SKOPJE, municipality] : [municipality]));

const CITY_NAMES = new Map(CITIES.map(([code, mk, en]) => [code, {mk, en}]));

export function cityName(code, language) {
    return CITY_NAMES.get(code)?.[language] ?? code;
}

export function cityOptions(language) {
    const options = CITIES.map(([code, mk, en]) => [code, language === 'mk' ? mk : en]);
    return language === 'mk' ? options : options.sort((a, b) => a[1].localeCompare(b[1], 'en'));
}

// The search parameters the API should get: "City of Skopje" becomes its ten municipalities
export function apiSearchParams(searchParams) {
    const params = new URLSearchParams(searchParams);
    if (params.get('municipality') === SKOPJE_CITY_FILTER) {
        params.delete('municipality');
        SKOPJE_CITY.forEach(code => params.append('municipality', code));
    }
    return params;
}
