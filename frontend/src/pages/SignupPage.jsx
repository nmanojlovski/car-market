import {Link, useNavigate} from 'react-router-dom';
import {request} from '../api.js';
import Field from '../components/Field.jsx';
import {Form, SubmitButton} from '../components/Form.jsx';
import {useHumanCheck} from '../components/HumanCheck.jsx';
import NewPasswordFields from '../components/NewPasswordFields.jsx';
import {PageHeader} from '../components/PageParts.jsx';
import {useToast} from '../components/Toast.jsx';
import {useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {passwordProblem} from '../password.js';
import {useSession} from '../session/SessionContext.jsx';

export default function SignupPage() {
    const {t} = useLanguage();
    const {login} = useSession();
    const toast = useToast();
    const navigate = useNavigate();
    const humanCheck = useHumanCheck();
    useTitle('title.signup');

    async function handleSignup({username, email, password, repeat, terms}) {
        const problem = passwordProblem(password, repeat);
        if (problem) {
            throw new Error(t(problem));
        }
        let account;
        try {
            account = await request('POST', '/api/accounts', {username, email, password, termsAccepted: terms === 'on'},
                humanCheck.headers);
        } finally {
            // Each answer from the "are you human" check works once: a new one for the next try
            humanCheck.reset();
        }
        await login(username, password, true);
        // The bar above every page keeps reminding them until the email is confirmed
        toast(t('signup.checkEmail', {email: account.email}));
        navigate('/');
    }

    return (
        <>
            <PageHeader title={t('signup.title')}/>
            <Form className="form" onSubmit={handleSignup}>
                <Field label={t('login.username')}>
                    <input name="username" required maxLength={40} autoComplete="username" autoFocus/>
                </Field>
                <Field label={t('signup.email')}>
                    <input name="email" type="email" required maxLength={254} autoComplete="email"/>
                </Field>
                <NewPasswordFields label={t('login.password')} repeatLabel={t('password.again')}/>
                {/* Not a <Field>, which is one big label: the links inside must be clickable */}
                <div className="terms-check full">
                    <input id="terms" name="terms" type="checkbox" required/>
                    <label htmlFor="terms">
                        {t('signup.acceptPrefix')}
                        <Link to="/terms" target="_blank">{t('legal.terms')}</Link>
                        {t('signup.acceptAnd')}
                        <Link to="/privacy" target="_blank">{t('legal.privacy')}</Link>
                        <span className="required-mark" aria-hidden="true">*</span>
                    </label>
                </div>
                {humanCheck.widget}
                <div className="form-actions">
                    <SubmitButton disabled={!humanCheck.ready}>{t('signup.submit')}</SubmitButton>
                    <span className="muted">{t('signup.haveAccount')}<Link to="/login">{t('signup.loginLink')}</Link></span>
                </div>
            </Form>
        </>
    );
}
