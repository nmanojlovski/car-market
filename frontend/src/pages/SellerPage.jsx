import {useRef} from 'react';
import {Link, useParams} from 'react-router-dom';
import {ApiError} from '../api.js';
import CarCard, {PinIcon} from '../components/CarCard.jsx';
import {SellerLogo} from '../components/CompanyLogo.jsx';
import ExpandableMap from '../components/ExpandableMap.jsx';
import Pagination, {usePageParam, useStayWithinPages} from '../components/Pagination.jsx';
import {LoadError, Loading} from '../components/PageParts.jsx';
import ShareButtons from '../components/ShareButtons.jsx';
import ReportButton from '../components/ReportButton.jsx';
import {useLoad, useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {idFromKey, sellerPath, useCanonicalPath} from '../paths.js';
import {useSession} from '../session/SessionContext.jsx';

// A seller's public page: the details buyers may see (name, type, phone, city) and every car they are
// selling. Anyone can open it; clicking a seller's name anywhere on the site leads here.
export default function SellerPage() {
    const id = idFromKey(useParams().key);
    const {t, formatDate, cityName} = useLanguage();
    const {api, session} = useSession();
    const [page, setPage] = usePageParam();
    const carsTop = useRef(null);

    const {data, error} = useLoad(async () => {
        const [seller, cars] = await Promise.all([
            api('GET', `/api/customers/${id}`),
            api('GET', `/api/cars?sellerId=${encodeURIComponent(id)}&page=${page - 1}`),
        ]);
        return {seller, cars};
    }, [id, page]);
    useTitle('title.seller', data?.seller.name);
    useCanonicalPath(data ? sellerPath(data.seller.id, data.seller.slug) : null);
    useStayWithinPages(data?.cars, page, setPage);

    const backLink = <Link className="back-link" to="/cars">‹ {t('details.back')}</Link>;

    if (error instanceof ApiError && error.status === 404) {
        return <>{backLink}<div className="empty"><p>{t('seller.gone')}</p></div></>;
    }
    if (error) {
        return <LoadError error={error}/>;
    }
    if (!data) {
        return <Loading/>;
    }

    const {seller, cars} = data;
    const isMine = session?.account?.customerId === seller.id;
    const hasLocation = seller.latitude != null && seller.longitude != null;

    return (
        <>
            {backLink}
            <section className="seller-header">
                {seller.logoUrl ? (
                    <SellerLogo url={seller.logoUrl} large/>
                ) : (
                    <span className="avatar seller-avatar" aria-hidden="true">{seller.name.charAt(0)}</span>
                )}
                <div className="seller-header-main">
                    <span className={`badge ${seller.sellerType === 'COMPANY' ? 'company' : ''}`}>
                        {t(`sellerType.${seller.sellerType}`)}
                    </span>
                    <h1 className="page-title">{seller.name}</h1>
                    <p className="muted">
                        {t('seller.since', {date: formatDate(seller.createdAt)})} · {t('seller.listings', {count: cars.totalItems})}
                    </p>
                    <ShareButtons path={sellerPath(seller.id, seller.slug)}/>
                    {!isMine && (
                        <ReportButton target={{sellerId: seller.id}} label={t('report.seller')}
                                      title={t('report.sellerTitle', {name: seller.name})}/>
                    )}
                </div>
                {(seller.phone || seller.city || hasLocation) && (
                    <div className="seller-contact">
                        <h2>{t('seller.contact')}</h2>
                        {seller.phone && <a className="seller-phone" href={`tel:${seller.phone}`}>{seller.phone}</a>}
                        {seller.city && <span className="seller-city"><PinIcon/>{cityName(seller.city)}</span>}
                        {hasLocation && (
                            <ExpandableMap position={{lat: seller.latitude, lng: seller.longitude}}
                                           label={t('seller.locationOf', {name: seller.name})}/>
                        )}
                    </div>
                )}
            </section>

            {isMine && (
                <div className="notice own-profile">
                    <span>{t('seller.yours')}</span>
                    <Link className="button small secondary" to="/settings">{t('seller.edit')}</Link>
                </div>
            )}

            <h2 className="section-title seller-cars-title" ref={carsTop}>{t('seller.carsTitle')}</h2>
            {cars.items.length ? (
                <>
                    <div className="car-grid">
                        {cars.items.map(car => <CarCard key={car.id} car={car}/>)}
                    </div>
                    <Pagination page={page} totalPages={cars.totalPages} onChange={setPage} scrollTo={carsTop}/>
                </>
            ) : (
                <div className="empty"><p>{t('seller.noCars')}</p></div>
            )}
        </>
    );
}
