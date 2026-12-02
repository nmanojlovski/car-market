import {useRef, useState} from 'react';
import {Link, Navigate, NavLink, useParams, useSearchParams} from 'react-router-dom';
import CarArt from '../components/CarArt.jsx';
import Pagination, {usePageParam, useStayWithinPages} from '../components/Pagination.jsx';
import {LoadError, Loading, PageHeader} from '../components/PageParts.jsx';
import {useToast} from '../components/Toast.jsx';
import {useDebouncedParam, useLoad, useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {photoUrl} from '../photos.js';
import {useSession} from '../session/SessionContext.jsx';

// The two lists, each at its own address so it can be linked to
const TABS = [
    {id: 'listings', path: '/admin', label: 'admin.listings'},
    {id: 'users', path: '/admin/users', label: 'admin.users'},
];

// The query the admin lists send: the search text and the page (from 0 for the API)
function listQuery(searchParams, page) {
    const params = new URLSearchParams();
    const q = searchParams.get('q');
    if (q) {
        params.set('q', q);
    }
    if (page > 1) {
        params.set('page', String(page - 1));
    }
    return params.toString();
}

function Stats({stats}) {
    const {t, formatNumber} = useLanguage();
    const tiles = [
        ['accounts', stats?.accounts],
        ['sellers', stats?.sellers],
        ['listings', stats?.listings],
        ['blocked', stats?.blockedAccounts],
    ];
    return (
        <section className="admin-stats" aria-label={t('admin.stats.label')}>
            {tiles.map(([key, value]) => (
                <div key={key} className={`stat ${key === 'blocked' && value > 0 ? 'warning' : ''}`}>
                    <span className="stat-value">{value === undefined ? '–' : formatNumber(value)}</span>
                    <span className="stat-label">{t(`admin.stats.${key}`)}</span>
                </div>
            ))}
        </section>
    );
}

// The search box above a list. Its text lives in the address (?q=), like the filters on the cars page.
function SearchBox({placeholder}) {
    const [searchParams, setSearchParams] = useSearchParams();
    const [text, setText] = useDebouncedParam(searchParams, setSearchParams, 'q');
    return (
        <label className="field filter-search admin-search">
            <span className="visually-hidden">{placeholder}</span>
            <input type="search" value={text} onChange={event => setText(event.target.value)} placeholder={placeholder}/>
        </label>
    );
}

// One page of an admin list, from the API address given, kept in step with ?q= and ?page= in the address
function useAdminList(path) {
    const {api} = useSession();
    const [searchParams] = useSearchParams();
    const [page, setPage] = usePageParam();
    const query = listQuery(searchParams, page);
    const result = useLoad(() => api('GET', query ? `${path}?${query}` : path), [query]);
    useStayWithinPages(result.data, page, setPage);
    return {...result, page, setPage};
}

// Every listing, blocked sellers' ones too, newest first, each with a button to delete it
function ListingsTab({onChange}) {
    const {t, formatPrice, formatDate, formatNumber, describeError} = useLanguage();
    const {api} = useSession();
    const toast = useToast();
    const listTop = useRef(null);
    const [deletingId, setDeletingId] = useState(null);
    const {data, error, reload, page, setPage} = useAdminList('/api/admin/cars');

    async function deleteCar(car) {
        const name = `${car.year} ${car.brand} ${car.model}`;
        if (!window.confirm(t('admin.deleteConfirm', {car: name, seller: car.sellerName}))) {
            return;
        }
        setDeletingId(car.id);
        try {
            await api('DELETE', `/api/admin/cars/${car.id}`);
            toast(t('admin.deleted'));
            reload();
            onChange();
        } catch (caught) {
            if (!caught.lostLogin) {
                toast(describeError(caught));
            }
        } finally {
            setDeletingId(null);
        }
    }

    let list;
    if (error) {
        list = <LoadError error={error}/>;
    } else if (!data) {
        list = <Loading/>;
    } else if (!data.items.length) {
        list = <div className="empty"><p>{t('admin.noListings')}</p></div>;
    } else {
        list = (
            <>
                <ul className="admin-list">
                    {data.items.map(car => (
                        <li key={car.id} className={`admin-row ${car.sellerBlocked ? 'blocked' : ''}`}>
                            <Link className="admin-thumb" to={`/cars/${car.id}`} aria-label={`${car.brand} ${car.model}`}>
                                {car.photoIds?.length
                                    ? <img src={photoUrl(car.photoIds[0])} alt="" loading="lazy"/>
                                    : <CarArt color={car.color}/>}
                            </Link>
                            <div className="admin-row-main">
                                <span className="admin-row-title">
                                    <Link to={`/cars/${car.id}`}>{car.year} {car.brand} {car.model}</Link>
                                    {car.sellerBlocked && <span className="badge danger">{t('admin.hiddenBadge')}</span>}
                                </span>
                                <span className="price admin-price">{formatPrice(car.price, car.currency)}</span>
                                <span className="admin-row-meta">
                                    <Link className="seller-link" to={`/sellers/${car.customerId}`}>{car.sellerName}</Link>
                                    {' · '}
                                    {t('details.listed', {date: formatDate(car.createdAt)})}
                                </span>
                            </div>
                            <div className="admin-row-actions">
                                <button type="button" className="button small danger" disabled={deletingId === car.id}
                                        onClick={() => deleteCar(car)}>
                                    {t('delete')}
                                </button>
                            </div>
                        </li>
                    ))}
                </ul>
                <Pagination page={page} totalPages={data.totalPages} onChange={setPage} scrollTo={listTop}/>
            </>
        );
    }

    return (
        <section aria-label={t('admin.listings')}>
            <SearchBox placeholder={t('admin.searchListings')}/>
            <p className="admin-count" ref={listTop}>
                {data && t('admin.listingsCount', {count: data.totalItems, number: formatNumber(data.totalItems)})}
            </p>
            {list}
        </section>
    );
}

// Every account, newest first, with Block or Unblock. Admin accounts can't be blocked, so they get no Block button
// (only Unblock, for an account blocked before it was made an admin).
function UsersTab({onChange}) {
    const {t, formatDate, formatNumber, describeError} = useLanguage();
    const {api} = useSession();
    const toast = useToast();
    const listTop = useRef(null);
    const [changingId, setChangingId] = useState(null);
    const {data, error, reload, page, setPage} = useAdminList('/api/admin/accounts');

    async function setBlocked(account, block) {
        const confirmText = t(block ? 'admin.blockConfirm' : 'admin.unblockConfirm', {name: account.username});
        if (!window.confirm(confirmText)) {
            return;
        }
        setChangingId(account.id);
        try {
            await api('PUT', `/api/admin/accounts/${account.id}/${block ? 'block' : 'unblock'}`);
            toast(t(block ? 'admin.blockedToast' : 'admin.unblockedToast', {name: account.username}));
            reload();
            onChange();
        } catch (caught) {
            if (!caught.lostLogin) {
                toast(describeError(caught));
            }
        } finally {
            setChangingId(null);
        }
    }

    let list;
    if (error) {
        list = <LoadError error={error}/>;
    } else if (!data) {
        list = <Loading/>;
    } else if (!data.items.length) {
        list = <div className="empty"><p>{t('admin.noUsers')}</p></div>;
    } else {
        list = (
            <>
                <ul className="admin-list">
                    {data.items.map(account => (
                        <li key={account.id} className={`admin-row ${account.blocked ? 'blocked' : ''}`}>
                            <span className="avatar" aria-hidden="true">{account.username.charAt(0)}</span>
                            <div className="admin-row-main">
                                <span className="admin-row-title">
                                    {account.username}
                                    {account.role === 'ADMIN' && <span className="badge">{t('admin.adminBadge')}</span>}
                                    {account.blocked && <span className="badge danger">{t('admin.blockedBadge')}</span>}
                                </span>
                                <span className="admin-row-meta">{account.email}</span>
                                <span className="admin-row-meta">
                                    {account.customerId ? (
                                        <>
                                            <Link className="seller-link" to={`/sellers/${account.customerId}`}>
                                                {account.sellerName}
                                            </Link>
                                            {' · '}
                                            {t('admin.carCount', {count: account.carCount})}
                                        </>
                                    ) : t('admin.noSeller')}
                                    {' · '}
                                    {t('account.since', {date: formatDate(account.createdAt)})}
                                </span>
                            </div>
                            <div className="admin-row-actions">
                                {/* Unblock always works; Block isn't offered for admins, who can't be blocked */}
                                {account.blocked ? (
                                    <button type="button" className="button small secondary"
                                            disabled={changingId === account.id} onClick={() => setBlocked(account, false)}>
                                        {t('admin.unblock')}
                                    </button>
                                ) : account.role !== 'ADMIN' && (
                                    <button type="button" className="button small danger"
                                            disabled={changingId === account.id} onClick={() => setBlocked(account, true)}>
                                        {t('admin.block')}
                                    </button>
                                )}
                            </div>
                        </li>
                    ))}
                </ul>
                <Pagination page={page} totalPages={data.totalPages} onChange={setPage} scrollTo={listTop}/>
            </>
        );
    }

    return (
        <section aria-label={t('admin.users')}>
            <SearchBox placeholder={t('admin.searchUsers')}/>
            <p className="admin-count" ref={listTop}>
                {data && t('admin.usersCount', {count: data.totalItems, number: formatNumber(data.totalItems)})}
            </p>
            {list}
        </section>
    );
}

// The admin page: the numbers at the top, then Listings and Users. Only admins reach it (see App.jsx);
// the API checks that too, for every request.
export default function AdminPage() {
    const {t} = useLanguage();
    const {api} = useSession();
    const {tab = 'listings'} = useParams();
    useTitle('title.admin');
    const stats = useLoad(() => api('GET', '/api/admin/stats'));

    if (!TABS.some(candidate => candidate.id === tab)) {
        return <Navigate to="/admin" replace/>;
    }

    return (
        <>
            <PageHeader eyebrow={t('admin.eyebrow')} title={t('admin.title')}/>
            {stats.error ? <LoadError error={stats.error}/> : <Stats stats={stats.data}/>}
            <nav className="admin-tabs" aria-label={t('admin.tabs')}>
                {TABS.map(({id, path, label}) => <NavLink key={id} to={path} end>{t(label)}</NavLink>)}
            </nav>
            {tab === 'listings'
                ? <ListingsTab key="listings" onChange={stats.reload}/>
                : <UsersTab key="users" onChange={stats.reload}/>}
        </>
    );
}
