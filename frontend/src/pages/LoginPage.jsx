import {Link, useNavigate} from 'react-router-dom';
import Field from '../components/Field.jsx';
import {Form, SubmitButton} from '../components/Form.jsx';
import {PageHeader} from '../components/PageParts.jsx';
import {useToast} from '../components/Toast.jsx';
import {useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {useSession} from '../session/SessionContext.jsx';

export default function LoginPage() {
    const {t} = useLanguage();
    const {login} = useSession();
    const toast = useToast();
    const navigate = useNavigate();
    useTitle('title.login');

    async function handleLogin({username, password}) {
        const account = await login(username, password);
        toast(t('login.welcome', {name: account.username}));
        navigate('/cars');
    }

    return (
        <>
            <PageHeader title={t('login.title')}/>
            <Form className="form" onSubmit={handleLogin}>
                <Field label={t('login.username')}>
                    <input name="username" required autoComplete="username" autoFocus/>
                </Field>
                <Field label={t('login.password')}>
                    <input name="password" type="password" required autoComplete="current-password"/>
                </Field>
                <div className="form-actions">
                    <SubmitButton>{t('login.submit')}</SubmitButton>
                    <span className="muted">{t('login.noAccount')}<Link to="/signup">{t('login.signupLink')}</Link></span>
                </div>
            </Form>
        </>
    );
}
