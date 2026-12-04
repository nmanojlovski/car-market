import {useState} from 'react';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {shrinkLogo} from '../photos.js';
import {useSession} from '../session/SessionContext.jsx';
import {useToast} from './Toast.jsx';

// A company's logo right beside its name. Nothing for sellers without one. The name is always next to it,
// so the picture needs no text of its own.
export function SellerLogo({url, large = false}) {
    if (!url) {
        return null;
    }
    return <img className={`seller-logo ${large ? 'large' : ''}`} src={url} alt="" loading="lazy" decoding="async"/>;
}

// In settings, for companies: add, replace or remove the logo. Saved as soon as it is chosen, apart from the
// profile form below it. onChange reloads the profile, which then has the new logoUrl.
export function LogoEditor({customer, onChange}) {
    const {t, describeError} = useLanguage();
    const {api} = useSession();
    const toast = useToast();
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState(null);

    async function save(change) {
        setBusy(true);
        setError(null);
        try {
            await change();
            onChange();
        } catch (failure) {
            setError(failure.unreadable ? failure.message : describeError(failure));
        } finally {
            setBusy(false);
        }
    }

    function upload(event) {
        const file = event.target.files[0];
        // Cleared, so that choosing the same file again (after an error, say) still counts as a choice
        event.target.value = '';
        if (!file) {
            return;
        }
        save(async () => {
            let image;
            try {
                image = await shrinkLogo(file);
            } catch {
                throw Object.assign(new Error(t('logo.unreadable', {name: file.name})), {unreadable: true});
            }
            const form = new FormData();
            form.append('file', image, image.type === 'image/webp' ? 'logo.webp' : 'logo.png');
            await api('PUT', `/api/customers/${customer.id}/logo`, form);
            toast(t('logo.saved'));
        });
    }

    function remove() {
        save(async () => {
            await api('DELETE', `/api/customers/${customer.id}/logo`);
            toast(t('logo.removed'));
        });
    }

    return (
        <div className="logo-editor">
            {customer.logoUrl ? (
                <img className="seller-logo large" src={customer.logoUrl} alt={t('logo.current')}/>
            ) : (
                <span className="logo-editor-empty" aria-hidden="true">{customer.name.charAt(0)}</span>
            )}
            <div className="logo-editor-main">
                <h3>{t('logo.title')}</h3>
                <span className="field-hint">{t('logo.hint')}</span>
                <div className="logo-editor-actions">
                    <label className={`button small secondary ${busy ? 'busy' : ''}`}>
                        <input className="visually-hidden" type="file" accept="image/*" onChange={upload} disabled={busy}/>
                        {busy ? t('logo.saving') : t(customer.logoUrl ? 'logo.change' : 'logo.add')}
                    </label>
                    {customer.logoUrl && (
                        <button type="button" className="button small secondary" onClick={remove} disabled={busy}>
                            {t('logo.remove')}
                        </button>
                    )}
                </div>
                {error && <div className="form-error" role="alert">{error}</div>}
            </div>
        </div>
    );
}
