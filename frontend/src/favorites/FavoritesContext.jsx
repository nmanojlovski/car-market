import {createContext, useCallback, useContext, useEffect, useMemo, useRef, useState} from 'react';
import {useNavigate} from 'react-router-dom';
import {useToast} from '../components/Toast.jsx';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {useSession} from '../session/SessionContext.jsx';

// Which cars the logged-in user has saved, so every car card can show a filled or an empty heart without asking
// the server once per card. The server keeps the real list; this is a copy, loaded when someone logs in and
// changed at once when a heart is clicked (put back if the server says no).
const FavoritesContext = createContext(null);

export function FavoritesProvider({children}) {
    const {session, api} = useSession();
    const {t, describeError} = useLanguage();
    const toast = useToast();
    const navigate = useNavigate();
    const [ids, setIds] = useState(() => new Set());
    const idsRef = useRef(ids);
    idsRef.current = ids;
    const loggedInAs = session?.account?.id ?? null;

    useEffect(() => {
        if (!loggedInAs) {
            setIds(new Set());
            return undefined;
        }
        let current = true;
        api('GET', '/api/favorites/ids').then(list => current && setIds(new Set(list)), () => {
        });
        return () => {
            current = false;
        };
    }, [loggedInAs, api]);

    // Saves or removes a car. Visitors who aren't logged in are asked to log in first. Resolves to true when
    // the change was made.
    const toggle = useCallback(async carId => {
        if (!loggedInAs) {
            toast(t('favorites.loginFirst'));
            navigate('/login');
            return false;
        }
        const wasSaved = idsRef.current.has(carId);
        const change = saved => setIds(previous => {
            const next = new Set(previous);
            if (saved) {
                next.add(carId);
            } else {
                next.delete(carId);
            }
            return next;
        });
        change(!wasSaved);
        try {
            await api(wasSaved ? 'DELETE' : 'PUT', `/api/favorites/${encodeURIComponent(carId)}`);
            return true;
        } catch (error) {
            change(wasSaved);
            if (!error.lostLogin) {
                toast(describeError(error));
            }
            return false;
        }
    }, [loggedInAs, api, toast, t, describeError, navigate]);

    const value = useMemo(() => ({isSaved: carId => ids.has(carId), toggle, count: ids.size}), [ids, toggle]);
    return <FavoritesContext.Provider value={value}>{children}</FavoritesContext.Provider>;
}

export function useFavorites() {
    return useContext(FavoritesContext);
}
