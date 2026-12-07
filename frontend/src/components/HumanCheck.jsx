import {useCallback, useEffect, useRef, useState} from 'react';

// Cloudflare Turnstile, the "are you human" check on the sign-up and "forgot password" forms. The server puts
// its site key in the page (a meta tag, see PageHtml.java) only when the check is on. Without it, which is how
// it runs locally and in the tests, nothing is shown and the forms work as before.
const SITE_KEY = document.querySelector('meta[name="turnstile-site-key"]')?.content || null;
const SCRIPT_URL = 'https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit';
// The header the server reads the answer from (HumanCheck.TOKEN_HEADER)
const TOKEN_HEADER = 'X-Turnstile-Token';

// Loaded once, and only on the pages that show the widget
let scriptLoading = null;

function loadScript() {
    if (!scriptLoading) {
        scriptLoading = new Promise((resolve, reject) => {
            const script = document.createElement('script');
            script.src = SCRIPT_URL;
            script.async = true;
            script.onload = () => resolve(window.turnstile);
            script.onerror = () => {
                scriptLoading = null;
                reject(new Error('Turnstile could not be loaded'));
            };
            document.head.appendChild(script);
        });
    }
    return scriptLoading;
}

// The widget, plus what a form needs from it: whether it may be sent yet, the header to send, and reset() for
// after a failed attempt (each answer works only once). Off: widget is null, ready is true, no header.
export function useHumanCheck() {
    const containerRef = useRef(null);
    const widgetRef = useRef(null);
    const [token, setToken] = useState(null);

    useEffect(() => {
        if (!SITE_KEY) {
            return undefined;
        }
        let removed = false;
        loadScript().then(turnstile => {
            if (removed || !containerRef.current) {
                return;
            }
            widgetRef.current = turnstile.render(containerRef.current, {
                sitekey: SITE_KEY,
                // Follows the page's own theme rather than the computer's
                theme: document.documentElement.dataset.theme === 'dark' ? 'dark' : 'light',
                callback: setToken,
                'expired-callback': () => setToken(null),
                'error-callback': () => setToken(null),
            });
        }).catch(() => setToken(null));
        return () => {
            removed = true;
            if (widgetRef.current !== null) {
                window.turnstile?.remove(widgetRef.current);
                widgetRef.current = null;
            }
        };
    }, []);

    const reset = useCallback(() => {
        if (widgetRef.current !== null) {
            window.turnstile?.reset(widgetRef.current);
        }
        setToken(null);
    }, []);

    return {
        widget: SITE_KEY ? <div className="human-check" ref={containerRef}/> : null,
        ready: !SITE_KEY || Boolean(token),
        headers: SITE_KEY && token ? {[TOKEN_HEADER]: token} : {},
        reset,
    };
}
