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

    // Straight to the home page, the same one visitors see
    async function handleLogin({login: usernameOrEmail, password, remember}) {
        const account = await login(usernameOrEmail.trim(), password, remember === 'on');
        toast(t('login.welcome', {name: account.username}));
        navigate('/');
    }

    return (
        <>
            <PageHeader title={t('login.title')}/>
            <Form className="form" onSubmit={handleLogin}>
                <Field label={t('login.usernameOrEmail')}>
                    <input name="login" required autoComplete="username" autoCapitalize="none" spellCheck={false}
                           autoFocus/>
                </Field>
                <Field label={t('login.password')}>
                    <input name="password" type="password" required autoComplete="current-password"/>
                </Field>
                {/* Ticked by default: most people log in on their own phone or computer */}
                <div className="terms-check">
                    <input id="remember" name="remember" type="checkbox" defaultChecked/>
                    <label htmlFor="remember">{t('login.remember')}</label>
                </div>
                <Link className="text-link forgot-link" to="/forgot-password">{t('login.forgot')}</Link>
                <div className="form-actions">
                    <SubmitButton>{t('login.submit')}</SubmitButton>
                    <span className="muted">{t('login.noAccount')}<Link to="/signup">{t('login.signupLink')}</Link></span>
                </div>
            </Form>
        </>
    );
}
