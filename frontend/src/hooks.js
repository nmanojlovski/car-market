import {useCallback, useEffect, useRef, useState} from 'react';
import {useLanguage} from './i18n/LanguageContext.jsx';

// Sets the browser tab title to the translated page name
export function useTitle(key) {
    const {t} = useLanguage();
    const title = key ? `${t(key)} · Car Market` : 'Car Market';
    useEffect(() => {
        document.title = title;
    }, [title]);
}

// Loads a page's data when it opens, and again whenever reload() is called. While reloading, the previous
// data stays on screen. A failure caused by a lost login is left out: the user is sent to log in instead.
export function useLoad(load) {
    const [state, setState] = useState({data: null, error: null});
    const [version, setVersion] = useState(0);
    const loadRef = useRef(load);
    loadRef.current = load;

    useEffect(() => {
        let current = true;
        loadRef.current().then(
            data => current && setState({data, error: null}),
            error => current && !error.lostLogin && setState({data: null, error}));
        return () => {
            current = false;
        };
    }, [version]);

    const reload = useCallback(() => setVersion(value => value + 1), []);
    return {...state, reload};
}
