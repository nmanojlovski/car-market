import {createContext, useContext, useEffect, useRef, useState} from 'react';
import {useLanguage} from '../i18n/LanguageContext.jsx';

const FormContext = createContext({busy: false});

// A form that hands its values to onSubmit, shows any error from the API above the fields, and keeps the
// submit button disabled while saving. It also swaps the browser's own "please fill in this field" bubbles,
// which follow the browser's language, for ours.
export function Form({className, onSubmit, onChange, children}) {
    const {describeError, validationMessage} = useLanguage();
    const [error, setError] = useState(null);
    const [busy, setBusy] = useState(false);
    const formRef = useRef(null);
    const messageRef = useRef(validationMessage);
    messageRef.current = validationMessage;

    useEffect(() => {
        const form = formRef.current;
        const showOurMessage = event => {
            event.target.setCustomValidity('');
            event.target.setCustomValidity(messageRef.current(event.target));
        };
        const clearMessage = event => event.target.setCustomValidity?.('');
        form.addEventListener('invalid', showOurMessage, true);
        form.addEventListener('input', clearMessage);
        form.addEventListener('change', clearMessage);
        return () => {
            form.removeEventListener('invalid', showOurMessage, true);
            form.removeEventListener('input', clearMessage);
            form.removeEventListener('change', clearMessage);
        };
    }, []);

    async function handleSubmit(event) {
        event.preventDefault();
        const values = Object.fromEntries(new FormData(event.currentTarget));
        setError(null);
        setBusy(true);
        try {
            await onSubmit(values);
        } catch (caught) {
            if (!caught.lostLogin) {
                setError(caught);
            }
        } finally {
            setBusy(false);
        }
    }

    return (
        <FormContext.Provider value={{busy}}>
            <form ref={formRef} className={className} onSubmit={handleSubmit} onChange={onChange}>
                {error && <div className="form-error full" role="alert">{describeError(error)}</div>}
                {children}
            </form>
        </FormContext.Provider>
    );
}

export function SubmitButton({disabled = false, children}) {
    const {busy} = useContext(FormContext);
    return <button type="submit" className="button" disabled={busy || disabled}>{children}</button>;
}
