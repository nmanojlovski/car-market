import {Link, useNavigate} from 'react-router-dom';
import {request} from '../api.js';
import Field from '../components/Field.jsx';
import {Form, SubmitButton} from '../components/Form.jsx';
import {PageHeader} from '../components/PageParts.jsx';
import {useToast} from '../components/Toast.jsx';
import {useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {useSession} from '../session/SessionContext.jsx';

export default function SignupPage() {
    const {t} = useLanguage();
    const {login} = useSession();
    const toast = useToast();
    const navigate = useNavigate();
    useTitle('title.signup');

    async function handleSignup({username, email, password}) {
        await request('POST', '/api/accounts', {username, email, password}, null);
        await login(username, password);
        toast(t('signup.done'));
        navigate('/cars');
    }

    return (
        <>
            <PageHeader title={t('signup.title')}/>
            <Form className="form" onSubmit={handleSignup}>
                <Field label={t('login.username')}>
                    <input name="username" required maxLength={40} autoComplete="username" autoFocus/>
                </Field>
                <Field label={t('signup.email')}>
                    <input name="email" type="email" required maxLength={40} autoComplete="email"/>
                </Field>
                <Field label={t('login.password')}>
                    <input name="password" type="password" required maxLength={72} autoComplete="new-password"/>
                </Field>
                <div className="form-actions">
                    <SubmitButton>{t('signup.submit')}</SubmitButton>
                    <span className="muted">{t('signup.haveAccount')}<Link to="/login">{t('signup.loginLink')}</Link></span>
                </div>
            </Form>
        </>
    );
}
