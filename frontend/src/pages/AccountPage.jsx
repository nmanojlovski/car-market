import {useState} from 'react';
import DangerZone from '../components/DangerZone.jsx';
import Field from '../components/Field.jsx';
import {Form, SubmitButton} from '../components/Form.jsx';
import {LoadError, Loading, PageHeader} from '../components/PageParts.jsx';
import {useToast} from '../components/Toast.jsx';
import {useLoad, useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {useSession} from '../session/SessionContext.jsx';

// Change your username, email or password, or delete the account
export default function AccountPage() {
    const {t, formatDate} = useLanguage();
    const {session, setSession, api, refreshAccount, logout} = useSession();
    const toast = useToast();
    // Bumped after saving, so the form starts fresh (and the password field empties)
    const [formVersion, setFormVersion] = useState(0);
    useTitle('title.account');

    const {data, error} = useLoad(async () => ({account: await refreshAccount()}));

    if (error) {
        return <LoadError error={error}/>;
    }
    if (!data || !session) {
        return <Loading/>;
    }

    // Read from the session rather than the loaded data, so a change shows straight after saving
    const account = session.account;

    async function saveAccount({username, email, password}) {
        const updated = await api('PUT', `/api/accounts/${account.id}`, {username, email, password});
        setSession({username, password, account: updated});
        toast(t('account.updated'));
        setFormVersion(version => version + 1);
    }

    return (
        <>
            <PageHeader title={t('account.title')} intro={t('account.since', {date: formatDate(account.createdAt)})}/>
            <Form key={formVersion} className="form" onSubmit={saveAccount}>
                <Field label={t('login.username')}>
                    <input name="username" required maxLength={40} autoComplete="username" defaultValue={account.username}/>
                </Field>
                <Field label={t('signup.email')}>
                    <input name="email" type="email" required maxLength={40} autoComplete="email" defaultValue={account.email}/>
                </Field>
                <Field label={t('login.password')} hint={t('account.passwordHint')}>
                    <input name="password" type="password" required maxLength={72} autoComplete="new-password"/>
                </Field>
                <div className="form-actions">
                    <SubmitButton>{t('saveChanges')}</SubmitButton>
                </div>
            </Form>
            <DangerZone
                title={t('account.deleteTitle')}
                text={t('account.deleteText')}
                buttonLabel={t('account.deleteButton')}
                confirmText={t('account.deleteConfirm')}
                onConfirm={async () => {
                    await api('DELETE', `/api/accounts/${account.id}`);
                    toast(t('account.deleted'));
                    logout();
                }}/>
        </>
    );
}
