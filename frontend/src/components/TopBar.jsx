import {Link, NavLink} from 'react-router-dom';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {useSession} from '../session/SessionContext.jsx';
import LanguageSwitch from './LanguageSwitch.jsx';
import ThemeSwitch from './ThemeSwitch.jsx';
import {useToast} from './Toast.jsx';

function BrandLogo() {
    return (
        <svg viewBox="0 0 32 32" width="30" height="30" aria-hidden="true">
            <defs>
                <linearGradient id="brand-paint" x1="0" y1="0" x2="1" y2="1">
                    <stop offset="0" stopColor="#ff9500"/>
                    <stop offset="1" stopColor="#e3170a"/>
                </linearGradient>
            </defs>
            <rect width="32" height="32" rx="8" fill="url(#brand-paint)"/>
            <path d="M6 21h20M9 21l2-6c.3-.8 1-1.3 1.8-1.3h6.4c.8 0 1.5.5 1.8 1.3l2 6M9 21v3M23 21v3"
                  stroke="#fff" strokeWidth="2.2" fill="none" strokeLinecap="round"/>
        </svg>
    );
}

export default function TopBar() {
    const {session, logout} = useSession();
    const {t} = useLanguage();
    const toast = useToast();

    // The account's username, even when the user logged in with their email
    const shownName = session?.account?.username ?? session?.username ?? '';

    function handleLogout() {
        logout();
        toast(t('toast.loggedOut'));
    }

    return (
        <header className="topbar">
            <Link className="brand" to="/">
                <BrandLogo/>
                Car<span>Market</span>
            </Link>
            <nav id="nav" aria-label="Main">
                {session ? (
                    <>
                        <NavLink to="/cars">{t('nav.browse')}</NavLink>
                        <NavLink to="/my-cars">{t('nav.myCars')}</NavLink>
                        <NavLink to="/settings">{t('nav.settings')}</NavLink>
                        {session.account?.role === 'ADMIN' && <NavLink to="/admin">{t('nav.admin')}</NavLink>}
                        <Link className="nav-user" to="/settings" title={t('nav.loggedInAs', {name: shownName})}>
                            <span className="avatar">{shownName.charAt(0)}</span>
                            <span className="nav-username">{shownName}</span>
                        </Link>
                        <button type="button" className="link-button" onClick={handleLogout}>{t('nav.logout')}</button>
                    </>
                ) : (
                    <>
                        <NavLink to="/cars">{t('nav.browse')}</NavLink>
                        <NavLink to="/login">{t('nav.login')}</NavLink>
                        <Link className="button small" to="/signup">{t('nav.signup')}</Link>
                    </>
                )}
            </nav>
            <div className="topbar-tools">
                <ThemeSwitch/>
                <LanguageSwitch/>
            </div>
        </header>
    );
}
