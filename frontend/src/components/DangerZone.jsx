import {useState} from 'react';
import {useLanguage} from '../i18n/LanguageContext.jsx';

// A red box with a button for things that can't be undone; asks for confirmation first
export default function DangerZone({title, text, buttonLabel, confirmText, onConfirm}) {
    const {describeError} = useLanguage();
    const [error, setError] = useState(null);
    const [busy, setBusy] = useState(false);

    async function handleClick() {
        if (!window.confirm(confirmText)) {
            return;
        }
        setError(null);
        setBusy(true);
        try {
            await onConfirm();
        } catch (caught) {
            if (!caught.lostLogin) {
                setError(caught);
            }
        } finally {
            setBusy(false);
        }
    }

    return (
        <section className="danger-zone">
            <h2>{title}</h2>
            <p>{text}</p>
            {error && <div className="form-error" role="alert">{describeError(error)}</div>}
            <button type="button" className="button danger" onClick={handleClick} disabled={busy}>{buttonLabel}</button>
        </section>
    );
}
