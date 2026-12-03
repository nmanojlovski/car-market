import {useEffect, useState} from 'react';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {useSession} from '../session/SessionContext.jsx';
import {useToast} from './Toast.jsx';

// Unconfirmed accounts are deleted this long after signing up (UnverifiedAccountCleanup on the server)
const KEEP_UNCONFIRMED_MS = 2 * 60 * 60 * 1000;
// The server sends at most one email a minute
const RESEND_WAIT_MS = 60 * 1000;

// Shown above every page while the logged-in user hasn't confirmed their email: where the link went, how long
// is left before the account is deleted, and a button for a new link.
export default function VerifyBanner() {
    const {session, api, refreshAccount} = useSession();
    const {t, describeError} = useLanguage();
    const toast = useToast();
    const [now, setNow] = useState(() => Date.now());
    const [clickedAt, setClickedAt] = useState(0);
    const account = session?.account;
    const unconfirmed = account?.emailVerified === false;

    useEffect(() => {
        if (!unconfirmed) {
            return undefined;
        }
        const timer = setInterval(() => setNow(Date.now()), 1000);
        return () => clearInterval(timer);
    }, [unconfirmed]);

    // The link in the email usually opens in a new tab, which isn't logged in, so confirming there doesn't reach
    // this tab. The account is read again whenever the user comes back to it.
    useEffect(() => {
        if (!unconfirmed) {
            return undefined;
        }
        let lastCheck = 0;
        function check() {
            if (document.visibilityState === 'visible' && Date.now() - lastCheck > 2000) {
                lastCheck = Date.now();
                refreshAccount().catch(() => {
                });
            }
        }
        window.addEventListener('focus', check);
        document.addEventListener('visibilitychange', check);
        return () => {
            window.removeEventListener('focus', check);
            document.removeEventListener('visibilitychange', check);
        };
    }, [unconfirmed, refreshAccount]);

    if (!unconfirmed) {
        return null;
    }

    const createdAt = new Date(account.createdAt).getTime();
    const minutesLeft = Math.ceil((createdAt + KEEP_UNCONFIRMED_MS - now) / 60000);
    const timeIsUp = minutesLeft <= 0;
    const time = minutesLeft >= 60
        ? t('verify.hoursMinutes', {hours: Math.floor(minutesLeft / 60), minutes: minutesLeft % 60})
        : t('verify.minutes', {minutes: minutesLeft});
    // The first email went out on signing up, so the button waits a minute from then too
    const waitUntil = Math.max(clickedAt, createdAt) + RESEND_WAIT_MS;
    const secondsToWait = Math.ceil((waitUntil - now) / 1000);

    async function resend() {
        setClickedAt(Date.now());
        try {
            await api('POST', '/api/accounts/me/resend-verification');
            toast(t('verify.resent', {email: account.email}));
        } catch (error) {
            if (error.lostLogin) {
                return;
            }
            toast(describeError(error));
            // Confirmed meanwhile, e.g. in another tab: the bar goes away
            if (error.status === 409) {
                refreshAccount().catch(() => {
                });
            }
        }
    }

    return (
        <div className="verify-banner" role="status">
            <p>
                {t(timeIsUp ? 'verify.bannerLate' : 'verify.banner', {email: account.email, time})}
            </p>
            {/* Once the time is up, a new link would end with the account (the server refuses one) */}
            {!timeIsUp && (
                <button type="button" className="button small secondary" disabled={secondsToWait > 0} onClick={resend}>
                    {secondsToWait > 0 ? t('verify.resendIn', {seconds: secondsToWait}) : t('verify.resend')}
                </button>
            )}
        </div>
    );
}
