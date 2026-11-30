import {useEffect, useRef, useState} from 'react';
import {Link} from 'react-router-dom';
import CarCard from '../components/CarCard.jsx';
import CarForm from '../components/CarForm.jsx';
import {LoadError, Loading, PageHeader} from '../components/PageParts.jsx';
import {useToast} from '../components/Toast.jsx';
import {useLoad, useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {useSession} from '../session/SessionContext.jsx';

// The cars you are selling: list a new one, edit or delete your listings
export default function MyCarsPage() {
    const {t, describeError} = useLanguage();
    const {api, refreshAccount} = useSession();
    const toast = useToast();
    // undefined: no form open, null: listing a new car, a car: editing that car
    const [editing, setEditing] = useState(undefined);
    const [deletingId, setDeletingId] = useState(null);
    const formSlot = useRef(null);
    useTitle('title.myCars');

    const {data, error, reload} = useLoad(async () => {
        const account = await refreshAccount();
        if (!account.customerId) {
            return {hasProfile: false, cars: []};
        }
        const cars = await api('GET', '/api/cars');
        return {hasProfile: true, cars: cars.filter(car => car.customerId === account.customerId)};
    });

    // Scroll an opened form just below the sticky top bar instead of underneath it
    useEffect(() => {
        if (editing !== undefined && formSlot.current) {
            const topbarHeight = document.querySelector('.topbar').offsetHeight;
            const top = formSlot.current.getBoundingClientRect().top + window.scrollY - topbarHeight - 16;
            window.scrollTo({top, behavior: 'smooth'});
        }
    }, [editing]);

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
                <div className="empty">
                    <p>{t('myCars.needProfile')}</p>
                    <Link className="button" to="/profile">{t('myCars.createProfile')}</Link>
                </div>
            </>
        );
    }

    async function saveCar(values) {
        if (editing) {
            await api('PUT', `/api/cars/${editing.id}`, values);
            toast(t('myCars.updated'));
        } else {
            await api('POST', '/api/cars', values);
            toast(t('myCars.listed'));
        }
        setEditing(undefined);
        reload();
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
                intro={t('myCars.summary', {count: cars.length})}
                action={<button type="button" className="button" onClick={() => setEditing(null)}>{t('myCars.add')}</button>}/>
            <div ref={formSlot}>
                {editing !== undefined && (
                    <>
                        <CarForm key={editing?.id ?? 'new'} car={editing} onSubmit={saveCar}
                                 onCancel={() => setEditing(undefined)}/>
                        <div style={{height: 24}}/>
                    </>
                )}
            </div>
            {cars.length ? (
                <div className="car-grid">
                    {cars.map(car => (
                        <CarCard key={car.id} car={car} actions={
                            <>
                                <button type="button" className="button small" onClick={() => setEditing(car)}>
                                    {t('edit')}
                                </button>
                                <button type="button" className="button small secondary" disabled={deletingId === car.id}
                                        onClick={() => deleteCar(car)}>
                                    {t('delete')}
                                </button>
                            </>
                        }/>
                    ))}
                </div>
            ) : (
                <div className="empty"><p>{t('myCars.empty')}</p></div>
            )}
        </>
    );
}
