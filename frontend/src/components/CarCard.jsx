import {Link} from 'react-router-dom';
import {paintFor} from '../constants.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {carPath, sellerPath} from '../paths.js';
import {useSession} from '../session/SessionContext.jsx';
import CarArt from './CarArt.jsx';
import {SellerLogo} from './CompanyLogo.jsx';
import HeartButton from './HeartButton.jsx';
import Price from './Price.jsx';

export function PinIcon() {
    return (
        <svg className="pin-icon" viewBox="0 0 24 24" width="13" height="13" aria-hidden="true">
            <path d="M12 21s-6.5-5.6-6.5-11A6.5 6.5 0 0 1 18.5 10c0 5.4-6.5 11-6.5 11z" fill="none"
                  stroke="currentColor" strokeWidth="2" strokeLinejoin="round"/>
            <circle cx="12" cy="10" r="2.3" fill="currentColor"/>
        </svg>
    );
}

function CameraIcon() {
    return (
        <svg viewBox="0 0 24 24" width="14" height="14" aria-hidden="true">
            <path d="M4 7h3l2-2.5h6L17 7h3a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V8a1 1 0 0 1 1-1z"
                  fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinejoin="round"/>
            <circle cx="12" cy="12.5" r="3.5" fill="none" stroke="currentColor" strokeWidth="1.8"/>
        </svg>
    );
}

// One car in a list: its cover photo (or a drawing in its color), price and main details.
// The photo and the name link to the car's own page, the seller's name to the seller's page.
// A card can be orange (highlighted) and marked priority (sponsored: a tag at the photo's bottom left), turned
// on by its seller for 30 days or by an admin.
export default function CarCard({car, seller, actions, onFavoriteChange}) {
    const {session} = useSession();
    const {t, colorName, formatNumber, municipalityName, cityName} = useLanguage();
    const paint = paintFor(car.color);
    const photos = car.photos ?? [];
    const link = carPath(car);

    return (
        <article className={`car-card ${car.highlighted ? 'highlighted' : ''}`}>
            <Link to={link} className="car-media" aria-label={`${car.brand} ${car.model}`}>
                <span className="year-tag">{car.year}</span>
                {car.sponsored && <span className="sponsored-tag">{t('card.sponsored')}</span>}
                {photos.length
                    ? <img className="car-photo" src={photos[0].thumbnailUrl} alt="" loading="lazy"/>
                    : <CarArt color={car.color}/>}
                {photos.length > 1 && (
                    <span className="photo-count" title={t('card.photos', {count: photos.length})}>
                        <CameraIcon/>{photos.length}
                    </span>
                )}
            </Link>
            {/* Your own cars have no heart: there is no point saving what you sell */}
            {session?.account?.customerId !== car.customerId && (
                <HeartButton carId={car.id} onChange={onFavoriteChange}/>
            )}
            <div className="car-body-text">
                <div className="car-title">
                    <h3><Link to={link}><small>{car.brand}</small>{car.model}</Link></h3>
                    <Price price={car.price} currency={car.currency}/>
                </div>
                <ul className="specs">
                    {car.municipality && (
                        <li className="chip location"><PinIcon/>{municipalityName(car.municipality)}</li>
                    )}
                    {car.mileage != null && <li className="chip">{t('units.km', {value: formatNumber(car.mileage)})}</li>}
                    {car.fuelType && <li className="chip">{t(`fuel.${car.fuelType}`)}</li>}
                    {car.transmission && <li className="chip">{t(`transmission.${car.transmission}`)}</li>}
                    <li className="chip">
                        {paint && <span className="swatch" style={{background: paint}}/>}
                        {colorName(car.color)}
                    </li>
                </ul>
                {seller && (
                    <div className="seller">
                        <span>
                            <Link className="seller-link" to={sellerPath(seller.id, seller.slug)}>
                                <SellerLogo url={seller.logoUrl}/><strong>{seller.name}</strong>
                            </Link>
                            <span className={`badge ${seller.sellerType === 'COMPANY' ? 'company' : ''}`}>
                                {t(`sellerType.${seller.sellerType}`)}
                            </span>
                        </span>
                        {seller.phone && <a href={`tel:${seller.phone}`}>{seller.phone}</a>}
                        {seller.city && <span>{cityName(seller.city)}</span>}
                    </div>
                )}
                {actions && <div className="card-actions">{actions}</div>}
            </div>
        </article>
    );
}
