import {createContext, useCallback, useContext, useEffect, useMemo, useState} from 'react';
import {ApiError, isBlockedError, setRequestLanguage} from '../api.js';
import {MKD_PER_EUR} from '../constants.js';
import {cityName, cityOptions, municipalityName, municipalityOptions} from '../municipalities.js';
import {
    COLOR_NAMES, MK_API_MESSAGES, MK_VALIDATION_MESSAGES, SQ_API_MESSAGES, SQ_VALIDATION_MESSAGES, TRANSLATIONS,
} from './translations.js';

const LANGUAGE_KEY = 'car-market-language';
const LanguageContext = createContext(null);

// The saved choice, otherwise Macedonian, whatever language the browser is set to
function initialLanguage() {
    try {
        const saved = localStorage.getItem(LANGUAGE_KEY);
        if (saved && TRANSLATIONS[saved]) {
            return saved;
        }
    } catch {
        // Storage can be unavailable; fall through to Macedonian
    }
    return 'mk';
}

// The denar's short name in each language that writes prices the Macedonian way
const DENARS = {mk: 'ден.', sq: 'den.'};

// "€16,800" in English, "16.800 €" or "1.030.000 ден." in Macedonian, "1.030.000 den." in Albanian (as it is
// written in Macedonia). Cents only show when there are any. Formatted by hand because not every browser ships
// Macedonian or Albanian number formats (some fall back to English without saying so).
function formatPrice(language, price, currency = 'EUR') {
    const amount = Number(price);
    const digits = Number.isInteger(amount) ? 0 : 2;
    if (DENARS[language]) {
        const [whole, cents] = amount.toFixed(digits).split('.');
        const number = whole.replace(/\B(?=(\d{3})+(?!\d))/g, '.') + (cents ? `,${cents}` : '');
        return `${number} ${currency === 'MKD' ? DENARS[language] : '€'}`;
    }
    return new Intl.NumberFormat('en-GB', {
        style: 'currency', currency, minimumFractionDigits: digits, maximumFractionDigits: digits,
    }).format(amount);
}

// About the same price in the other currency, in whole euros or denars: "≈ 553.500 ден." for 9.000 €
function formatConvertedPrice(language, price, currency = 'EUR') {
    const toDenars = currency !== 'MKD';
    const amount = Math.round(toDenars ? Number(price) * MKD_PER_EUR : Number(price) / MKD_PER_EUR);
    return `≈ ${formatPrice(language, amount, toDenars ? 'MKD' : 'EUR')}`;
}

// "125,000" in English, "125.000" in Macedonian and Albanian
function formatNumber(language, value) {
    if (language !== 'en') {
        return String(Math.round(value)).replace(/\B(?=(\d{3})+(?!\d))/g, '.');
    }
    return new Intl.NumberFormat('en-GB').format(value);
}

// "30.11.2026" in Macedonian and Albanian, "30/11/2026" in English
function formatDate(language, value) {
    const date = new Date(value);
    if (language !== 'en') {
        const pad = number => String(number).padStart(2, '0');
        return `${pad(date.getDate())}.${pad(date.getMonth() + 1)}.${date.getFullYear()}`;
    }
    return date.toLocaleDateString('en-GB');
}

// The API answers in English; in Macedonian and Albanian, known messages are swapped for their translation
const API_MESSAGES = {mk: MK_API_MESSAGES, sq: SQ_API_MESSAGES};
const VALIDATION_MESSAGES = {mk: MK_VALIDATION_MESSAGES, sq: SQ_VALIDATION_MESSAGES};

function translateWith(language, messages, message) {
    const patterns = messages[language];
    if (!patterns || !message) {
        return message;
    }
    const match = patterns.find(([pattern]) => pattern.test(message));
    return match ? message.replace(match[0], match[1]) : message;
}

