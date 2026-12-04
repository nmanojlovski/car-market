import {useRef} from 'react';
import {Link} from 'react-router-dom';
import CarCard from '../components/CarCard.jsx';
import Pagination, {usePageParam, useStayWithinPages} from '../components/Pagination.jsx';
import {LoadError, Loading, PageHeader} from '../components/PageParts.jsx';
import {useLoad, useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {useSession} from '../session/SessionContext.jsx';

// The cars you saved with the heart, newest saved first, to look at again later
export default function FavoritesPage() {
    const {t} = useLanguage();
    const {api} = useSession();
    const [page, setPage] = usePageParam();
    const listTop = useRef(null);
    useTitle('title.favorites');

    const {data, error, reload} = useLoad(() => api('GET', `/api/favorites?page=${page - 1}`), [page]);
    useStayWithinPages(data, page, setPage);

    if (error) {
        return <LoadError error={error}/>;
    }
    if (!data) {
        return <Loading/>;
    }

    return (
        <>
            <PageHeader title={t('favorites.title')} intro={t('favorites.intro')}/>
            <div ref={listTop}/>
            {data.items.length ? (
                <>
                    {/* Taking a car off the list refreshes it, so the card goes away */}
                    <div className="car-grid">
                        {data.items.map(car => <CarCard key={car.id} car={car} onFavoriteChange={reload}/>)}
                    </div>
                    <Pagination page={page} totalPages={data.totalPages} onChange={setPage} scrollTo={listTop}/>
                </>
            ) : (
                <div className="empty">
                    <p>{t('favorites.empty')}</p>
                    <Link className="button" to="/cars">{t('favorites.browse')}</Link>
                </div>
            )}
        </>
    );
}
