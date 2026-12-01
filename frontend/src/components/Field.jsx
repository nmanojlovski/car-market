import {useLanguage} from '../i18n/LanguageContext.jsx';

// A labelled form field. required adds an orange * after the label (the input itself should also have
// the required attribute, which is what screen readers announce).
export default function Field({label, hint, required = false, className = '', children}) {
    return (
        <label className={`field ${className}`}>
            <span className="field-label">
                {label}
                {required && <span className="required-mark" aria-hidden="true">*</span>}
            </span>
            {children}
            {hint && <span className="field-hint">{hint}</span>}
        </label>
    );
}

// "Fields marked with * are required.", with the * in the same orange as the marks
export function RequiredLegend() {
    const {t} = useLanguage();
    const [before, after] = t('form.requiredLegend').split('*');
    return (
        <p className="form-legend full">
            {before}<span className="required-mark" aria-hidden="true">*</span>{after}
        </p>
    );
}
