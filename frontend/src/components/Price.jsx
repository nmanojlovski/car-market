import {useLanguage} from '../i18n/LanguageContext.jsx';

// A price as the seller set it, with about the same amount in the other currency under it, smaller:
// "9.000 €" over "≈ 553.500 ден.", or "1.200.000 ден." over "≈ 19.512 €"
export default function Price({price, currency, className = ''}) {
    const {formatPrice, formatConvertedPrice} = useLanguage();
    return (
        <span className={`price-tag ${className}`}>
            <span className="price">{formatPrice(price, currency)}</span>
            <span className="price-other">{formatConvertedPrice(price, currency)}</span>
        </span>
    );
}
