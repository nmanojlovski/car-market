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

const LANGUAGES = [
    {code: 'en', name: 'English', short: 'EN', Flag: UkFlag},
    {code: 'mk', name: 'Македонски', short: 'МК', Flag: MkFlag},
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
