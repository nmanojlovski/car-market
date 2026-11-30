import {Link} from 'react-router-dom';
import CarCard from '../components/CarCard.jsx';
import {LoadError, Loading, PageHeader} from '../components/PageParts.jsx';
import {useLoad, useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {useSession} from '../session/SessionContext.jsx';

// Every car for sale, newest first, with who is selling it
export default function CarsPage() {
    const {t} = useLanguage();
    const {api} = useSession();
    useTitle('title.cars');

    const {data, error} = useLoad(async () => {
        const [cars, customers] = await Promise.all([api('GET', '/api/cars'), api('GET', '/api/customers')]);
        return {
            cars: [...cars].sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt)),
            sellers: new Map(customers.map(customer => [customer.id, customer])),
        };
    });

    if (error) {
        return <LoadError error={error}/>;
    }
    if (!data) {
        return <Loading/>;
    }

    const {cars, sellers} = data;
    const sellerCount = new Set(cars.map(car => car.customerId)).size;

    return (
        <>
            <PageHeader
                eyebrow={t('cars.eyebrow')}
                title={t('cars.title')}
                intro={t('cars.summary', {cars: cars.length, sellers: sellerCount})}
                action={<Link className="button" to="/my-cars">{t('cars.sell')}</Link>}/>
            {cars.length ? (
                <div className="car-grid">
                    {cars.map(car => <CarCard key={car.id} car={car} seller={sellers.get(car.customerId)}/>)}
                </div>
            ) : (
                <div className="empty">
                    <p>{t('cars.empty')}</p>
                    <Link className="button" to="/my-cars">{t('cars.listFirst')}</Link>
                </div>
            )}
        </>
    );
}
