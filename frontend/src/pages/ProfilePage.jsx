import {useNavigate} from 'react-router-dom';
import CustomerForm from '../components/CustomerForm.jsx';
import DangerZone from '../components/DangerZone.jsx';
import {LoadError, Loading, PageHeader} from '../components/PageParts.jsx';
import {useToast} from '../components/Toast.jsx';
import {useLoad, useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {useSession} from '../session/SessionContext.jsx';

// The seller profile buyers see next to your cars: create it, change it, or delete it
export default function ProfilePage() {
    const {t} = useLanguage();
    const {api, refreshAccount} = useSession();
    const toast = useToast();
    const navigate = useNavigate();
    useTitle('title.profile');

    const {data, error, reload} = useLoad(async () => {
        const account = await refreshAccount();
        const customer = account.customerId ? await api('GET', `/api/customers/${account.customerId}`) : null;
        return {customer};
    });

    if (error) {
        return <LoadError error={error}/>;
    }
    if (!data) {
        return <Loading/>;
    }

    const {customer} = data;

    if (!customer) {
        return (
            <>
                <PageHeader title={t('profile.title')} intro={t('profile.introNew')}/>
                <CustomerForm key="new" submitLabel={t('profile.create')} onSubmit={async values => {
                    await api('POST', '/api/customers', values);
                    await refreshAccount();
                    toast(t('profile.created'));
                    navigate('/my-cars');
                }}/>
            </>
        );
    }

    return (
        <>
            <PageHeader title={t('profile.title')} intro={t('profile.intro')}/>
            <CustomerForm key={customer.id} customer={customer} submitLabel={t('saveChanges')} onSubmit={async values => {
                await api('PUT', `/api/customers/${customer.id}`, values);
                toast(t('profile.saved'));
                reload();
            }}/>
            <DangerZone
                title={t('profile.deleteTitle')}
                text={t('profile.deleteText')}
                buttonLabel={t('profile.deleteButton')}
                confirmText={t('profile.deleteConfirm')}
                onConfirm={async () => {
                    await api('DELETE', `/api/customers/${customer.id}`);
                    await refreshAccount();
                    toast(t('profile.deleted'));
                    reload();
                }}/>
        </>
    );
}
