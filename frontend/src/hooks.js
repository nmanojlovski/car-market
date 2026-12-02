import {useCallback, useEffect, useRef, useState} from 'react';
import {useLanguage} from './i18n/LanguageContext.jsx';

// Sets the browser tab title: the translated page name for key, or text as it is (e.g. a car's name)
export function useTitle(key, text) {
    const {t} = useLanguage();
    const name = text || (key ? t(key) : null);
    const title = name ? `${name} · Car Market` : 'Car Market';
    useEffect(() => {
        document.title = title;
    }, [title]);
}

// Loads a page's data when it opens, again whenever one of deps changes, and when reload() is called.
// While reloading, the previous data stays on screen. A failure caused by a lost login is left out:
// the user is sent to log in instead.
export function useLoad(load, deps = []) {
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
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [version, ...deps]);

    const reload = useCallback(() => setVersion(value => value + 1), []);
    return {...state, reload};
}

// Returns a copy of the search parameters with name set to value, or removed when value is empty.
// Changing anything but the page itself (a filter, the sort) starts again from page 1.
export function withParam(searchParams, name, value) {
    const next = new URLSearchParams(searchParams);
    if (name !== 'page') {
        next.delete('page');
    }
    if (value === '' || value === null || value === undefined) {
        next.delete(name);
    } else {
        next.set(name, value);
    }
    return next;
}

// A text box tied to a search parameter in the page address. The box updates as you type; the address
// (which runs the search) only once typing pauses, so not every keystroke starts a search.
export function useDebouncedParam(searchParams, setSearchParams, name, delay = 400) {
    const value = searchParams.get(name) ?? '';
    const [draft, setDraft] = useState(value);
    const sent = useRef(value);
    // React Router's setSearchParams works on the parameters of the render it came from. By the time the
    // delayed update runs, another filter may have changed, so always use the newest one, or that change
    // would be overwritten.
    const latestSetSearchParams = useRef(setSearchParams);
    latestSetSearchParams.current = setSearchParams;

    // The address changed some other way (e.g. "Clear filters"): show that in the box
    useEffect(() => {
        if (value !== sent.current) {
            sent.current = value;
            setDraft(value);
        }
    }, [value]);

    useEffect(() => {
        const trimmed = draft.trim();
        if (trimmed === sent.current) {
            return undefined;
        }
        const timer = setTimeout(() => {
            sent.current = trimmed;
            latestSetSearchParams.current(previous => withParam(previous, name, trimmed), {replace: true});
        }, delay);
        return () => clearTimeout(timer);
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [draft]);

    return [draft, setDraft];
}
