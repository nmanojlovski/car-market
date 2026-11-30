export default function Field({label, hint, className = '', children}) {
    return (
        <label className={`field ${className}`}>
            <span className="field-label">{label}</span>
            {children}
            {hint && <span className="field-hint">{hint}</span>}
        </label>
    );
}
