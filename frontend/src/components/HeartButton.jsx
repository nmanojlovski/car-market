import {useFavorites} from '../favorites/FavoritesContext.jsx';
import {useLanguage} from '../i18n/LanguageContext.jsx';

function HeartIcon({filled}) {
    return (
        <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true" fill={filled ? 'currentColor' : 'none'}
             stroke="currentColor" strokeWidth="2" strokeLinejoin="round">
            <path d="M12 20.5s-7.5-4.6-7.5-10.2A4.3 4.3 0 0 1 12 7.6a4.3 4.3 0 0 1 7.5 2.7c0 5.6-7.5 10.2-7.5 10.2z"/>
        </svg>
    );
}

// Saves a car to the user's favorites, or takes it off. A round heart on a car card, or (withLabel) a button
// with words on the car's own page. onChange runs after the server has accepted the change.
export default function HeartButton({carId, withLabel = false, onChange}) {
    const {t} = useLanguage();
    const favorites = useFavorites();
    const saved = favorites.isSaved(carId);
    const label = t(saved ? 'favorites.remove' : 'favorites.add');

    async function handleClick() {
        if (await favorites.toggle(carId)) {
            onChange?.(!saved);
        }
    }

    return (
        <button type="button" className={`heart ${withLabel ? 'with-label button secondary' : 'card-heart'} ${saved ? 'saved' : ''}`}
                aria-pressed={saved} aria-label={label} title={label} onClick={handleClick}>
            <HeartIcon filled={saved}/>
            {withLabel && <span>{t(saved ? 'favorites.saved' : 'favorites.save')}</span>}
        </button>
    );
}
