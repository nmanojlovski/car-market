import {useRef, useState} from 'react';
import {Link, useSearchParams} from 'react-router-dom';
import CarCard from '../components/CarCard.jsx';
import Pagination, {usePageParam, useStayWithinPages} from '../components/Pagination.jsx';
import {LoadError, Loading, PageHeader} from '../components/PageParts.jsx';
import {BRANDS, COLORS, FUEL_TYPES, SELLER_TYPES, SORT_ORDERS, TRANSMISSIONS, YEARS} from '../constants.js';
import {useDebouncedParam, useLoad, useTitle, withParam} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {apiSearchParams, SKOPJE_CITY_FILTER} from '../municipalities.js';
import {useSession} from '../session/SessionContext.jsx';

// The filters behind "More filters". Price counts as one, whether it has a lower limit, an upper one or both.
const DETAILED_FILTERS = ['brand', 'price', 'minYear', 'maxYear', 'maxMileage', 'fuelType', 'transmission', 'color',
    'sellerType'];

// A dropdown filter. Its value lives in the page address, so a search can be bookmarked or shared.
// hideLabel keeps the label for screen readers only, where the "any" choice already says what it is.
function FilterSelect({label, name, anyLabel, options, searchParams, setFilter, hideLabel = false, className = ''}) {
    return (
        <label className={`field ${className}`}>
            <span className={hideLabel ? 'visually-hidden' : 'field-label'}>{label}</span>
            <select value={searchParams.get(name) ?? ''} onChange={event => setFilter(name, event.target.value)}>
                <option value="">{anyLabel}</option>
                {options.map(([value, text]) => <option key={value} value={value}>{text}</option>)}
            </select>
        </label>
    );
}

function SlidersIcon() {
    return (
        <svg viewBox="0 0 24 24" width="17" height="17" aria-hidden="true" fill="none" stroke="currentColor"
             strokeWidth="2" strokeLinecap="round">
            <path d="M4 6h10M18 6h2M4 12h4M12 12h8M4 18h12"/>
            <circle cx="16" cy="6" r="2"/>
            <circle cx="10" cy="12" r="2"/>
            <circle cx="18" cy="18" r="2"/>
        </svg>
    );
}

// The seller as a car card shows them: name and type come with each car; phone and city are on their page
function sellerOf(car) {
    return {id: car.customerId, name: car.sellerName, slug: car.sellerSlug, sellerType: car.sellerType,
        logoUrl: car.sellerLogoUrl};
}

