import {useEffect, useState} from 'react';
import {Link, NavLink, useLocation} from 'react-router-dom';
import {ADMIN_CHANGED} from '../constants.js';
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

// How many reports wait for an admin. Checked when the page changes, every minute, and right after an admin
// handles a report, so a new report shows up in the top bar without a reload. Nothing is asked for other users.
function useOpenReports(isAdmin) {
    const {api} = useSession();
    const {pathname} = useLocation();
    const [count, setCount] = useState(0);

    useEffect(() => {
        if (!isAdmin) {
            return undefined;
        }
        let current = true;
        const load = () => {
            if (!document.hidden) {
                api('GET', '/api/admin/stats').then(stats => current && setCount(stats.openReports), () => {
                });
            }
        };
        load();
        const timer = setInterval(load, 60_000);
        window.addEventListener(ADMIN_CHANGED, load);
        return () => {
            current = false;
            clearInterval(timer);
            window.removeEventListener(ADMIN_CHANGED, load);
        };
    }, [isAdmin, pathname, api]);

    return isAdmin ? count : 0;
}

export default function TopBar() {
    const {session, logout} = useSession();
    const {t} = useLanguage();
    const toast = useToast();
    const {pathname} = useLocation();
    const isAdmin = session?.account?.role === 'ADMIN';
    const openReports = useOpenReports(isAdmin);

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
                        <NavLink to="/favorites">{t('nav.favorites')}</NavLink>
                        <NavLink to="/my-cars">{t('nav.myCars')}</NavLink>
                        <NavLink to="/settings">{t('nav.settings')}</NavLink>
                        {/* With reports waiting, the link opens them and shows how many there are */}
                        {isAdmin && (
                            <Link to={openReports > 0 ? '/admin/reports' : '/admin'}
                                  className={`nav-admin ${pathname.startsWith('/admin') ? 'active' : ''}`}
                                  aria-current={pathname.startsWith('/admin') ? 'page' : undefined}>
                                {t('nav.admin')}
                                {openReports > 0 && (
                                    <span className="count-badge" title={t('nav.openReports', {count: openReports})}>
                                        <span aria-hidden="true">{openReports > 99 ? '99+' : openReports}</span>
                                        <span className="visually-hidden">{t('nav.openReports', {count: openReports})}</span>
                                    </span>
                                )}
                            </Link>
                        )}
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
