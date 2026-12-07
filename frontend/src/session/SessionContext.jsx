import {createContext, useCallback, useContext, useEffect, useMemo, useRef, useState} from 'react';
import {ApiError, isBlockedError, request} from '../api.js';
import {useToast} from '../components/Toast.jsx';
import {useLanguage} from '../i18n/LanguageContext.jsx';

// The logged-in user. Logging in gives the browser a cookie that the page's JavaScript can't read (see the
// README's "Staying logged in"); the browser sends it with every API call by itself, so the page keeps neither
// the password nor the cookie, only the account, to show it at once on the next visit. With "Remember me" that
// is in localStorage, so every tab and later visits find it; otherwise in sessionStorage, for this tab only.
// When the server says the cookie no longer works, the page logs out.

const SESSION_KEY = 'car-market-session';
const SessionContext = createContext(null);

function storages() {
    try {
        return [localStorage, sessionStorage];
    } catch {
        return []; // Storage can be unavailable; the session then lasts until the page reloads
    }
}

function loadSession() {
    for (const storage of storages()) {
        try {
            const saved = JSON.parse(storage.getItem(SESSION_KEY));
            // Logins from before the cookie kept the password here: those are dropped, and their owner logs in again
            if (saved?.account && !('password' in saved)) {
                return saved;
            }
            storage.removeItem(SESSION_KEY);
        } catch {
            // An unreadable entry counts as none
        }
    }
    return null;
}

// session is {account, remember}, or null after logging out
function storeSession(session) {
    for (const storage of storages()) {
        try {
            const keepHere = session && (storage === localStorage) === session.remember;
            if (keepHere) {
                storage.setItem(SESSION_KEY, JSON.stringify(session));
            } else {
                storage.removeItem(SESSION_KEY);
            }
        } catch {
            // See storages()
        }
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

    // Calls the API as the logged-in user. If the login stops working (expired, logged out elsewhere, password
    // changed on another browser, or blocked by an admin), the user is logged out; the page then sends them to
    // the login screen. An admin request refused with 403 means the admin role was taken away since logging in:
    // the account is fetched again, so the admin page and its link go away.
    const api = useCallback(async (method, path, body) => {
        const current = sessionRef.current;
        try {
            return await request(method, path, body);
        } catch (error) {
            if (error instanceof ApiError && error.status === 401 && current && sessionRef.current) {
                error.lostLogin = true;
                setSession(null);
                toast(tRef.current(isBlockedError(error) ? 'error.blocked' : 'toast.loginAgain'));
            }
            if (error instanceof ApiError && error.status === 403 && path.startsWith('/api/admin/') && current) {
                request('GET', '/api/accounts/me').then(account => {
                    const now = sessionRef.current;
                    if (now && now.account.id === account.id) {
                        setSession({...now, account});
                    }
                }, () => {
                });
            }
            throw error;
        }
    }, [setSession, toast]);

    // login is the username or the email. remember keeps the login for 30 days, also after the browser closes.
    const login = useCallback(async (login, password, remember) => {
        const account = await request('POST', '/api/auth/login', {login, password, remember});
        setSession({account, remember});
        return account;
    }, [setSession]);

    // Logged out on the page at once; the server then ends the login and clears the cookie
    const logout = useCallback(async () => {
        setSession(null);
        try {
            await request('POST', '/api/auth/logout');
        } catch {
            // The cookie's login ends by itself when it expires
        }
    }, [setSession]);

    // Ends the login on every browser, this one included
    const logoutEverywhere = useCallback(async () => {
        await api('POST', '/api/auth/logout-everywhere');
        setSession(null);
    }, [api, setSession]);

    // Fetches the account again, e.g. to learn whether the user has a seller profile now
    const refreshAccount = useCallback(async () => {
        const account = await api('GET', '/api/accounts/me');
        if (sessionRef.current) {
            setSession({...sessionRef.current, account});
        }
        return account;
    }, [api, setSession]);

    // The account is kept from when the user logged in. Fetch it again when the page loads: that checks the
    // login still works, and a role given or taken away in the meantime (see the README's "Admin" section)
    // shows after a reload.
    useEffect(() => {
        if (sessionRef.current) {
            refreshAccount().catch(() => {
            });
        }
    }, [refreshAccount]);

    const value = useMemo(
        () => ({session, setSession, api, login, logout, logoutEverywhere, refreshAccount}),
        [session, setSession, api, login, logout, logoutEverywhere, refreshAccount]);

    return <SessionContext.Provider value={value}>{children}</SessionContext.Provider>;
}

export function useSession() {
    return useContext(SessionContext);
}
