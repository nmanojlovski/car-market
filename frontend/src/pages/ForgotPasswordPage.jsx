import {useState} from 'react';
import {Link} from 'react-router-dom';
import {request} from '../api.js';
import Field from '../components/Field.jsx';
import {Form, SubmitButton} from '../components/Form.jsx';
import {useHumanCheck} from '../components/HumanCheck.jsx';
import {PageHeader} from '../components/PageParts.jsx';
import {useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';

// Asks for a link to choose a new password. The answer is the same whether or not the email has an account,
// so nobody can use this page to find out who has signed up.
export default function ForgotPasswordPage() {
    const {t} = useLanguage();
    const [sent, setSent] = useState(false);
    const humanCheck = useHumanCheck();
    useTitle('title.forgotPassword');

    async function handleSubmit({email}) {
        try {
            await request('POST', '/api/accounts/forgot-password', {email: email.trim()}, null, humanCheck.headers);
        } finally {
            // Each answer from the "are you human" check works once: a new one for the next try
            humanCheck.reset();
        }
        setSent(true);
    }

    return (
        <>
            <PageHeader title={t('forgot.title')} intro={sent ? null : t('forgot.intro')}/>
            {sent ? (
                <>
                    <div className="notice success">{t('forgot.sent')}</div>
                    <p className="page-actions">
                        <Link className="button secondary" to="/login">{t('forgot.back')}</Link>
                    </p>
                </>
            ) : (
                <Form className="form" onSubmit={handleSubmit}>
                    <Field label={t('signup.email')}>
                        <input name="email" type="email" required maxLength={254} autoComplete="email" autoFocus/>
                    </Field>
                    {humanCheck.widget}
                    <div className="form-actions">
                        <SubmitButton disabled={!humanCheck.ready}>{t('forgot.submit')}</SubmitButton>
                        <Link className="text-link" to="/login">{t('forgot.back')}</Link>
                    </div>
                </Form>
            )}
        </>
    );
}
