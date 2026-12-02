import {Link} from 'react-router-dom';
import CarCard from '../components/CarCard.jsx';
import {useLoad, useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {useSession} from '../session/SessionContext.jsx';

const LATEST_COUNT = 6;

// The main page, for visitors and logged-in users alike (logging in brings you here): a short heading,
// the newest cars, and what the site offers. Kept plain on purpose, without pictures of its own.
export default function HomePage() {
    const {session, api} = useSession();
    const {t} = useLanguage();
    useTitle(null);

    // The newest cars, so everyone sees what's for sale straight away
    const {data} = useLoad(() => api('GET', `/api/cars?size=${LATEST_COUNT}`));

    return (
        <>
            <section className="hero">
                <p className="eyebrow">{t('home.eyebrow')}</p>
                <h1>{t('home.titleStart')}<span>{t('home.titleHighlight')}</span></h1>
                <p>{t('home.text')}</p>
                <div className="actions">
                    <Link className="button" to="/cars">{t('home.browseAll')}</Link>
                    {session
                        ? <Link className="button secondary" to="/my-cars?new=1">{t('myCars.add')}</Link>
                        : <Link className="button secondary" to="/signup">{t('home.createAccount')}</Link>}
                </div>
            </section>

            {data?.items.length > 0 && (
                <section className="latest">
                    <div className="toolbar">
                        <h2 className="section-title">{t('home.latest')}</h2>
                        <Link className="text-link" to="/cars">{t('home.browseAll')} →</Link>
                    </div>
                    <div className="car-grid">
                        {data.items.map(car => <CarCard key={car.id} car={car}/>)}
                    </div>
                </section>
            )}

            <section className="features">
                <div className="feature"><b>{t('feature.browse')}</b><span>{t('feature.browseText')}</span></div>
                <div className="feature"><b>{t('feature.sell')}</b><span>{t('feature.sellText')}</span></div>
                <div className="feature"><b>{t('feature.control')}</b><span>{t('feature.controlText')}</span></div>
            </section>
        </>
    );
}
