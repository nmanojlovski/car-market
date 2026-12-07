import {useEffect, useState} from 'react';
import {Link, useParams} from 'react-router-dom';
import {ApiError} from '../api.js';
import HeartButton from '../components/HeartButton.jsx';
import CarArt from '../components/CarArt.jsx';
import {PinIcon} from '../components/CarCard.jsx';
import {SellerLogo} from '../components/CompanyLogo.jsx';
import {LoadError, Loading} from '../components/PageParts.jsx';
import ShareButtons from '../components/ShareButtons.jsx';
import ReportButton from '../components/ReportButton.jsx';
import Price from '../components/Price.jsx';
import {paintFor} from '../constants.js';
import {useLoad, useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {carPath, idFromKey, sellerPath, useCanonicalPath} from '../paths.js';
import {useSession} from '../session/SessionContext.jsx';

// Big photo with arrows (and the keyboard's left and right keys) plus a row of thumbnails
function Gallery({car}) {
    const {t} = useLanguage();
    const photos = car.photos ?? [];
    const [index, setIndex] = useState(0);
    const count = photos.length;
    const go = step => setIndex(current => (current + step + count) % count);

    useEffect(() => {
        if (count < 2) {
            return undefined;
        }
        const onKey = event => {
            if (event.key === 'ArrowLeft') {
                setIndex(current => (current - 1 + count) % count);
            } else if (event.key === 'ArrowRight') {
                setIndex(current => (current + 1) % count);
            }
        };
        window.addEventListener('keydown', onKey);
        return () => window.removeEventListener('keydown', onKey);
    }, [count]);

    return (
        <div className="gallery">
            <div className="gallery-main">
                {count ? <img src={photos[index].url} alt={`${car.brand} ${car.model}`}/> : <CarArt color={car.color}/>}
                {count > 1 && (
                    <>
                        <button type="button" className="gallery-nav prev" aria-label={t('details.previous')}
                                onClick={() => go(-1)}>‹</button>
                        <button type="button" className="gallery-nav next" aria-label={t('details.next')}
                                onClick={() => go(1)}>›</button>
                        <span className="gallery-counter">{index + 1} / {count}</span>
                    </>
                )}
            </div>
            {count > 1 && (
                <div className="thumbs">
                    {photos.map((photo, photoIndex) => (
                        <button key={photo.id} type="button" className={photoIndex === index ? 'active' : ''}
                                aria-label={`${photoIndex + 1} / ${count}`} onClick={() => setIndex(photoIndex)}>
                            <img src={photo.thumbnailUrl} alt="" loading="lazy"/>
                        </button>
                    ))}
                </div>
            )}
        </div>
    );
}

function Spec({label, value}) {
    const {t} = useLanguage();
    const given = value !== null && value !== undefined && value !== '';
    return (
        <div>
            <dt>{label}</dt>
            <dd className={given ? '' : 'not-given'}>{given ? value : t('details.notGiven')}</dd>
        </div>
    );
}

// One car's own page, with all its photos and details. Anyone can open it, and the link can be shared.
export default function CarDetailsPage() {
    const id = idFromKey(useParams().key);
    const {t, colorName, formatNumber, formatDate, municipalityName, cityName} = useLanguage();
    const {api, session} = useSession();

    const {data, error} = useLoad(async () => {
        const car = await api('GET', `/api/cars/${id}`);
        const seller = await api('GET', `/api/customers/${car.customerId}`);
        return {car, seller};
    }, [id]);
    useTitle('title.cars', data ? `${data.car.brand} ${data.car.model}` : null);
    useCanonicalPath(data ? carPath(data.car) : null);

    const backLink = <Link className="back-link" to="/cars">‹ {t('details.back')}</Link>;

    if (error instanceof ApiError && error.status === 404) {
        return <>{backLink}<div className="empty"><p>{t('details.gone')}</p></div></>;
    }
    if (error) {
        return <LoadError error={error}/>;
    }
    if (!data) {
        return <Loading/>;
    }

    const {car, seller} = data;
    const paint = paintFor(car.color);
    const isMine = session?.account?.customerId === car.customerId;

    return (
        <>
            {backLink}
            <div className="details">
                <Gallery key={car.id} car={car}/>
                <div className="details-info">
                    <div>
                        <p className="eyebrow">{car.brand}</p>
                        <h1 className="page-title">{car.model}</h1>
                    </div>
                    <Price className="details-price" price={car.price} currency={car.currency}/>
                    {car.municipality && (
                        <p className="details-location"><PinIcon/>{municipalityName(car.municipality)}</p>
                    )}
                    <p className="muted">{t('details.listed', {date: formatDate(car.createdAt)})}</p>
                    {isMine && <Link className="button" to={`/my-cars?edit=${car.id}`}>{t('details.edit')}</Link>}
                    {isMine && (
                        <Link className="button secondary" to={`/my-cars?edit=${car.id}&promote=1`}>{t('details.promote')}</Link>
                    )}
                    {!isMine && <HeartButton carId={car.id} withLabel/>}
                    <ShareButtons path={carPath(car)}/>
                    <section className="seller-box">
                        <h2>{t('details.seller')}</h2>
                        <span>
                            <Link className="seller-name seller-link" to={sellerPath(seller.id, seller.slug)}>
                                <SellerLogo url={seller.logoUrl}/>{seller.name}
                            </Link>
                            <span className={`badge ${seller.sellerType === 'COMPANY' ? 'company' : ''}`}>
                                {t(`sellerType.${seller.sellerType}`)}
                            </span>
                        </span>
                        {seller.phone && <a className="seller-phone" href={`tel:${seller.phone}`}>{seller.phone}</a>}
                        {seller.city && <span className="muted">{cityName(seller.city)}</span>}
                        <Link className="text-link seller-all" to={sellerPath(seller.id, seller.slug)}>
                            {t('details.allFromSeller', {count: seller.carIds?.length ?? 0})} →
                        </Link>
                    </section>
                    {!isMine && (
                        <ReportButton target={{carId: car.id}} label={t('report.listing')}
                                      title={t('report.listingTitle', {car: `${car.year} ${car.brand} ${car.model}`})}/>
                    )}
                </div>
            </div>

            <section className="details-section">
                <h2>{t('details.specs')}</h2>
                <dl className="spec-grid">
                    <Spec label={t('details.municipality')}
                          value={car.municipality ? municipalityName(car.municipality) : null}/>
                    <Spec label={t('details.year')} value={car.year}/>
                    <Spec label={t('details.mileage')}
                          value={car.mileage != null ? t('units.km', {value: formatNumber(car.mileage)}) : null}/>
                    <Spec label={t('details.fuel')} value={car.fuelType && t(`fuel.${car.fuelType}`)}/>
                    <Spec label={t('details.transmission')}
                          value={car.transmission && t(`transmission.${car.transmission}`)}/>
                    <Spec label={t('details.engine')}
                          value={car.engineSize ? t('units.cc', {value: formatNumber(car.engineSize)}) : null}/>
                    <Spec label={t('details.power')} value={car.power ? t('units.hp', {value: car.power}) : null}/>
                    <Spec label={t('details.color')}
                          value={<>{paint && <span className="swatch" style={{background: paint}}/>}{colorName(car.color)}</>}/>
                </dl>
            </section>

            {car.description && (
                <section className="details-section">
                    <h2>{t('details.description')}</h2>
                    <p className="description">{car.description}</p>
                </section>
            )}
        </>
    );
}
