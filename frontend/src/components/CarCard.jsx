import {paintFor} from '../constants.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import CarArt from './CarArt.jsx';

export default function CarCard({car, seller, actions}) {
    const {t, colorName, formatPrice} = useLanguage();
    const paint = paintFor(car.color);

    return (
        <article className="car-card">
            <div className="car-media">
                <span className="year-tag">{car.year}</span>
                <CarArt color={car.color}/>
            </div>
            <div className="car-body-text">
                <div className="car-title">
                    <h3><small>{car.brand}</small>{car.model}</h3>
                    <span className="price">{formatPrice(car.price, car.currency)}</span>
                </div>
                <ul className="specs">
                    <li className="chip">{t('card.year')} <strong>{car.year}</strong></li>
                    <li className="chip">
                        {paint && <span className="swatch" style={{background: paint}}/>}
                        {colorName(car.color)}
                    </li>
                </ul>
                {seller && (
                    <div className="seller">
                        <span>
                            <strong>{seller.name}</strong>
                            <span className={`badge ${seller.sellerType === 'COMPANY' ? 'company' : ''}`}>
                                {t(`sellerType.${seller.sellerType}`)}
                            </span>
                        </span>
                        {seller.phone && <a href={`tel:${seller.phone}`}>{seller.phone}</a>}
                        {seller.address && <span>{seller.address}</span>}
                    </div>
                )}
                {actions && <div className="card-actions">{actions}</div>}
            </div>
        </article>
    );
}
