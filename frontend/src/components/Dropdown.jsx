// A dropdown, required unless required={false} (then its placeholder can be chosen, meaning "none").
// options are values, or [value, label] pairs. A current value missing from the list (a car listed before
// the lists existed) is kept as an extra option so editing doesn't lose it.
export default function Dropdown({name, options, defaultValue, placeholder, required = true}) {
    const choices = options.map(option => Array.isArray(option) ? option : [option, option]);
    const hasValue = defaultValue !== undefined && defaultValue !== null && defaultValue !== '';
    if (hasValue && !choices.some(([value]) => String(value) === String(defaultValue))) {
        choices.unshift([defaultValue, defaultValue]);
    }

    return (
        <select name={name} required={required} defaultValue={hasValue ? String(defaultValue) : ''}>
            {placeholder && <option value="">{placeholder}</option>}
            {choices.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </select>
    );
}
