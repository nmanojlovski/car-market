import {Link, Navigate} from 'react-router-dom';
import CarArt from '../components/CarArt.jsx';
import {useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {useSession} from '../session/SessionContext.jsx';

export default function HomePage() {
    const {session} = useSession();
    const {t} = useLanguage();
    useTitle(null);

    if (session) {
        return <Navigate to="/cars" replace/>;
    }

    return (
        <>
            <section className="hero">
                <div>
                    <p className="eyebrow">{t('home.eyebrow')}</p>
                    <h1>{t('home.titleStart')}<span>{t('home.titleHighlight')}</span></h1>
                    <p>{t('home.text')}</p>
                    <div className="actions">
                        <Link className="button" to="/signup">{t('home.createAccount')}</Link>
                        <Link className="button secondary" to="/login">{t('home.login')}</Link>
                    </div>
                </div>
                <div className="hero-art">
                    <CarArt heroGradient/>
                </div>
            </section>
            <section className="features">
                <div className="feature"><b>{t('feature.browse')}</b><span>{t('feature.browseText')}</span></div>
                <div className="feature"><b>{t('feature.sell')}</b><span>{t('feature.sellText')}</span></div>
                <div className="feature"><b>{t('feature.control')}</b><span>{t('feature.controlText')}</span></div>
            </section>
        </>
    );
}
