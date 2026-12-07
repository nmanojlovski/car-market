// The Terms of Use and the Privacy Policy, in Macedonian, English and Albanian (see pages/LegalPage.jsx).
//
// ************************************************************************************************************
// ***  THESE ARE DRAFTS. NO LAWYER HAS READ THEM. THEY ARE NOT LEGAL ADVICE AND MUST NOT GO LIVE AS THEY ARE.  ***
// ***  Every piece of text between six asterisks (******) is something that is missing or must be checked:    ***
// ***  the owner's real details, the legal basis, the retention times, the court, the hosting company.        ***
// ***  The page shows these in a yellow box. Search this file for "******" to find them all.                  ***
// ***  When the final texts are approved: replace them here, remove the warning banner (LegalPage.jsx),       ***
// ***  change AccountServiceImpl.TERMS_VERSION, and take /terms and /privacy out of the noindex list           ***
// ***  (WebPageController) and out of robots.txt (SitemapController).                                         ***
// ************************************************************************************************************
//
// A section is {h: heading, p: [paragraphs], items: [bullet points]}; both p and items are optional.

const TODO_LAWYER_MK = '****** ДА СЕ ПРОВЕРИ ОД АДВОКАТ ******';
const TODO_LAWYER_EN = '****** TO BE CHECKED BY A LAWYER ******';
const TODO_LAWYER_SQ = '****** PËR T\'U KONTROLLUAR NGA NJË AVOKAT ******';

