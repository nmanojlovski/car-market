import {useEffect, useRef, useState} from 'react';
import {useNavigate} from 'react-router-dom';
import {REPORT_REASONS} from '../constants.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {useSession} from '../session/SessionContext.jsx';
import Field from './Field.jsx';
import {Form, SubmitButton} from './Form.jsx';
import {useToast} from './Toast.jsx';

function FlagIcon() {
    return (
        <svg viewBox="0 0 24 24" width="15" height="15" aria-hidden="true" fill="none" stroke="currentColor"
             strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M5 21V4M5 4h11l-2 4 2 4H5"/>
        </svg>
    );
}

// The window asking why: a reason (required) and what is wrong in the user's words (required for "something
// else"). It is a real <dialog>, so Esc closes it and the page behind can't be clicked while it is open.
function ReportDialog({target, title, onClose}) {
    const {t} = useLanguage();
    const {api} = useSession();
    const toast = useToast();
    const dialogRef = useRef(null);
    const [reason, setReason] = useState('');

    useEffect(() => {
        const dialog = dialogRef.current;
        if (!dialog.open) {
            dialog.showModal();
        }
    }, []);

    async function send(values) {
        await api('POST', '/api/reports', {...target, reason: values.reason, description: values.description.trim() || null});
        toast(t('report.sent'));
        onClose();
    }

    return (
        <dialog ref={dialogRef} className="dialog" aria-labelledby="report-title" onClose={onClose}
                onClick={event => event.target === dialogRef.current && onClose()}>
            <Form className="form report-form" onSubmit={send}>
                <h2 id="report-title">{title}</h2>
                <p className="muted report-intro">{t('report.intro')}</p>
                <fieldset className="report-reasons">
                    <legend className="field-label">
                        {t('report.reason')}<span className="required-mark" aria-hidden="true">*</span>
                    </legend>
                    {REPORT_REASONS.map(value => (
                        <label key={value} className={`report-reason ${reason === value ? 'chosen' : ''}`}>
                            <input type="radio" name="reason" value={value} required checked={reason === value}
                                   onChange={() => setReason(value)}/>
                            <span>{t(`report.reason.${value}`)}</span>
                        </label>
                    ))}
                </fieldset>
                <Field label={t('report.description')} required={reason === 'OTHER'}
                       hint={t(reason === 'OTHER' ? 'report.descriptionNeeded' : 'report.descriptionHint')}>
                    <textarea name="description" maxLength={1000} rows={4} required={reason === 'OTHER'}/>
                </Field>
                <div className="form-actions">
                    <SubmitButton>{t('report.send')}</SubmitButton>
                    <button type="button" className="button secondary" onClick={onClose}>{t('cancel')}</button>
                </div>
            </Form>
        </dialog>
    );
}

// "Report" on a car's page or a seller's page. target is {carId} or {sellerId}. Visitors are sent to log in
// first, since only logged-in users can report.
export default function ReportButton({target, label, title}) {
    const {session} = useSession();
    const {t} = useLanguage();
    const toast = useToast();
    const navigate = useNavigate();
    const [open, setOpen] = useState(false);
    // Reporting needs a confirmed email; the button stays visible but says so instead of opening the dialog
    const unconfirmed = session?.account?.emailVerified === false;

    function start() {
        if (!session) {
            toast(t('report.loginFirst'));
            navigate('/login');
            return;
        }
        if (unconfirmed) {
            toast(t('verify.toReport'));
            return;
        }
        setOpen(true);
    }

    return (
        <>
            <button type="button" className="link-button report-button" onClick={start}
                    aria-disabled={unconfirmed || undefined} title={unconfirmed ? t('verify.toReport') : undefined}>
                <FlagIcon/>{label}
            </button>
            {open && <ReportDialog target={target} title={title} onClose={() => setOpen(false)}/>}
        </>
    );
}
