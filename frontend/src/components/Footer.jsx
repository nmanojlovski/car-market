import {Link} from 'react-router-dom';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {useSession} from '../session/SessionContext.jsx';

// The bottom of every page: the name, a few links and the copyright line
export default function Footer() {
    const {t} = useLanguage();
    const {session} = useSession();

    return (
        <footer className="footer">
            <div className="footer-inner">
                <div className="footer-brand">
                    <Link className="brand" to="/">Car<span>Market</span></Link>
                    <p className="muted">{t('footer.tagline')}</p>
                </div>
                <nav className="footer-links" aria-label={t('footer.links')}>
                    <Link to="/cars">{t('nav.browse')}</Link>
                    {session ? (
                        <>
                            <Link to="/favorites">{t('nav.favorites')}</Link>
                            <Link to="/my-cars">{t('nav.myCars')}</Link>
                            <Link to="/settings">{t('nav.settings')}</Link>
                        </>
                    ) : (
                        <>
                            <Link to="/login">{t('nav.login')}</Link>
                            <Link to="/signup">{t('nav.signup')}</Link>
                        </>
                    )}
                </nav>
            </div>
            <p className="footer-legal muted">
                <Link to="/terms">{t('legal.terms')}</Link>
                {' · '}
                <Link to="/privacy">{t('legal.privacy')}</Link>
                {' · '}
                {t('footer.copyright', {year: new Date().getFullYear()})}
                {' · '}
                <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener noreferrer">
                    {t('footer.maps')}
                </a>
            </p>
        </footer>
    );
}