export const LEGAL = {
    mk: {
        terms: {
            title: 'Услови за користење',
            updated: 'Последна измена: ****** ДАТУМ ******',
            sections: [
                {
                    h: '1. Кои сме ние',
                    p: [
                        'Car Market („сајтот“) е огласник за половни автомобили во Македонија. Го води ****** ИМЕ НА ФИРМАТА ИЛИ ЛИЦЕТО КОЕ ГО ВОДИ САЈТОТ ******, со адреса ****** АДРЕСА ******, ЕМБС/ЕДБ ****** БРОЈ ******.',
                        'Контакт: ****** Е-ПОШТА ЗА КОНТАКТ ******.',
                    ],
                },
                {
                    h: '2. За што служи сајтот',
                    p: [
                        'Сајтот им овозможува на продавачите да објавуваат огласи за автомобили, а на купувачите да ги пребаруваат. Car Market е само огласник: не е страна во договорот за купопродажба, не ги проверува возилата и не гарантира за точноста на огласите, за цените или за сопственоста на возилата.',
                        'Купопродажбата ја договараат директно купувачот и продавачот, на своја одговорност. Препорачуваме возилото да се прегледа и документите да се проверат пред плаќање.',
                    ],
                },
                {
                    h: '3. Профил',
                    items: [
                        'Профил може да отвори лице постаро од 18 години. ' + TODO_LAWYER_MK,
                        'Податоците при регистрација мора да бидат точни. Е-поштата се потврдува со линк што важи 2 часа, во спротивно профилот се брише.',
                        'Лозинката ја чуваш во тајност и си одговорен за сè што се прави преку твојот профил.',
                        'Профилот можеш да го избришеш во секое време од „Поставки на профилот“. Со тоа се бришат и твојот профил на продавач и твоите огласи.',
                    ],
                },
                {
                    h: '4. Огласи',
                    items: [
                        'Огласот мора да биде вистинит и за возило што навистина го продаваш или имаш право да го продаваш.',
                        'Фотографиите ги качуваш само ако имаш право да ги користиш. Со објавувањето ни даваш дозвола да ги прикажуваме на сајтот.',
                        'Јавни се: името на продавачот, типот, градот, телефонот (ако го внесеш), пинот на мапата (ако го ставиш) и огласите.',
                        'Може да го отстраниме секој оглас или профил што ги крши овие услови, без претходно известување. ' + TODO_LAWYER_MK,
                    ],
                },
                {
                    h: '5. Што е забрането',
                    items: [
                        'Лажни, измамнички или повеќекратни огласи за истото возило.',
                        'Туѓи фотографии или лични податоци без дозвола.',
                        'Навредлива, незаконска или збунувачка содржина, и реклами што не се за возила.',
                        'Автоматско собирање на огласи и податоци од сајтот, и обиди за нарушување на неговата работа.',
                    ],
                },
                {
                    h: '6. Пријави и модерација',
                    p: ['Секој најавен корисник може да пријави оглас или продавач. Администраторите ги разгледуваат пријавите и можат да отстранат оглас или да блокираат профил. ****** ДА СЕ ОПИШЕ ПОСТАПКА ЗА ЖАЛБА НА ОДЛУКА ЗА БЛОКИРАЊЕ, АКО ПОСТОИ ******'],
                },
                {
                    h: '7. Одговорност',
                    p: ['Сајтот се нуди „каков што е“. Не одговараме за штета што произлегува од огласи, од зделки меѓу корисниците или од прекин на работата на сајтот, до степенот што го дозволува законот. ' + TODO_LAWYER_MK],
                },
                {
                    h: '8. Измени на условите',
                    p: ['Условите може да се менуваат. Датумот на последната измена е на врвот. При значајна промена ќе те известиме на сајтот или по е-пошта. ****** ДА СЕ ОДЛУЧИ КАКО ТОЧНО СЕ ИЗВЕСТУВА ******'],
                },
                {
                    h: '9. Применливо право и спорови',
                    p: ['Се применува правото на Република ****** ДРЖАВА ****** (Македонија). За споровите е надлежен ****** НАДЛЕЖЕН СУД ******. ' + TODO_LAWYER_MK],
                },
            ],
        },
        privacy: {
            title: 'Политика за приватност',
            updated: 'Последна измена: ****** ДАТУМ ******',
            sections: [
                {
                    h: '1. Кој ги обработува податоците',
                    p: ['Контролор на личните податоци е ****** ИМЕ НА ФИРМАТА ИЛИ ЛИЦЕТО ******, ****** АДРЕСА ******. Контакт за прашања за податоци: ****** Е-ПОШТА ******. ****** ДАЛИ Е ПОТРЕБНО ОДРЕДЕНО ЛИЦЕ ЗА ЗАШТИТА НА ЛИЧНИТЕ ПОДАТОЦИ? ПРОВЕРИ СО АДВОКАТ ******'],
                },
                {
                    h: '2. Кои податоци ги собираме',
                    items: [
                        'Сметка: корисничко име, е-пошта и лозинка. Лозинката се чува само како хеш, никогаш во читлива форма.',
                        'Профил на продавач (незадолжително): име, тип на продавач, телефон, град и пин на мапата.',
                        'Огласи: податоци за возилото, опис и фотографии.',
                        'Пријави што ги поднесуваш против огласи или продавачи.',
                        'Кога се согласи: датум и верзија на условите што си ги прифатил при регистрација.',
                        'Технички податоци: IP-адреса и запис на барања на серверот. ****** ДА СЕ ПОТВРДИ ШТО ТОЧНО СЕ ЧУВА ВО ЛОГОВИТЕ И КОЛКУ ДОЛГО ******',
                    ],
                },
                {
                    h: '3. Зошто ги користиме и врз која основа',
                    items: [
                        'За да имаш сметка и да објавуваш огласи (извршување на договорот за користење).',
                        'За да ти испратиме е-пошта за потврда и за нова лозинка (извршување на договорот).',
                        'За заштита од злоупотреби, измами и за модерација (легитимен интерес).',
                        'За чување на доказ дека си ги прифатил условите (легитимен интерес).',
                        '****** ПРАВНАТА ОСНОВА ЗА СЕКОЈА ЦЕЛ ДА ГО ПОТВРДИ АДВОКАТ ******',
                    ],
                },
                {
                    h: '4. Што е јавно',
                    p: ['Името на продавачот, типот, градот, телефонот, пинот на мапата и огласите ги гледа секој што ќе ја отвори страницата, дури и без регистрација. Пинот на мапата ставај го на деловниот простор, а не на домашна адреса. Е-поштата и лозинката никогаш не се јавни.'],
                },
                {
                    h: '5. Колку долго ги чуваме',
                    items: [
                        'Профил со непотврдена е-пошта се брише по 2 часа.',
                        'Линковите во е-пошта се бришат по 7 дена.',
                        'Записот за секоја најава се брише кога ќе се одјавиш, или кога ќе истече (30 дена со „Запомни ме“, 12 часа без него, од последното користење).',
                        'Сметката, профилот на продавач и огласите се бришат кога ќе го избришеш профилот. ****** ДАЛИ ПОДАТОЦИ СЕ ЧУВААТ ПОДОЛГО (РЕЗЕРВНИ КОПИИ, ЗАКОНСКИ РОКОВИ)? КОЛКУ? ******',
                        '****** РОК ЗА ЧУВАЊЕ НА ПРИЈАВИТЕ И НА ЛОГОВИТЕ ******',
                    ],
                },
                {
                    h: '6. Со кого ги споделуваме',
                    items: [
                        'Resend (испраќање на е-пошта): ја добива твојата е-пошта и текстот на пораката. ****** ПРОВЕРИ ДАЛИ РАБОТИ ВО ЕУ ИЛИ ВО САД И ДАЛИ ТРЕБА ДОГОВОР ЗА ОБРАБОТКА ******',
                        'OpenStreetMap (мапи и пребарување на локација): добива твоја IP-адреса кога се вчитува мапа или се бара место. Не им праќаме друг податок за тебе.',
                        'OpenAI (автоматска проверка на фотографии): ја добива секоја нова фотографија на автомобил и секое ново лого, за да провери дали има сексуална или насилна содржина. Не добива твое име ниту друг податок за тебе. ****** ПРОВЕРИ ДАЛИ ТРЕБА ДОГОВОР ЗА ОБРАБОТКА И ДОЗВОЛА ЗА ПРЕНОС НАДВОР ОД ЕУ (САД) ******',
                        '****** ИМЕ НА ХОСТИНГ ПРОВАЈДЕРОТ ГДЕ РАБОТИ САЈТОТ И ГДЕ СЕ ЧУВААТ ПОДАТОЦИТЕ ******',
                        'Државни органи, ако законот тоа го бара.',
                        'Не ги продаваме твоите податоци и не ги користиме за рекламирање. ****** ПОТВРДИ ДА ОДГОВАРА НА ВИСТИНАТА ******',
                    ],
                },
                {
                    h: '7. Колачиња и складирање во прелистувачот',
                    p: [
                        'Сајтот не користи колачиња за следење, реклами или аналитика. Користи само едно колаче, неопходно за најава, и складирање во прелистувачот за твоите избори:',
                    ],
                    items: [
                        'Колаче „car_market_login“: те држи најавен откако ќе се најавиш. Содржи случаен код, не твојата лозинка, и страницата не може да го прочита. Со „Запомни ме“ трае 30 дена од последната посета, без него до затворање на прелистувачот (најмногу 12 часа без користење). Се брише кога ќе се одјавиш.',
                        'Јазикот и темата (светла или темна) што си ги избрал, во складиштето на прелистувачот (localStorage).',
                        'Додека си најавен: твоето корисничко име и улога, за да се прикажат веднаш, во складиштето на прелистувачот. Лозинката не се чува во прелистувачот.',
                        'Бидејќи колачето за најава е неопходно за услугата што самиот ја бараш, за него не бараме посебна согласност. ****** ДА СЕ ПОТВРДИ ДЕКА НЕ Е ПОТРЕБЕН БАНЕР ЗА КОЛАЧИЊА ******',
                    ],
                },
                {
                    h: '8. Твои права',
                    items: [
                        'Да побараш увид во твоите податоци и копија од нив.',
                        'Да ги поправиш податоците (профилот и огласите ги менуваш сам во Поставки).',
                        'Да ги избришеш (профилот можеш да го избришеш сам во Поставки).',
                        'Да побараш ограничување на обработката или да приговориш.',
                        'Да побараш пренос на податоците.',
                        'Барањата ни ги праќаш на ****** Е-ПОШТА ****** и одговараме во рок од ****** РОК ******. Можеш да поднесеш и жалба до Агенцијата за заштита на личните податоци. ****** ПРОВЕРИ ТОЧНО ИМЕ И АДРЕСА НА АГЕНЦИЈАТА ******',
                    ],
                },
                {
                    h: '9. Безбедност',
                    p: ['Лозинките се чуваат како хеш, линковите за потврда и нова лозинка важат кратко и можат да се користат еднаш, а во базата се чува само нивниот хеш. ****** ПОТВРДИ ДАЛИ САЈТОТ РАБОТИ САМО ПРЕКУ HTTPS, И ОПИШИ ГИ ОСТАНАТИТЕ МЕРКИ (РЕЗЕРВНИ КОПИИ, ПРИСТАП) ******'],
                },
                {
                    h: '10. Деца',
                    p: ['Сајтот не е наменет за лица помлади од 18 години и свесно не собираме нивни податоци. ' + TODO_LAWYER_MK],
                },
                {
                    h: '11. Измени',
                    p: ['Политиката може да се менува. Датумот на последната измена е на врвот.'],
                },
            ],
        },
    },
    en: {
        terms: {
            title: 'Terms of Use',
            updated: 'Last updated: ****** DATE ******',
            sections: [
                {
                    h: '1. Who we are',
                    p: [
                        'Car Market (the "site") is a classifieds site for used cars in Macedonia. It is run by ****** NAME OF THE COMPANY OR PERSON RUNNING THE SITE ******, address ****** ADDRESS ******, company number ****** NUMBER ******.',
                        'Contact: ****** CONTACT EMAIL ******.',
                    ],
                },
                {
                    h: '2. What the site is for',
                    p: [
                        'The site lets sellers list cars and buyers search for them. Car Market is only a classifieds site: it is not a party to any sale, does not inspect cars, and does not guarantee that listings, prices or ownership are correct.',
                        'Buyer and seller agree the sale between themselves, at their own risk. We recommend inspecting the car and checking its papers before paying.',
                    ],
                },
                {
                    h: '3. Your account',
                    items: [
                        'You must be over 18 to open an account. ' + TODO_LAWYER_EN,
                        'The details you sign up with must be correct. Your email is confirmed with a link that works for 2 hours; otherwise the account is deleted.',
                        'Keep your password secret. You are responsible for everything done through your account.',
                        'You can delete your account at any time in "Profile settings". That also deletes your seller profile and your listings.',
                    ],
                },
                {
                    h: '4. Listings',
                    items: [
                        'A listing must be true, for a car you really are selling or have the right to sell.',
                        'Upload photos only if you have the right to use them. By publishing them you let us show them on the site.',
                        'These are public: the seller name, type, city, phone (if you enter it), the pin on the map (if you set one) and the listings.',
                        'We may remove any listing or profile that breaks these terms, without notice. ' + TODO_LAWYER_EN,
                    ],
                },
                {
                    h: '5. What is not allowed',
                    items: [
                        'False, misleading or repeated listings for the same car.',
                        'Other people\'s photos or personal details without permission.',
                        'Offensive, illegal or misleading content, and adverts that are not for cars.',
                        'Collecting listings or data from the site automatically, or trying to disturb how it works.',
                    ],
                },
                {
                    h: '6. Reports and moderation',
                    p: ['Any logged-in user can report a listing or a seller. Administrators review reports and may remove a listing or block an account. ****** DESCRIBE HOW TO APPEAL A BLOCK, IF THERE IS ONE ******'],
                },
                {
                    h: '7. Liability',
                    p: ['The site is offered "as it is". To the extent the law allows, we are not responsible for damage from listings, from deals between users, or from the site being unavailable. ' + TODO_LAWYER_EN],
                },
                {
                    h: '8. Changes to these terms',
                    p: ['These terms may change. The date of the last change is at the top. For a significant change we will tell you on the site or by email. ****** DECIDE EXACTLY HOW PEOPLE ARE TOLD ******'],
                },
                {
                    h: '9. Applicable law and disputes',
                    p: ['The law of ****** COUNTRY ****** (Macedonia) applies. Disputes go to ****** COMPETENT COURT ******. ' + TODO_LAWYER_EN],
                },
            ],
        },
        privacy: {
            title: 'Privacy Policy',
            updated: 'Last updated: ****** DATE ******',
            sections: [
                {
                    h: '1. Who handles your data',
                    p: ['The controller of your personal data is ****** NAME OF THE COMPANY OR PERSON ******, ****** ADDRESS ******. Contact for data questions: ****** EMAIL ******. ****** IS A DATA PROTECTION OFFICER REQUIRED? CHECK WITH A LAWYER ******'],
                },
                {
                    h: '2. What data we collect',
                    items: [
                        'Account: username, email and password. The password is kept only as a hash, never readable.',
                        'Seller profile (optional): name, seller type, phone, city and the pin on the map.',
                        'Listings: details of the car, description and photos.',
                        'Reports you make about listings or sellers.',
                        'When you agreed: the date and version of the terms you accepted when signing up.',
                        'Technical data: IP address and a log of requests to the server. ****** CONFIRM WHAT EXACTLY THE LOGS KEEP AND FOR HOW LONG ******',
                    ],
                },
                {
                    h: '3. Why we use it, and on what basis',
                    items: [
                        'So you can have an account and list cars (carrying out the agreement to use the site).',
                        'To email you the confirmation and new-password links (carrying out the agreement).',
                        'To protect against abuse and fraud, and for moderation (legitimate interest).',
                        'To keep proof that you accepted the terms (legitimate interest).',
                        '****** A LAWYER MUST CONFIRM THE LEGAL BASIS FOR EACH PURPOSE ******',
                    ],
                },
                {
                    h: '4. What is public',
                    p: ['The seller name, type, city, phone, the pin on the map and the listings are seen by anyone who opens the page, without an account. Put the pin on your business premises, not on a home address. Your email and password are never public.'],
                },
                {
                    h: '5. How long we keep it',
                    items: [
                        'An account whose email is not confirmed is deleted after 2 hours.',
                        'Email links are deleted after 7 days.',
                        'The record of each login is deleted when you log out, or when it expires (30 days with "Remember me", 12 hours without, from its last use).',
                        'The account, seller profile and listings are deleted when you delete your account. ****** IS ANYTHING KEPT LONGER (BACKUPS, LEGAL DEADLINES)? HOW LONG? ******',
                        '****** HOW LONG REPORTS AND LOGS ARE KEPT ******',
                    ],
                },
                {
                    h: '6. Who we share it with',
                    items: [
                        'Resend (sending email): gets your email address and the text of the message. ****** CHECK WHETHER IT OPERATES IN THE EU OR THE US AND WHETHER A PROCESSING AGREEMENT IS NEEDED ******',
                        'OpenStreetMap (maps and place search): gets your IP address when a map loads or a place is searched. We send them nothing else about you.',
                        'OpenAI (automatic photo check): gets every new car photo and every new logo, to check for sexual or violent content. It gets neither your name nor anything else about you. ****** CHECK WHETHER A PROCESSING AGREEMENT AND A TRANSFER OUTSIDE THE EU (US) NEED TO BE COVERED ******',
                        '****** NAME OF THE HOSTING COMPANY WHERE THE SITE RUNS AND THE DATA IS KEPT ******',
                        'Public authorities, where the law requires it.',
                        'We do not sell your data and do not use it for advertising. ****** CONFIRM THIS IS TRUE ******',
                    ],
                },
                {
                    h: '7. Cookies and browser storage',
                    p: [
                        'The site uses no cookies for tracking, advertising or analytics. It uses one cookie, needed to log in, and browser storage for your choices:',
                    ],
                    items: [
                        'The "car_market_login" cookie: keeps you logged in after you log in. It holds a random code, not your password, and the page itself can\'t read it. With "Remember me" it lasts 30 days from your last visit, otherwise until you close the browser (at most 12 hours without use). It is removed when you log out.',
                        'The language and theme (light or dark) you chose, in the browser\'s storage (localStorage).',
                        'While you are logged in: your username and role, so they show at once, in the browser\'s storage. Your password is not kept in the browser.',
                        'Because the login cookie is needed for the service you ask for, we don\'t ask for separate consent to it. ****** CONFIRM THAT NO COOKIE BANNER IS NEEDED ******',
                    ],
                },
                {
                    h: '8. Your rights',
                    items: [
                        'To ask to see your data and get a copy.',
                        'To correct it (you can edit your profile and listings in Settings yourself).',
                        'To delete it (you can delete your account in Settings yourself).',
                        'To ask us to limit how we use it, or to object.',
                        'To ask for your data to be moved.',
                        'Send requests to ****** EMAIL ******; we answer within ****** DEADLINE ******. You can also complain to the Personal Data Protection Agency. ****** CHECK THE AGENCY\'S EXACT NAME AND ADDRESS ******',
                    ],
                },
                {
                    h: '9. Security',
                    p: ['Passwords are kept as hashes; confirmation and new-password links work briefly and only once, and only their hash is stored. ****** CONFIRM THE SITE RUNS ONLY OVER HTTPS, AND DESCRIBE THE OTHER MEASURES (BACKUPS, ACCESS) ******'],
                },
                {
                    h: '10. Children',
                    p: ['The site is not meant for people under 18 and we do not knowingly collect their data. ' + TODO_LAWYER_EN],
                },
                {
                    h: '11. Changes',
                    p: ['This policy may change. The date of the last change is at the top.'],
                },
            ],
        },
    },
    sq: {
        terms: {
            title: 'Kushtet e përdorimit',
            updated: 'Ndryshimi i fundit: ****** DATA ******',
            sections: [
                {
                    h: '1. Kush jemi ne',
                    p: [
                        'Car Market („faqja“) është faqe shpalljesh për vetura të përdorura në Maqedoni. E drejton ****** EMRI I KOMPANISË OSE I PERSONIT QË E DREJTON FAQEN ******, me adresë ****** ADRESA ******, numri amë/numri tatimor (EMBS/EDB) ****** NUMRI ******.',
                        'Kontakti: ****** EMAIL-I PËR KONTAKT ******.',
                    ],
                },
                {
                    h: '2. Për çfarë shërben faqja',
                    p: [
                        'Faqja u mundëson shitësve të publikojnë shpallje për vetura dhe blerësve t\'i kërkojnë ato. Car Market është vetëm faqe shpalljesh: nuk është palë në asnjë shitje, nuk i kontrollon veturat dhe nuk garanton që shpalljet, çmimet ose pronësia e veturave janë të sakta.',
                        'Blerësi dhe shitësi e marrin vesh shitjen drejtpërdrejt mes vete, me rrezikun e tyre. Rekomandojmë që vetura të kontrollohet dhe dokumentet e saj të verifikohen para pagesës.',
                    ],
                },
                {
                    h: '3. Llogaria jote',
                    items: [
                        'Për të hapur llogari duhet të jesh mbi 18 vjeç. ' + TODO_LAWYER_SQ,
                        'Të dhënat me të cilat regjistrohesh duhet të jenë të sakta. Email-i yt konfirmohet me një link që vlen 2 orë; përndryshe llogaria fshihet.',
                        'Mbaje fjalëkalimin të fshehtë. Je përgjegjës për gjithçka që bëhet përmes llogarisë sate.',
                        'Llogarinë mund ta fshish në çdo kohë te „Cilësimet e profilit“. Me këtë fshihen edhe profili yt i shitësit dhe shpalljet e tua.',
                    ],
                },
                {
                    h: '4. Shpalljet',
                    items: [
                        'Shpallja duhet të jetë e vërtetë dhe për një veturë që vërtet e shet ose ke të drejtë ta shesësh.',
                        'Ngarko fotografi vetëm nëse ke të drejtë t\'i përdorësh. Duke i publikuar, na lejon t\'i shfaqim në faqe.',
                        'Këto janë publike: emri i shitësit, lloji, qyteti, telefoni (nëse e vendos), pini në hartë (nëse e vendos) dhe shpalljet.',
                        'Mund ta heqim çdo shpallje ose profil që i shkel këto kushte, pa njoftim paraprak. ' + TODO_LAWYER_SQ,
                    ],
                },
                {
                    h: '5. Çfarë nuk lejohet',
                    items: [
                        'Shpallje të rreme, mashtruese ose të përsëritura për të njëjtën veturë.',
                        'Fotografi ose të dhëna personale të të tjerëve pa leje.',
                        'Përmbajtje fyese, e paligjshme ose çorientuese, dhe reklama që nuk janë për vetura.',
                        'Mbledhja automatike e shpalljeve ose e të dhënave nga faqja, dhe përpjekjet për të prishur funksionimin e saj.',
                    ],
                },
                {
                    h: '6. Raportimet dhe moderimi',
                    p: ['Çdo përdorues i kyçur mund të raportojë një shpallje ose një shitës. Administratorët i shqyrtojnë raportimet dhe mund të heqin një shpallje ose të bllokojnë një llogari. ****** PËRSHKRUAJ PROCEDURËN E ANKESËS NDAJ BLLOKIMIT, NËSE EKZISTON ******'],
                },
                {
                    h: '7. Përgjegjësia',
                    p: ['Faqja ofrohet „ashtu siç është“. Në masën që e lejon ligji, nuk jemi përgjegjës për dëmet që rrjedhin nga shpalljet, nga marrëveshjet mes përdoruesve ose nga ndërprerja e funksionimit të faqes. ' + TODO_LAWYER_SQ],
                },
                {
                    h: '8. Ndryshimet e kushteve',
                    p: ['Këto kushte mund të ndryshojnë. Data e ndryshimit të fundit është në krye. Për një ndryshim të rëndësishëm do të të njoftojmë në faqe ose me email. ****** VENDOS SAKTËSISHT SI NJOFTOHEN PËRDORUESIT ******'],
                },
                {
                    h: '9. E drejta e zbatueshme dhe mosmarrëveshjet',
                    p: ['Zbatohet e drejta e ****** SHTETI ****** (Maqedonia). Për mosmarrëveshjet është kompetente ****** GJYKATA KOMPETENTE ******. ' + TODO_LAWYER_SQ],
                },
            ],
        },
        privacy: {
            title: 'Politika e privatësisë',
            updated: 'Ndryshimi i fundit: ****** DATA ******',
            sections: [
                {
                    h: '1. Kush i përpunon të dhënat',
                    p: ['Kontrollues i të dhënave të tua personale është ****** EMRI I KOMPANISË OSE I PERSONIT ******, ****** ADRESA ******. Kontakti për pyetje rreth të dhënave: ****** EMAIL-I ******. ****** A NEVOJITET OFICER PËR MBROJTJEN E TË DHËNAVE PERSONALE? KONTROLLO ME AVOKAT ******'],
                },
                {
                    h: '2. Çfarë të dhënash mbledhim',
                    items: [
                        'Llogaria: emri i përdoruesit, email-i dhe fjalëkalimi. Fjalëkalimi ruhet vetëm si hash, asnjëherë në formë të lexueshme.',
                        'Profili i shitësit (jo i detyrueshëm): emri, lloji i shitësit, telefoni, qyteti dhe pini në hartë.',
                        'Shpalljet: të dhënat e veturës, përshkrimi dhe fotografitë.',
                        'Raportimet që bën kundër shpalljeve ose shitësve.',
                        'Kur ke dhënë pëlqimin: data dhe versioni i kushteve që i ke pranuar gjatë regjistrimit.',
                        'Të dhëna teknike: adresa IP dhe regjistri i kërkesave drejt serverit. ****** KONFIRMO ÇFARË SAKTËSISHT RUHET NË REGJISTRAT (LOGS) DHE PËR SA KOHË ******',
                    ],
                },
                {
                    h: '3. Pse i përdorim dhe mbi çfarë baze',
                    items: [
                        'Që të kesh llogari dhe të publikosh shpallje (zbatimi i kontratës për përdorimin e faqes).',
                        'Për të të dërguar me email linqet për konfirmim dhe për fjalëkalim të ri (zbatimi i kontratës).',
                        'Për mbrojtje nga keqpërdorimet dhe mashtrimet, si dhe për moderim (interes legjitim).',
                        'Për të ruajtur dëshmi që i ke pranuar kushtet (interes legjitim).',
                        '****** BAZËN LIGJORE PËR ÇDO QËLLIM DUHET TA KONFIRMOJË NJË AVOKAT ******',
                    ],
                },
                {
                    h: '4. Çfarë është publike',
                    p: ['Emrin e shitësit, llojin, qytetin, telefonin, pinin në hartë dhe shpalljet i sheh kushdo që e hap faqen, edhe pa llogari. Pinin në hartë vendose te ambientet e biznesit, jo te adresa e shtëpisë. Email-i dhe fjalëkalimi yt nuk janë kurrë publike.'],
                },
                {
                    h: '5. Sa kohë i ruajmë',
                    items: [
                        'Llogaria me email të pakonfirmuar fshihet pas 2 orësh.',
                        'Linqet në email fshihen pas 7 ditësh.',
                        'Regjistrimi i çdo kyçjeje fshihet kur çkyçesh, ose kur skadon (30 ditë me „Më mbaj mend“, 12 orë pa të, nga përdorimi i fundit).',
                        'Llogaria, profili i shitësit dhe shpalljet fshihen kur e fshin llogarinë. ****** A RUHET DIÇKA MË GJATË (KOPJE REZERVË, AFATE LIGJORE)? SA GJATË? ******',
                        '****** SA KOHË RUHEN RAPORTIMET DHE REGJISTRAT (LOGS) ******',
                    ],
                },
                {
                    h: '6. Me kë i ndajmë',
                    items: [
                        'Resend (dërgimi i email-ave): merr adresën tënde të email-it dhe tekstin e mesazhit. ****** KONTROLLO NËSE VEPRON NË BE APO NË SHBA DHE NËSE NEVOJITET MARRËVESHJE PËR PËRPUNIMIN E TË DHËNAVE ******',
                        'OpenStreetMap (hartat dhe kërkimi i vendeve): merr adresën tënde IP kur ngarkohet një hartë ose kërkohet një vend. Nuk u dërgojmë asnjë të dhënë tjetër për ty.',
                        'OpenAI (kontrolli automatik i fotove): merr çdo foto të re të veturës dhe çdo logo të ri, për të kontrolluar nëse ka përmbajtje seksuale ose të dhunshme. Nuk merr as emrin tënd, as ndonjë të dhënë tjetër për ty. ****** KONTROLLO NËSE NEVOJITET MARRËVESHJE PËR PËRPUNIMIN E TË DHËNAVE DHE BAZË PËR TRANSFERIN JASHTË BE-SË (SHBA) ******',
                        '****** EMRI I KOMPANISË SË HOSTIMIT KU PUNON FAQJA DHE KU RUHEN TË DHËNAT ******',
                        'Organet shtetërore, kur këtë e kërkon ligji.',
                        'Nuk i shesim të dhënat e tua dhe nuk i përdorim për reklamim. ****** KONFIRMO QË KJO ËSHTË E VËRTETË ******',
                    ],
                },
                {
                    h: '7. Cookies dhe ruajtja në shfletues',
                    p: [
                        'Faqja nuk përdor cookies për gjurmim, reklama ose analitikë. Përdor vetëm një cookie, të nevojshëm për kyçje, dhe ruajtjen në shfletues për zgjedhjet e tua:',
                    ],
                    items: [
                        'Cookie-i „car_market_login“: të mban të kyçur pasi të kyçesh. Përmban një kod të rastësishëm, jo fjalëkalimin tënd, dhe vetë faqja nuk mund ta lexojë. Me „Më mbaj mend“ zgjat 30 ditë nga vizita e fundit, pa të derisa ta mbyllësh shfletuesin (më së shumti 12 orë pa përdorim). Fshihet kur çkyçesh.',
                        'Gjuha dhe tema (e çelët ose e errët) që ke zgjedhur, në ruajtjen e shfletuesit (localStorage).',
                        'Ndërsa je i kyçur: emri i përdoruesit dhe roli yt, që të shfaqen menjëherë, në ruajtjen e shfletuesit. Fjalëkalimi nuk ruhet në shfletues.',
                        'Meqë cookie-i i kyçjes është i nevojshëm për shërbimin që e kërkon vetë, për të nuk kërkojmë pëlqim të veçantë. ****** TË KONFIRMOHET QË NUK NEVOJITET BANER PËR COOKIES ******',
                    ],
                },
                {
                    h: '8. Të drejtat e tua',
                    items: [
                        'Të kërkosh qasje në të dhënat e tua dhe një kopje të tyre.',
                        'T\'i korrigjosh (profilin dhe shpalljet mund t\'i ndryshosh vetë te Cilësimet).',
                        'T\'i fshish (llogarinë mund ta fshish vetë te Cilësimet).',
                        'Të kërkosh kufizimin e përpunimit ose të paraqesësh kundërshtim.',
                        'Të kërkosh bartjen e të dhënave të tua.',
                        'Kërkesat na i dërgon në ****** EMAIL-I ****** dhe përgjigjemi brenda ****** AFATI ******. Mund të paraqesësh edhe ankesë në Agjencinë për Mbrojtjen e të Dhënave Personale. ****** KONTROLLO EMRIN E SAKTË DHE ADRESËN E AGJENCISË ******',
                    ],
                },
                {
                    h: '9. Siguria',
                    p: ['Fjalëkalimet ruhen si hash; linqet për konfirmim dhe për fjalëkalim të ri vlejnë për pak kohë dhe vetëm një herë, dhe në bazën e të dhënave ruhet vetëm hash-i i tyre. ****** KONFIRMO QË FAQJA PUNON VETËM PËRMES HTTPS DHE PËRSHKRUAJ MASAT E TJERA (KOPJE REZERVË, QASJE) ******'],
                },
                {
                    h: '10. Fëmijët',
                    p: ['Faqja nuk është e destinuar për persona nën 18 vjeç dhe nuk mbledhim me vetëdije të dhënat e tyre. ' + TODO_LAWYER_SQ],
                },
                {
                    h: '11. Ndryshimet',
                    p: ['Kjo politikë mund të ndryshojë. Data e ndryshimit të fundit është në krye.'],
                },
            ],
        },
    },
};
