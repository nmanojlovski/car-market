import {useEffect, useRef, useState} from 'react';
import {Link, useSearchParams} from 'react-router-dom';
import CarCard from '../components/CarCard.jsx';
import CarForm from '../components/CarForm.jsx';
import Pagination, {usePageParam, useStayWithinPages} from '../components/Pagination.jsx';
import {LoadError, Loading, PageHeader} from '../components/PageParts.jsx';
import {useToast} from '../components/Toast.jsx';
import {useLoad, useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {useSession} from '../session/SessionContext.jsx';

// The cars you are selling: list a new one, edit or delete your listings
export default function MyCarsPage() {
    const {t, describeError} = useLanguage();
    const {session, api, refreshAccount} = useSession();
    const toast = useToast();
    // undefined: no form open, null: listing a new car, a car: editing that car
    const [editing, setEditing] = useState(undefined);
    const [deletingId, setDeletingId] = useState(null);
    const formSlot = useRef(null);
    const listTop = useRef(null);
    const [page, setPage] = usePageParam();
    useTitle('title.myCars');

    const {data, error, reload} = useLoad(async () => {
        const account = await refreshAccount();
        if (!account.customerId) {
            return {hasProfile: false, cars: [], totalItems: 0, totalPages: 0};
        }
        const result = await api('GET', `/api/cars?sellerId=${encodeURIComponent(account.customerId)}&page=${page - 1}`);
        return {hasProfile: true, customerId: account.customerId, cars: result.items, page: result.page,
            totalItems: result.totalItems, totalPages: result.totalPages};
    }, [page]);
    useStayWithinPages(data?.hasProfile ? data : null, page, setPage);

    // "Edit listing" on a car's page links here with ?edit=<car id>, and "List a car" on the home page with
    // ?new=1: open that form
    const [searchParams, setSearchParams] = useSearchParams();
    const editId = searchParams.get('edit');
    const listNew = searchParams.has('new');
    // "Promote" opens the form at the services (?promote=1 from a car's page)
    const [promoting, setPromoting] = useState(false);
    const promoteParam = searchParams.has('promote');
    useEffect(() => {
        if (!(editId || listNew) || !data) {
            return;
        }
        setSearchParams({}, {replace: true});
        setPromoting(promoteParam);
        if (listNew) {
            setEditing(null);
            return;
        }
        // The car may be on another page of the list; then fetch it on its own, and open it only if it's yours
        const car = data.cars.find(candidate => candidate.id === editId);
        if (car) {
            setEditing(car);
        } else {
            api('GET', `/api/cars/${editId}`).then(found => {
                if (found.customerId === data.customerId) {
                    setEditing(found);
                }
            }, () => {
            });
        }
    }, [editId, listNew, promoteParam, data, setSearchParams, api]);

    // Scroll an opened form (or its services, for "Promote") just below the sticky top bar instead of underneath it
    useEffect(() => {
        const target = promoting ? document.getElementById('promote') : formSlot.current;
        if (editing !== undefined && target) {
            const topbarHeight = document.querySelector('.topbar').offsetHeight;
            const top = target.getBoundingClientRect().top + window.scrollY - topbarHeight - 16;
            window.scrollTo({top, behavior: 'smooth'});
        }
    }, [editing, promoting]);

    if (error) {
        return <LoadError error={error}/>;
    }
    if (!data) {
        return <Loading/>;
    }

    if (!data.hasProfile) {
        return (
            <>
                <PageHeader title={t('myCars.title')}/>
                {session?.account?.emailVerified === false ? (
                    // Selling needs a confirmed email; the bar at the top sends a new link
                    <div className="empty">
                        <p>{t('verify.toSell')}</p>
                        <button type="button" className="button" disabled>{t('myCars.createProfile')}</button>
                    </div>
                ) : (
                    <div className="empty">
                        <p>{t('myCars.needProfile')}</p>
                        <Link className="button" to="/settings">{t('myCars.createProfile')}</Link>
                    </div>
                )}
            </>
        );
    }

    // Saves the car's details and photo changes in one request, so either all of it is saved or none of it
    // (an error then shows above the form, which stays open). Then turns on the services ticked in the form.
    async function saveCar(values, photos, promotions) {
        const form = new FormData();
        form.append('car', new Blob([JSON.stringify(values)], {type: 'application/json'}));
        photos.removedPhotoIds.forEach(photoId => form.append('removePhotoIds', photoId));
        photos.newPhotos.forEach((blob, index) => form.append('files', blob, `photo-${index + 1}.jpg`));
        const saved = editing
            ? await api('PUT', `/api/cars/${editing.id}`, form)
            : await api('POST', '/api/cars', form);
        const promote = promotions.highlighted || promotions.sponsored;
        if (promote) {
            await api('POST', `/api/cars/${saved.id}/promotions`, promotions);
        }
        toast(promote ? t('myCars.promoted') : editing ? t('myCars.updated') : t('myCars.listed'));
        setPromoting(false);
        const listedNew = !editing;
        setEditing(undefined);
        // A new car is the newest, so it is at the top of page 1
        if (listedNew && page > 1) {
            setPage(1);
        } else {
            reload();
        }
    }

    async function deleteCar(car) {
        if (!window.confirm(t('myCars.deleteConfirm', {car: `${car.brand} ${car.model}`}))) {
            return;
        }
        setDeletingId(car.id);
        try {
            await api('DELETE', `/api/cars/${car.id}`);
            toast(t('myCars.deleted'));
            reload();
        } catch (caught) {
            if (!caught.lostLogin) {
                toast(describeError(caught));
            }
        } finally {
            setDeletingId(null);
        }
    }

    const {cars} = data;
    return (
        <>
            <PageHeader
                title={t('myCars.title')}
                intro={t('myCars.summary', {count: data.totalItems})}
                action={<button type="button" className="button" onClick={() => setEditing(null)}>{t('myCars.add')}</button>}/>
            <div ref={formSlot}>
                {editing !== undefined && (
                    <>
                        <CarForm key={editing?.id ?? 'new'} car={editing} onSubmit={saveCar}
                                 onCancel={() => {
                                     setEditing(undefined);
                                     setPromoting(false);
                                 }}/>
                        <div style={{height: 24}}/>
                    </>
                )}
            </div>
            {cars.length ? (
                <>
                    <div className="car-grid" ref={listTop}>
                        {cars.map(car => (
                            <CarCard key={car.id} car={car} actions={
                                <>
                                    <button type="button" className="button small" onClick={() => {
                                        setPromoting(false);
                                        setEditing(car);
                                    }}>
                                        {t('edit')}
                                    </button>
                                    <button type="button" className="button small secondary" onClick={() => {
                                        setPromoting(true);
                                        setEditing(car);
                                    }}>
                                        {t('myCars.promote')}
                                    </button>
                                    <button type="button" className="button small secondary" disabled={deletingId === car.id}
                                            onClick={() => deleteCar(car)}>
                                        {t('delete')}
                                    </button>
                                </>
                            }/>
                        ))}
                    </div>
                    <Pagination page={page} totalPages={data.totalPages} onChange={setPage} scrollTo={listTop}/>
                </>
            ) : (
                <div className="empty"><p>{t('myCars.empty')}</p></div>
            )}
        </>
    );
}
