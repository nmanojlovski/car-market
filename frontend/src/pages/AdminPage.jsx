import {useCallback, useRef, useState} from 'react';
import {Link, Navigate, NavLink, useParams, useSearchParams} from 'react-router-dom';
import CarArt from '../components/CarArt.jsx';
import Pagination, {usePageParam, useStayWithinPages} from '../components/Pagination.jsx';
import {LoadError, Loading, PageHeader} from '../components/PageParts.jsx';
import Price from '../components/Price.jsx';
import {useToast} from '../components/Toast.jsx';
import {ADMIN_CHANGED} from '../constants.js';
import {useDebouncedParam, useLoad, useTitle, withParam} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {carPath, sellerPath} from '../paths.js';
import {useSession} from '../session/SessionContext.jsx';

// The three lists, each at its own address so it can be linked to
const TABS = [
    {id: 'listings', path: '/admin', label: 'admin.listings'},
    {id: 'users', path: '/admin/users', label: 'admin.users'},
    {id: 'reports', path: '/admin/reports', label: 'admin.reports'},
];

// Which reports the Reports tab shows; the first is the default
const REPORT_FILTERS = ['OPEN', 'RESOLVED', 'DISMISSED', 'ALL'];

// The query an admin list sends: the parameters named (search text, report status...) and the page (from 0
// for the API)
function listQuery(searchParams, names, page) {
    const params = new URLSearchParams();
    for (const name of names) {
        const value = searchParams.get(name);
        if (value) {
            params.set(name, value);
        }
    }
    if (page > 1) {
        params.set('page', String(page - 1));
    }
    return params.toString();
}

// Runs an admin action, shows what went wrong if it fails, and says which item is busy meanwhile
function useAdminAction() {
    const {describeError} = useLanguage();
    const toast = useToast();
    const [busyId, setBusyId] = useState(null);
    const run = useCallback(async (id, action) => {
        setBusyId(id);
        try {
            await action();
        } catch (caught) {
            if (!caught.lostLogin) {
                toast(describeError(caught));
            }
        } finally {
            setBusyId(null);
        }
    }, [describeError, toast]);
    return [busyId, run];
}

