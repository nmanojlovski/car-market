import {Link, useNavigate, useSearchParams} from 'react-router-dom';
import {request} from '../api.js';
import {Form, SubmitButton} from '../components/Form.jsx';
import NewPasswordFields from '../components/NewPasswordFields.jsx';
import {PageHeader} from '../components/PageParts.jsx';
import {useToast} from '../components/Toast.jsx';
import {useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {passwordProblem} from '../password.js';
import {useSession} from '../session/SessionContext.jsx';

// The page the "new password" link opens. After saving, everyone logs in again with the new password, which
// also ends this tab's login if it had the old one.
export default function ResetPasswordPage() {
    const {t} = useLanguage();
    const {session, logout} = useSession();
    const toast = useToast();
    const navigate = useNavigate();
    const [searchParams] = useSearchParams();
    const token = searchParams.get('token') ?? '';
    useTitle('title.resetPassword');

    // Sent without the login, which may still hold the old password
    async function handleSubmit({password, repeat}) {
        const problem = passwordProblem(password, repeat);
        if (problem) {
            throw new Error(t(problem));
        }
        await request('POST', '/api/accounts/reset-password', {token, password}, null);
        if (session) {
            logout();
        }
        toast(t('reset.done'));
        navigate('/login', {replace: true});
    }

    if (!token) {
        return (
            <>
                <PageHeader title={t('reset.title')}/>
                <div className="notice error">{t('reset.noToken')}</div>
                <p className="page-actions">
                    <Link className="button secondary" to="/forgot-password">{t('reset.newLink')}</Link>
                </p>
            </>
        );
    }

    return (
        <>
            <PageHeader title={t('reset.title')}/>
            <Form className="form" onSubmit={handleSubmit}>
                <NewPasswordFields label={t('reset.password')} repeatLabel={t('reset.repeat')} autoFocus/>
                <div className="form-actions">
                    <SubmitButton>{t('reset.submit')}</SubmitButton>
                    <Link className="text-link" to="/forgot-password">{t('reset.newLink')}</Link>
                </div>
            </Form>
        </>
    );
}
