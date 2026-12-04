import {useEffect, useState} from 'react';
import {useLanguage} from '../i18n/LanguageContext.jsx';

// Also read by a small script in index.html, which applies the saved theme before the page first paints
const THEME_KEY = 'car-market-theme';
const THEME_COLORS = {dark: '#08080a', light: '#ffffff'};

// Light (white and orange) unless dark (black, orange and red) was chosen before
function savedTheme() {
    try {
        return localStorage.getItem(THEME_KEY) === 'dark' ? 'dark' : 'light';
    } catch {
        return 'light';
    }
}

function MoonIcon() {
    return (
        <svg viewBox="0 0 24 24" width="17" height="17" aria-hidden="true" fill="none" stroke="currentColor"
             strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5z"/>
        </svg>
    );
}

function SunIcon() {
    return (
        <svg viewBox="0 0 24 24" width="17" height="17" aria-hidden="true" fill="none" stroke="currentColor"
             strokeWidth="2" strokeLinecap="round">
            <circle cx="12" cy="12" r="4"/>
            <path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/>
        </svg>
    );
}

const THEMES = [
    {value: 'dark', label: 'theme.dark', Icon: MoonIcon},
    {value: 'light', label: 'theme.light', Icon: SunIcon},
];

// Moon and sun in the top bar, next to the flags. The styles switch on <html data-theme="...">.
export default function ThemeSwitch() {
    const {t} = useLanguage();
    const [theme, setTheme] = useState(savedTheme);

    useEffect(() => {
        document.documentElement.dataset.theme = theme;
        document.querySelector('meta[name="theme-color"]')?.setAttribute('content', THEME_COLORS[theme]);
        try {
            localStorage.setItem(THEME_KEY, theme);
        } catch {
            // Without storage the choice lasts until the page is closed
        }
    }, [theme]);

    return (
        <div className="theme-switch" role="group" aria-label={t('theme.label')}>
            {THEMES.map(({value, label, Icon}) => (
                <button key={value} type="button" className={`theme-option ${value === theme ? 'active' : ''}`}
                        title={t(label)} aria-label={t(label)} aria-pressed={value === theme}
                        onClick={() => setTheme(value)}>
                    <Icon/>
                </button>
            ))}
        </div>
    );
}