function Stats({stats}) {
    const {t, formatNumber} = useLanguage();
    const tiles = [
        ['accounts', stats?.accounts],
        ['sellers', stats?.sellers],
        ['listings', stats?.listings],
        ['blocked', stats?.blockedAccounts],
        ['reports', stats?.openReports],
    ];
    return (
        <section className="admin-stats" aria-label={t('admin.stats.label')}>
            {tiles.map(([key, value]) => {
                const tile = (
                    <>
                        <span className="stat-value">{value === undefined ? '–' : formatNumber(value)}</span>
                        <span className="stat-label">{t(`admin.stats.${key}`)}</span>
                    </>
                );
                const warning = (key === 'blocked' || key === 'reports') && value > 0;
                return key === 'reports'
                    ? <Link key={key} to="/admin/reports" className={`stat stat-link ${warning ? 'warning' : ''}`}>{tile}</Link>
                    : <div key={key} className={`stat ${warning ? 'warning' : ''}`}>{tile}</div>;
            })}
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

// One page of an admin list, from the API address given, kept in step with the address's parameters named
// and ?page=
function useAdminList(path, names = ['q']) {
    const {api} = useSession();
    const [searchParams] = useSearchParams();
    const [page, setPage] = usePageParam();
    const query = listQuery(searchParams, names, page);
    const result = useLoad(() => api('GET', query ? `${path}?${query}` : path), [query]);
    useStayWithinPages(result.data, page, setPage);
    return {...result, page, setPage};
}

// A listing's photos, each with an × that removes it, for a photo an admin finds inappropriate. The last one
// can go too: the listing then shows a drawing until the seller adds a photo.
function AdminPhotos({carId, carName, photos, onDeleted}) {
    const {t} = useLanguage();
    const {api} = useSession();
    const toast = useToast();
    const [deletingId, run] = useAdminAction();

    function remove(photoId, index) {
        const confirmKey = photos.length === 1 ? 'admin.photoDeleteLastConfirm' : 'admin.photoDeleteConfirm';
        if (!window.confirm(t(confirmKey, {number: index + 1, car: carName}))) {
            return;
        }
        run(photoId, async () => {
            await api('DELETE', `/api/admin/cars/${carId}/photos/${photoId}`);
            toast(t('admin.photoDeleted'));
            onDeleted();
        });
    }

    if (!photos.length) {
        return <p className="admin-photos-empty muted">{t('admin.noPhotos')}</p>;
    }
    return (
        <ul className="admin-photos" aria-label={t('admin.photosOf', {car: carName})}>
            {photos.map((photo, index) => (
                <li key={photo.id} className={deletingId === photo.id ? 'deleting' : ''}>
                    <a href={photo.url} target="_blank" rel="noreferrer" title={t('admin.photoOpen')}>
                        <img src={photo.thumbnailUrl} alt={t('admin.photoNumber', {number: index + 1})} loading="lazy"/>
                    </a>
                    <button type="button" className="admin-photo-delete" disabled={deletingId !== null}
                            aria-label={t('admin.photoDelete', {number: index + 1})} title={t('admin.photoDelete', {number: index + 1})}
                            onClick={() => remove(photo.id, index)}>
                        <svg viewBox="0 0 24 24" width="14" height="14" aria-hidden="true" fill="none"
                             stroke="currentColor" strokeWidth="2.6" strokeLinecap="round">
                            <path d="M6 6l12 12M18 6L6 18"/>
                        </svg>
                    </button>
                </li>
            ))}
        </ul>
    );
}

// "Photos (3)", which opens or closes the listing's photos below the row
function PhotosToggle({count, open, onToggle}) {
    const {t} = useLanguage();
    return (
        <button type="button" className="button small secondary" aria-expanded={open} onClick={onToggle}>
            {t('admin.photos', {count})}
        </button>
    );
}

// Every listing, blocked sellers' ones too, newest first, each with its photos to look through, switches for
// an orange card and for sponsoring it, and a button to delete it
function ListingsTab({onChange}) {
    const {t, formatDate, formatNumber} = useLanguage();
    const {api} = useSession();
    const toast = useToast();
    const listTop = useRef(null);
    const [openPhotosId, setOpenPhotosId] = useState(null);
    const [deletingId, run] = useAdminAction();
    const {data, error, reload, page, setPage} = useAdminList('/api/admin/cars');

    // field is highlighted or sponsored
    function setPromotion(car, field, on) {
        const name = `${car.year} ${car.brand} ${car.model}`;
        const toastKey = {highlighted: 'admin.highlight', sponsored: 'admin.sponsor'}[field] + (on ? 'On' : 'Off');
        run(car.id, async () => {
            await api('PUT', `/api/admin/cars/${car.id}/promotion`, {[field]: on});
            toast(t(toastKey, {car: name}));
            reload();
        });
    }

    function deleteCar(car) {
        const name = `${car.year} ${car.brand} ${car.model}`;
        if (!window.confirm(t('admin.deleteConfirm', {car: name, seller: car.sellerName}))) {
            return;
        }
        run(car.id, async () => {
            await api('DELETE', `/api/admin/cars/${car.id}`);
            toast(t('admin.deleted'));
            reload();
            onChange();
        });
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
                    {data.items.map(car => {
                        const name = `${car.year} ${car.brand} ${car.model}`;
                        const photos = car.photos ?? [];
                        const photosOpen = openPhotosId === car.id;
                        return (
                            <li key={car.id} className={`admin-row ${car.sellerBlocked ? 'blocked' : ''}`}>
                                <Link className="admin-thumb" to={carPath(car)} aria-label={`${car.brand} ${car.model}`}>
                                    {photos.length
                                        ? <img src={photos[0].thumbnailUrl} alt="" loading="lazy"/>
                                        : <CarArt color={car.color}/>}
                                </Link>
                                <div className="admin-row-main">
                                    <span className="admin-row-title">
                                        <Link to={carPath(car)}>{name}</Link>
                                        {car.sellerBlocked && <span className="badge danger">{t('admin.hiddenBadge')}</span>}
                                        {car.highlighted && <span className="badge">{t('admin.highlightedBadge')}</span>}
                                        {car.sponsored && <span className="badge">{t('admin.sponsoredBadge')}</span>}
                                    </span>
                                    <Price className="admin-price" price={car.price} currency={car.currency}/>
                                    <span className="admin-row-meta">
                                        <Link className="seller-link" to={sellerPath(car.customerId, car.sellerSlug)}>{car.sellerName}</Link>
                                        {' · '}
                                        {t('details.listed', {date: formatDate(car.createdAt)})}
                                    </span>
                                </div>
                                <div className="admin-row-actions">
                                    <PhotosToggle count={photos.length} open={photosOpen}
                                                  onToggle={() => setOpenPhotosId(photosOpen ? null : car.id)}/>
                                    <button type="button" className="button small secondary toggle"
                                            aria-pressed={car.highlighted} title={t('admin.highlightHint')}
                                            disabled={deletingId === car.id}
                                            onClick={() => setPromotion(car, 'highlighted', !car.highlighted)}>
                                        {t('admin.highlight')}
                                    </button>
                                    <button type="button" className="button small secondary toggle"
                                            aria-pressed={car.sponsored} title={t('admin.sponsorHint')}
                                            disabled={deletingId === car.id}
                                            onClick={() => setPromotion(car, 'sponsored', !car.sponsored)}>
                                        {t('admin.sponsor')}
                                    </button>
                                    <button type="button" className="button small danger" disabled={deletingId === car.id}
                                            onClick={() => deleteCar(car)}>
                                        {t('delete')}
                                    </button>
                                </div>
                                {photosOpen && (
                                    <div className="admin-row-extra">
                                        <AdminPhotos carId={car.id} carName={name} photos={photos}
                                                     onDeleted={reload}/>
                                    </div>
                                )}
                            </li>
                        );
                    })}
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
    const {t, formatDate, formatNumber} = useLanguage();
    const {api} = useSession();
    const toast = useToast();
    const listTop = useRef(null);
    const [changingId, run] = useAdminAction();
    const {data, error, reload, page, setPage} = useAdminList('/api/admin/accounts');

    function setBlocked(account, block) {
        const confirmText = t(block ? 'admin.blockConfirm' : 'admin.unblockConfirm', {name: account.username});
        if (!window.confirm(confirmText)) {
            return;
        }
        run(account.id, async () => {
            await api('PUT', `/api/admin/accounts/${account.id}/${block ? 'block' : 'unblock'}`);
            toast(t(block ? 'admin.blockedToast' : 'admin.unblockedToast', {name: account.username}));
            reload();
            onChange();
        });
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
                                    {!account.emailVerified && <span className="badge muted">{t('admin.unverifiedBadge')}</span>}
                                </span>
                                <span className="admin-row-meta">{account.email}</span>
                                <span className="admin-row-meta">
                                    {account.customerId ? (
                                        <>
                                            <Link className="seller-link" to={sellerPath(account.customerId)}>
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

// An account in a report: the username with its email, and its seller page when it has one
function ReportAccount({username, email, customerId, sellerName, children}) {
    const {t} = useLanguage();
    if (!username) {
        return <span className="muted">{t('admin.reportDeletedAccount')}</span>;
    }
    return (
        <span className="report-account">
            <span className="report-account-name"><strong>{username}</strong>{children}</span>
            <span className="admin-row-meta">
                {email}
                {customerId && (
                    <>
                        {' · '}
                        <Link className="seller-link" to={sellerPath(customerId)}>{sellerName}</Link>
                    </>
                )}
            </span>
        </span>
    );
}

// The reports users sent, newest first: who reported whom, about which listing and why. From each one an admin
// can look through the listing's photos and remove one, block the reported user, and mark the report resolved
// (something was done) or dismissed (nothing was wrong).
function ReportsTab({onChange}) {
    const {t, formatDate, formatNumber} = useLanguage();
    const {api} = useSession();
    const toast = useToast();
    const listTop = useRef(null);
    const [searchParams, setSearchParams] = useSearchParams();
    const [openPhotosId, setOpenPhotosId] = useState(null);
    const [busyId, run] = useAdminAction();
    const status = REPORT_FILTERS.includes(searchParams.get('status')) ? searchParams.get('status') : 'OPEN';
    const {data, error, reload, page, setPage} = useAdminList('/api/admin/reports', ['status']);

    function chooseStatus(value) {
        setSearchParams(previous => withParam(previous, 'status', value === 'OPEN' ? '' : value));
    }

    function handle(report, action) {
        run(report.id, async () => {
            await api('PUT', `/api/admin/reports/${report.id}/${action}`);
            toast(t(action === 'resolve' ? 'admin.reportResolved' : 'admin.reportDismissed'));
            reload();
            onChange();
        });
    }

    function setBlocked(report, block) {
        const name = report.reportedUsername;
        if (!window.confirm(t(block ? 'admin.blockConfirm' : 'admin.unblockConfirm', {name}))) {
            return;
        }
        run(report.id, async () => {
            await api('PUT', `/api/admin/accounts/${report.reportedAccountId}/${block ? 'block' : 'unblock'}`);
            toast(t(block ? 'admin.blockedToast' : 'admin.unblockedToast', {name}));
            reload();
            onChange();
        });
    }

    let list;
    if (error) {
        list = <LoadError error={error}/>;
    } else if (!data) {
        list = <Loading/>;
    } else if (!data.items.length) {
        list = <div className="empty"><p>{t(status === 'OPEN' ? 'admin.noOpenReports' : 'admin.noReports')}</p></div>;
    } else {
        list = (
            <>
                <ul className="admin-list">
                    {data.items.map(report => {
                        const photos = report.carPhotos ?? [];
                        const photosOpen = openPhotosId === report.id;
                        const busy = busyId === report.id;
                        return (
                            <li key={report.id} className={`admin-row report-row ${report.status === 'OPEN' ? 'open' : ''}`}>
                                <div className="admin-row-main">
                                    <span className="admin-row-title report-title">
                                        <span className="badge danger report-reason-badge">{t(`report.reason.${report.reason}`)}</span>
                                        {report.status !== 'OPEN' && (
                                            <span className={`badge report-status ${report.status.toLowerCase()}`}>
                                                {t(`admin.reportStatus.${report.status}`)}
                                            </span>
                                        )}
                                        <span className="report-date">{formatDate(report.createdAt)}</span>
                                    </span>
                                    <dl className="report-facts">
                                        <dt>{t('admin.reportFrom')}</dt>
                                        <dd>
                                            {report.reason === 'PHOTO_CHECK' || report.reason === 'PHOTO_REFUSED'
                                                ? <span className="muted">{t('admin.reportByPhotoCheck')}</span>
                                                : <ReportAccount username={report.reporterUsername} email={report.reporterEmail}/>}
                                        </dd>
                                        <dt>{t('admin.reportAbout')}</dt>
                                        <dd>
                                            <ReportAccount username={report.reportedUsername} email={report.reportedEmail}
                                                           customerId={report.reportedCustomerId}
                                                           sellerName={report.reportedSellerName}>
                                                {report.reportedRole === 'ADMIN' && <span className="badge">{t('admin.adminBadge')}</span>}
                                                {report.reportedBlocked && <span className="badge danger">{t('admin.blockedBadge')}</span>}
                                            </ReportAccount>
                                        </dd>
                                        <dt>{t('admin.reportListing')}</dt>
                                        <dd>
                                            {report.carId
                                                ? <Link to={carPath({id: report.carId})}>{report.carTitle}</Link>
                                                : report.carTitle
                                                    ? <span className="muted">{t('admin.reportCarDeleted', {car: report.carTitle})}</span>
                                                    : <span className="muted">{t('admin.reportWholeSeller')}</span>}
                                        </dd>
                                    </dl>
                                    {report.description && <blockquote className="report-description">{report.description}</blockquote>}
                                    {report.handledAt && (
                                        <span className="admin-row-meta">
                                            {t(report.status === 'RESOLVED' ? 'admin.reportResolvedBy' : 'admin.reportDismissedBy', {
                                                name: report.handledByUsername ?? t('admin.reportDeletedAccount'),
                                                date: formatDate(report.handledAt),
                                            })}
                                        </span>
                                    )}
                                </div>
                                <div className="admin-row-actions report-actions">
                                    {report.status === 'OPEN' && (
                                        <>
                                            <button type="button" className="button small" disabled={busy}
                                                    onClick={() => handle(report, 'resolve')}>
                                                {t('admin.resolve')}
                                            </button>
                                            <button type="button" className="button small secondary" disabled={busy}
                                                    onClick={() => handle(report, 'dismiss')}>
                                                {t('admin.dismiss')}
                                            </button>
                                        </>
                                    )}
                                    {report.carId && (
                                        <PhotosToggle count={photos.length} open={photosOpen}
                                                      onToggle={() => setOpenPhotosId(photosOpen ? null : report.id)}/>
                                    )}
                                    {report.reportedBlocked ? (
                                        <button type="button" className="button small secondary" disabled={busy}
                                                onClick={() => setBlocked(report, false)}>
                                            {t('admin.unblock')}
                                        </button>
                                    ) : report.reportedRole !== 'ADMIN' && (
                                        <button type="button" className="button small danger" disabled={busy}
                                                onClick={() => setBlocked(report, true)}>
                                            {t('admin.block')}
                                        </button>
                                    )}
                                </div>
                                {photosOpen && (
                                    <div className="admin-row-extra">
                                        <AdminPhotos carId={report.carId} carName={report.carTitle} photos={photos}
                                                     onDeleted={reload}/>
                                    </div>
                                )}
                            </li>
                        );
                    })}
                </ul>
                <Pagination page={page} totalPages={data.totalPages} onChange={setPage} scrollTo={listTop}/>
            </>
        );
    }

    return (
        <section aria-label={t('admin.reports')}>
            <div className="report-filters" role="group" aria-label={t('admin.reportFilter')}>
                {REPORT_FILTERS.map(value => (
                    <button key={value} type="button" aria-pressed={status === value}
                            className={`filter-pill ${status === value ? 'active' : ''}`} onClick={() => chooseStatus(value)}>
                        {t(`admin.reportFilter.${value}`)}
                    </button>
                ))}
            </div>
            <p className="admin-count" ref={listTop}>
                {data && t('admin.reportsCount', {count: data.totalItems, number: formatNumber(data.totalItems)})}
            </p>
            {list}
        </section>
    );
}

// The admin page: the numbers at the top, then Listings, Users and Reports. Only admins reach it (see App.jsx);
// the API checks that too, for every request.
export default function AdminPage() {
    const {t} = useLanguage();
    const {api} = useSession();
    const {tab = 'listings'} = useParams();
    useTitle('title.admin');
    const stats = useLoad(() => api('GET', '/api/admin/stats'));
    const reloadStats = stats.reload;

    // Something changed: the numbers on top, and the open-reports count in the top bar
    const onChange = useCallback(() => {
        reloadStats();
        window.dispatchEvent(new Event(ADMIN_CHANGED));
    }, [reloadStats]);

    if (!TABS.some(candidate => candidate.id === tab)) {
        return <Navigate to="/admin" replace/>;
    }

    const openReports = stats.data?.openReports ?? 0;
    let content;
    if (tab === 'users') {
        content = <UsersTab key="users" onChange={onChange}/>;
    } else if (tab === 'reports') {
        content = <ReportsTab key="reports" onChange={onChange}/>;
    } else {
        content = <ListingsTab key="listings" onChange={onChange}/>;
    }

    return (
        <>
            <PageHeader eyebrow={t('admin.eyebrow')} title={t('admin.title')}/>
            {stats.error ? <LoadError error={stats.error}/> : <Stats stats={stats.data}/>}
            <nav className="admin-tabs" aria-label={t('admin.tabs')}>
                {TABS.map(({id, path, label}) => (
                    <NavLink key={id} to={path} end>
                        {t(label)}
                        {id === 'reports' && openReports > 0 && (
                            <span className="count-badge" title={t('nav.openReports', {count: openReports})}>
                                <span aria-hidden="true">{openReports > 99 ? '99+' : openReports}</span>
                                <span className="visually-hidden">{t('nav.openReports', {count: openReports})}</span>
                            </span>
                        )}
                    </NavLink>
                ))}
            </nav>
            {content}
        </>
    );
}
