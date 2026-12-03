import {useState} from 'react';
import {Link, useNavigate, useSearchParams} from 'react-router-dom';
import {request} from '../api.js';
import {PageHeader} from '../components/PageParts.jsx';
import {useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {useSession} from '../session/SessionContext.jsx';

// The page the "confirm your email" link opens. It confirms only when the button is pressed: mail apps and
// virus scanners open links in emails by themselves, and that must not count as the user confirming.
export default function VerifyEmailPage() {
    const {t, describeError} = useLanguage();
    const {session, refreshAccount} = useSession();
    const [searchParams] = useSearchParams();
    const navigate = useNavigate();
    // Kept here, because the token is taken out of the address once it has been used
    const [token] = useState(() => searchParams.get('token') ?? '');
    const [state, setState] = useState({status: 'ready'});
    useTitle('title.verifyEmail');

    // Sent without the login: the link works the same logged in or not
    async function confirm() {
        setState({status: 'busy'});
        try {
            const result = await request('POST', '/api/accounts/verify-email', {token}, null);
            setState({status: 'done', alreadyVerified: result.alreadyVerified});
            if (session) {
                refreshAccount().catch(() => {
                });
            }
        } catch (error) {
            setState({status: 'failed', error});
        }
        navigate('/verify-email', {replace: true});
    }

    if (!token) {
        return (
            <>
                <PageHeader title={t('verify.title')}/>
                <div className="notice error">{t('verify.noToken')}</div>
            </>
        );
    }

    if (state.status === 'done') {
        return (
            <>
                <PageHeader title={t('verify.title')}/>
                <div className="notice success">{t(state.alreadyVerified ? 'verify.already' : 'verify.done')}</div>
                <p className="page-actions">
                    {session
                        ? <Link className="button" to="/settings">{t('verify.toSettings')}</Link>
                        : <Link className="button" to="/login">{t('verify.toLogin')}</Link>}
                </p>
            </>
        );
    }

    if (state.status === 'failed') {
        return (
            <>
                <PageHeader title={t('verify.title')}/>
                <div className="notice error">{describeError(state.error)}</div>
                <p className="muted page-note">{t('verify.failedHint')}</p>
                <p className="page-actions">
                    {session
                        ? <Link className="button secondary" to="/">{t('notFound.home')}</Link>
                        : <Link className="button secondary" to="/signup">{t('verify.signupAgain')}</Link>}
                </p>
            </>
        );
    }

    return (
        <>
            <PageHeader title={t('verify.title')} intro={t('verify.intro')}/>
            <p className="page-actions">
                <button type="button" className="button" disabled={state.status === 'busy'} onClick={confirm}>
                    {t('verify.submit')}
                </button>
            </p>
        </>
    );
}