export function LanguageProvider({children}) {
    const [language, setLanguageState] = useState(() => {
        const language = initialLanguage();
        setRequestLanguage(language);
        return language;
    });

    useEffect(() => {
        document.documentElement.lang = language;
    }, [language]);

    const setLanguage = useCallback(code => {
        setRequestLanguage(code);
        setLanguageState(code);
        try {
            localStorage.setItem(LANGUAGE_KEY, code);
        } catch {
            // Not saved; the choice lasts until the page reloads
        }
    }, []);

    const value = useMemo(() => {
        // The text for key in the current language (English if it has no translation), with {placeholders} filled in
        const t = (key, values = {}) => {
            const text = TRANSLATIONS[language][key] ?? TRANSLATIONS.en[key] ?? key;
            if (typeof text === 'function') {
                return text(values);
            }
            return text.replace(/\{(\w+)\}/g, (match, name) => values[name] ?? '');
        };

        // A readable message for anything thrown while talking to the API
        const describeError = error => {
            if (error instanceof TypeError) {
                return t('error.network');
            }
            if (!(error instanceof ApiError)) {
                return error.message;
            }
            const {status, body} = error;
            if (body && Array.isArray(body.errors) && body.errors.length) {
                return body.errors.map(fieldError => {
                    const key = `field.${fieldError.field}`;
                    const label = fieldError.field && key in TRANSLATIONS.en ? t(key) : fieldError.field;
                    const message = translateWith(language, VALIDATION_MESSAGES, fieldError.defaultMessage);
                    return (label ? `${label}: ` : '') + message;
                }).join('\n');
            }
            if (status === 401) {
                return t(isBlockedError(error) ? 'error.blocked' : 'error.wrongLogin');
            }
            // Our own messages are shown (translated); Spring's (e.g. for JSON it can't read) are not
            if (status === 400) {
                // The Macedonian list holds every message of ours (the other languages have the same patterns)
                return body?.message && MK_API_MESSAGES.some(([pattern]) => pattern.test(body.message))
                    ? translateWith(language, API_MESSAGES, body.message)
                    : t('error.invalidInput');
            }
            // Spring's own answer when the role is missing, without a message of ours
            if (status === 403 && (!body?.message || body.message === 'Forbidden')) {
                return t('error.forbidden');
            }
            if (body && body.message) {
                return translateWith(language, API_MESSAGES, body.message);
            }
            return t('error.generic', {status});
        };

        // Our text for the browser's "please fill in this field" bubbles, which otherwise follow the browser's language
        const validationMessage = control => {
            const validity = control.validity;
            if (validity.valueMissing) {
                const isChoice = control.tagName === 'SELECT' || control.type === 'radio';
                return t(isChoice ? 'validation.choose' : 'validation.required');
            }
            if (validity.typeMismatch) {
                return t('validation.email');
            }
            if (validity.badInput) {
                return t('validation.number');
            }
            if (validity.rangeUnderflow) {
                return t('validation.min', {min: control.min});
            }
            if (validity.rangeOverflow) {
                return t('validation.max', {max: control.max});
            }
            if (validity.stepMismatch) {
                return t('validation.step');
            }
            return '';
        };

        return {
            language,
            setLanguage,
            t,
            describeError,
            validationMessage,
            colorName: color => COLOR_NAMES[language]?.[color] ?? color,
            formatPrice: (price, currency) => formatPrice(language, price, currency),
            formatConvertedPrice: (price, currency) => formatConvertedPrice(language, price, currency),
            formatNumber: number => formatNumber(language, number),
            municipalityName: code => municipalityName(code, language),
            municipalityOptions: () => municipalityOptions(language),
            cityName: code => cityName(code, language),
            cityOptions: () => cityOptions(language),
            formatDate: date => formatDate(language, date),
        };
    }, [language, setLanguage]);

    return <LanguageContext.Provider value={value}>{children}</LanguageContext.Provider>;
}

export function useLanguage() {
    return useContext(LanguageContext);
}
