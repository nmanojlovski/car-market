import {createContext, useCallback, useContext, useEffect, useMemo, useRef, useState} from 'react';
import {ApiError, isBlockedError, request} from '../api.js';
import {useToast} from '../components/Toast.jsx';
import {useLanguage} from '../i18n/LanguageContext.jsx';

// The logged-in user. The API uses HTTP Basic auth, so this browser tab keeps the username and password
// (in sessionStorage) until you log out or close the tab.

const SESSION_KEY = 'car-market-session';
const SessionContext = createContext(null);

function loadSession() {
    try {
        return JSON.parse(sessionStorage.getItem(SESSION_KEY));
    } catch {
        return null;
    }
}

function storeSession(session) {
    try {
        if (session) {
            sessionStorage.setItem(SESSION_KEY, JSON.stringify(session));
        } else {
            sessionStorage.removeItem(SESSION_KEY);
        }
    } catch {
        // Storage can be unavailable (private mode); the session then lasts until the page reloads
    }
}

export function SessionProvider({children}) {
    const [session, setSessionState] = useState(loadSession);
    // Requests read the session from here, so the api function never changes and never sees an old login
    const sessionRef = useRef(session);
    const toast = useToast();
    const {t} = useLanguage();
    const tRef = useRef(t);
    tRef.current = t;

    const setSession = useCallback(value => {
        sessionRef.current = value;
        storeSession(value);
        setSessionState(value);
    }, []);

    // Calls the API as the logged-in user. If the saved login stops working (password changed, account
    // deleted elsewhere, or blocked by an admin), the user is logged out; the page then sends them to the
    // login screen. An admin request refused with 403 means the admin role was taken away since logging in:
    // the account is fetched again, so the admin page and its link go away.
    const api = useCallback(async (method, path, body) => {
        const current = sessionRef.current;
        try {
            return await request(method, path, body, current);
        } catch (error) {
            if (error instanceof ApiError && error.status === 401 && current) {
                error.lostLogin = true;
                setSession(null);
                toast(tRef.current(isBlockedError(error) ? 'error.blocked' : 'toast.loginAgain'));
            }
            if (error instanceof ApiError && error.status === 403 && path.startsWith('/api/admin/') && current) {
                request('GET', '/api/accounts/me', undefined, current).then(account => {
                    const now = sessionRef.current;
                    if (now && now.username === current.username && now.password === current.password) {
                        setSession({...now, account});
                    }
                }, () => {
                });
            }
            throw error;
        }
    }, [setSession, toast]);

    // login is the username or the email, kept exactly as typed for the requests that follow: swapping an email
    // for the username could point an old username that looks like an email at someone else's account. The page
    // shows the username from session.account.
    const login = useCallback(async (login, password) => {
        const account = await request('GET', '/api/accounts/me', undefined, {username: login, password});
        setSession({username: login, password, account});
        return account;
    }, [setSession]);

    const logout = useCallback(() => setSession(null), [setSession]);

    // Fetches the account again, e.g. to learn whether the user has a seller profile now
    const refreshAccount = useCallback(async () => {
        const account = await api('GET', '/api/accounts/me');
        if (sessionRef.current) {
            setSession({...sessionRef.current, account});
        }
        return account;
    }, [api, setSession]);

    // The account is kept from when the user logged in. Fetch it again when the page loads, so a role given
    // or taken away in the meantime (see the README's "Admin" section) shows after a reload.
    useEffect(() => {
        if (sessionRef.current) {
            refreshAccount().catch(() => {
            });
        }
    }, [refreshAccount]);

    const value = useMemo(
        () => ({session, setSession, api, login, logout, refreshAccount}),
        [session, setSession, api, login, logout, refreshAccount]);

    return <SessionContext.Provider value={value}>{children}</SessionContext.Provider>;
}

export function useSession() {
    return useContext(SessionContext);
}