// Every car for sale, 20 to a page, with search, filters and sorting. Anyone can browse; no login needed.
// Only the search box and the municipality show at first; the other filters open with "More filters".
// Sorting sits apart, just above the results.
export default function CarsPage() {
    const {t, municipalityOptions, formatNumber, colorName} = useLanguage();
    const {api} = useSession();
    const [searchParams, setSearchParams] = useSearchParams();
    const [page, setPage] = usePageParam();
    const resultsTop = useRef(null);
    useTitle('title.cars');

    const query = searchParams.toString();
    const {data, error} = useLoad(() => {
        const params = apiSearchParams(searchParams);
        params.delete('page');
        if (page > 1) {
            params.set('page', String(page - 1));
        }
        const apiQuery = params.toString();
        return api('GET', apiQuery ? `/api/cars?${apiQuery}` : '/api/cars');
    }, [query]);
    useStayWithinPages(data, page, setPage);

    const setFilter = (name, value) => setSearchParams(previous => withParam(previous, name, value), {replace: true});
    const [text, setText] = useDebouncedParam(searchParams, setSearchParams, 'q');
    const [minPrice, setMinPrice] = useDebouncedParam(searchParams, setSearchParams, 'minPrice');
    const [maxPrice, setMaxPrice] = useDebouncedParam(searchParams, setSearchParams, 'maxPrice');
    const [maxMileage, setMaxMileage] = useDebouncedParam(searchParams, setSearchParams, 'maxMileage');

    // The sort order and the page number aren't filters
    const filtering = [...searchParams.keys()].some(name => name !== 'sort' && name !== 'page');
    const priceFiltered = searchParams.has('minPrice') || searchParams.has('maxPrice');
    const detailedCount = DETAILED_FILTERS.filter(name => (name === 'price' ? priceFiltered : searchParams.has(name))).length;
    // Opened already when the address has detailed filters (a shared or bookmarked search), so they show
    const [detailedOpen, setDetailedOpen] = useState(detailedCount > 0);
    // Clearing keeps the chosen sort order
    const clearFilters = () => setSearchParams(previous => withParam(new URLSearchParams(), 'sort', previous.get('sort')),
        {replace: true});
    const selectProps = {searchParams, setFilter};

    let results;
    if (error) {
        results = <LoadError error={error}/>;
    } else if (!data) {
        results = <Loading/>;
    } else if (!data.items.length) {
        results = (
            <div className="empty">
                {filtering ? (
                    <>
                        <p>{t('cars.noMatches')}</p>
                        <button type="button" className="button secondary" onClick={clearFilters}>{t('filters.clear')}</button>
                    </>
                ) : (
                    <>
                        <p>{t('cars.empty')}</p>
                        <Link className="button" to="/my-cars">{t('cars.listFirst')}</Link>
                    </>
                )}
            </div>
        );
    } else {
        results = (
            <>
                <div className="car-grid">
                    {data.items.map(car => <CarCard key={car.id} car={car} seller={sellerOf(car)}/>)}
                </div>
                <Pagination page={page} totalPages={data.totalPages} onChange={setPage} scrollTo={resultsTop}/>
            </>
        );
    }

    let summary = null;
    if (data) {
        const counted = {count: data.totalItems, number: formatNumber(data.totalItems)};
        summary = filtering ? t('cars.matches', counted) : t('cars.summary', counted);
    }

    return (
        <>
            <PageHeader
                eyebrow={t('cars.eyebrow')}
                title={t('cars.title')}
                action={<Link className="button" to="/my-cars">{t('cars.sell')}</Link>}/>

            <section className="filters" aria-label={t('filters.label')}>
                <div className="filters-main">
                    <label className="field filter-search">
                        <span className="visually-hidden">{t('filters.search')}</span>
                        <input type="search" value={text} onChange={event => setText(event.target.value)}
                               placeholder={t('filters.search')}/>
                    </label>
                    <FilterSelect label={t('filters.municipality')} name="municipality" hideLabel
                                  className="filter-municipality" anyLabel={t('filters.anyMunicipality')}
                                  options={[[SKOPJE_CITY_FILTER, t('municipality.skopjeCity')], ...municipalityOptions()]}
                                  {...selectProps}/>
                    <button type="button" className={`button secondary filters-more ${detailedOpen ? 'open' : ''}`}
                            aria-expanded={detailedOpen} aria-controls="detailed-filters"
                            onClick={() => setDetailedOpen(open => !open)}>
                        <SlidersIcon/>
                        <span>{t('filters.more')}</span>
                        {detailedCount > 0 && <span className="filters-count">{detailedCount}</span>}
                        <span className="chevron" aria-hidden="true">▾</span>
                    </button>
                </div>

                {detailedOpen && (
                    <div className="filters-detailed" id="detailed-filters">
                        <FilterSelect label={t('filters.brand')} name="brand" anyLabel={t('filters.anyBrand')}
                                      options={BRANDS.map(brand => [brand, brand])} {...selectProps}/>
                        <div className="field filter-price">
                            <span className="field-label">{t('filters.price')}</span>
                            <div className="price-range">
                                <input type="number" min="0" inputMode="numeric" value={minPrice}
                                       placeholder={t('filters.from')} aria-label={`${t('filters.price')} ${t('filters.from')}`}
                                       onChange={event => setMinPrice(event.target.value)}/>
                                <input type="number" min="0" inputMode="numeric" value={maxPrice}
                                       placeholder={t('filters.to')} aria-label={`${t('filters.price')} ${t('filters.to')}`}
                                       onChange={event => setMaxPrice(event.target.value)}/>
                                <select value={searchParams.get('priceCurrency') ?? 'EUR'} aria-label={t('carForm.currency')}
                                        onChange={event => setFilter('priceCurrency', event.target.value === 'EUR' ? '' : event.target.value)}>
                                    <option value="EUR">€</option>
                                    <option value="MKD">ден.</option>
                                </select>
                            </div>
                            {priceFiltered && <span className="field-hint">{t('filters.priceHint')}</span>}
                        </div>
                        <FilterSelect label={t('filters.yearFrom')} name="minYear" anyLabel={t('filters.any')}
                                      options={YEARS.map(year => [year, year])} {...selectProps}/>
                        <FilterSelect label={t('filters.yearTo')} name="maxYear" anyLabel={t('filters.any')}
                                      options={YEARS.map(year => [year, year])} {...selectProps}/>
                        <label className="field">
                            <span className="field-label">{t('filters.maxMileage')}</span>
                            <input type="number" min="0" step="1000" inputMode="numeric" value={maxMileage}
                                   placeholder={t('filters.any')} onChange={event => setMaxMileage(event.target.value)}/>
                        </label>
                        <FilterSelect label={t('filters.fuel')} name="fuelType" anyLabel={t('filters.anyFuel')}
                                      options={FUEL_TYPES.map(fuel => [fuel, t(`fuel.${fuel}`)])} {...selectProps}/>
                        <FilterSelect label={t('filters.transmission')} name="transmission"
                                      anyLabel={t('filters.anyTransmission')}
                                      options={TRANSMISSIONS.map(type => [type, t(`transmission.${type}`)])} {...selectProps}/>
                        <FilterSelect label={t('filters.color')} name="color" anyLabel={t('filters.anyColor')}
                                      options={Object.keys(COLORS).map(color => [color, colorName(color)])} {...selectProps}/>
                        <FilterSelect label={t('filters.seller')} name="sellerType" anyLabel={t('filters.anySeller')}
                                      options={SELLER_TYPES.map(type => [type, t(`sellerType.${type}`)])} {...selectProps}/>
                    </div>
                )}
            </section>

            <div className="results-bar" ref={resultsTop}>
                <p className="results-count">
                    {summary}
                    {filtering && (
                        <button type="button" className="link-button" onClick={clearFilters}>{t('filters.clear')}</button>
                    )}
                </p>
                <label className="sort-select">
                    <span>{t('filters.sort')}</span>
                    <select value={searchParams.get('sort') ?? ''} onChange={event => setFilter('sort', event.target.value)}>
                        <option value="">{t('sort.newest')}</option>
                        {SORT_ORDERS.slice(1).map(order => <option key={order} value={order}>{t(`sort.${order}`)}</option>)}
                    </select>
                </label>
            </div>

            {results}
        </>
    );
}
