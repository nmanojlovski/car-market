import {useLanguage} from '../i18n/LanguageContext.jsx';

// Flags are drawn rather than emoji, because Windows shows flag emoji as plain letters
function UkFlag() {
    return (
        <svg viewBox="0 0 60 30" aria-hidden="true">
            <clipPath id="uk-flag-frame"><path d="M0,0 v30 h60 v-30 z"/></clipPath>
            <clipPath id="uk-flag-diagonals"><path d="M30,15 h30 v15 z v15 h-30 z h-30 v-15 z v-15 h30 z"/></clipPath>
            <g clipPath="url(#uk-flag-frame)">
                <path d="M0,0 v30 h60 v-30 z" fill="#012169"/>
                <path d="M0,0 L60,30 M60,0 L0,30" stroke="#fff" strokeWidth="6"/>
                <path d="M0,0 L60,30 M60,0 L0,30" clipPath="url(#uk-flag-diagonals)" stroke="#C8102E" strokeWidth="4"/>
                <path d="M30,0 v30 M0,15 h60" stroke="#fff" strokeWidth="10"/>
                <path d="M30,0 v30 M0,15 h60" stroke="#C8102E" strokeWidth="6"/>
            </g>
        </svg>
    );
}

function MkFlag() {
    return (
        <svg viewBox="-140 -70 280 140" aria-hidden="true">
            <path fill="#d82126" d="M-140-70h280V70h-280z"/>
            <path fill="#f8e92e"
                  d="M-140 14v-28l280 28v-28zM-14-70h28L0-9zM14 70h-28L0 9zM-140-70h42L12.86 7.72zm0 140h42L12.86-7.72zM140-70H98L-12.86 7.72zm0 140H98L-12.86-7.72z"/>
            <circle r="25" fill="#f8e92e" stroke="#d82126" strokeWidth="5"/>
        </svg>
    );
}

// One half of the black double-headed eagle, drawn simply: at the size of the switch only its outline shows
function EagleHalf(props) {
    return (
        <g {...props}>
            <path d="M63,40 L66,40 L60,24 L56,26 Z"/>
            <circle cx="56" cy="22" r="5"/>
            <path d="M52,20 L45,23 L52,25 Z"/>
            <path d="M64,42 L30,24 L34,32 L25,34 L33,40 L27,45 L37,49 L31,55 L43,57 L64,60 Z"/>
            <path d="M70,38 L63,38 L62,66 L70,72 Z"/>
            <path d="M70,70 L62,66 L58,84 L64,80 L70,86 Z"/>
        </g>
    );
}

// For Albanian, which is also an official language in Macedonia
function AlFlag() {
    return (
        <svg viewBox="0 0 140 100" aria-hidden="true">
            <path fill="#e41e20" d="M0,0 h140 v100 h-140 z"/>
            <EagleHalf fill="#000"/>
            <EagleHalf fill="#000" transform="matrix(-1 0 0 1 140 0)"/>
        </svg>
    );
}

const LANGUAGES = [
    {code: 'en', name: 'English', short: 'EN', Flag: UkFlag},
    {code: 'mk', name: 'Македонски', short: 'МК', Flag: MkFlag},
    {code: 'sq', name: 'Shqip', short: 'SQ', Flag: AlFlag},
];

// The flags in the top bar; clicking one switches every text on the page to that language
export default function LanguageSwitch() {
    const {language, setLanguage, t} = useLanguage();

    return (
        <div className="lang-switch" role="group" aria-label={t('lang.label')}>
            {LANGUAGES.map(({code, name, short, Flag}) => (
                <button key={code} type="button" className={`flag ${code === language ? 'active' : ''}`}
                        title={name} aria-label={name} aria-pressed={code === language}
                        onClick={() => setLanguage(code)}>
                    <Flag/>
                    <span aria-hidden="true">{short}</span>
                </button>
            ))}
        </div>
    );
}
