import {useEffect, useRef, useState} from 'react';
import {useLanguage} from '../i18n/LanguageContext.jsx';

// Finds a place by name (a street, a business, a town) and hands its position to onPick, so a seller needn't hunt
// for it on the map. Uses OpenStreetMap's Nominatim search, which is free. Its usage policy allows about one
// request a second and no search-as-you-type, so a search runs only when the button or Enter is pressed, and
// never while another one is still running. Only Macedonia is searched.
export default function LocationSearch({onPick}) {
    const {t, language} = useLanguage();
    const [query, setQuery] = useState('');
    const [state, setState] = useState({status: 'idle', results: []});
    const request = useRef(null);

    useEffect(() => () => request.current?.abort(), []);

    async function search() {
        const text = query.trim();
        if (!text || state.status === 'busy') {
            return;
        }
        request.current = new AbortController();
        setState({status: 'busy', results: []});
        try {
            const url = 'https://nominatim.openstreetmap.org/search?format=jsonv2&limit=5&countrycodes=mk'
                + `&accept-language=${language}&q=${encodeURIComponent(text)}`;
            const response = await fetch(url, {signal: request.current.signal});
            if (!response.ok) {
                throw new Error(String(response.status));
            }
            const found = (await response.json())
                .map(place => ({name: place.display_name, lat: Number(place.lat), lng: Number(place.lon)}))
                .filter(place => Number.isFinite(place.lat) && Number.isFinite(place.lng));
            setState({status: found.length ? 'done' : 'empty', results: found});
        } catch (error) {
            if (error.name !== 'AbortError') {
                setState({status: 'failed', results: []});
            }
        }
    }

    function pick(place) {
        onPick({lat: place.lat, lng: place.lng, zoom: 16});
        setState({status: 'idle', results: []});
    }

    return (
        <div className="location-search">
            {/* Not a <form>: this sits inside the profile form, and Enter here must search, not save */}
            <div className="location-search-row">
                <input type="search" value={query} maxLength={100} placeholder={t('map.searchPlaceholder')}
                       aria-label={t('map.search')} autoComplete="off"
                       onChange={event => setQuery(event.target.value)}
                       onKeyDown={event => {
                           if (event.key === 'Enter') {
                               event.preventDefault();
                               search();
                           }
                       }}/>
                <button type="button" className="button secondary" disabled={state.status === 'busy' || !query.trim()}
                        onClick={search}>
                    {t(state.status === 'busy' ? 'map.searching' : 'map.search')}
                </button>
            </div>
            {state.status === 'empty' && <p className="muted location-search-note">{t('map.noResults')}</p>}
            {state.status === 'failed' && <p className="muted location-search-note">{t('map.searchFailed')}</p>}
            {state.results.length > 0 && (
                <ul className="location-results">
                    {state.results.map(place => (
                        <li key={`${place.lat},${place.lng},${place.name}`}>
                            <button type="button" onClick={() => pick(place)}>{place.name}</button>
                        </li>
                    ))}
                </ul>
            )}
        </div>
    );
}
