import {useId, useState} from 'react';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {checkPassword, MIN_PASSWORD_LENGTH} from '../password.js';

// A new password and the same again, for a Form: their values arrive as "password" and "repeat", and onSubmit
// should still refuse them with passwordProblem (password.js). Under the password, the rules turn into "missing
// a digit" or a tick while it is typed, and under the repeat, whether the two are the same. optional (on the
// settings page) lets both stay empty, and shows the rules only once something is typed.
export default function NewPasswordFields({label, repeatLabel, hint, optional = false, autoFocus = false}) {
    const {t} = useLanguage();
    const [password, setPassword] = useState('');
    const [repeat, setRepeat] = useState('');
    const id = useId();
    const showRules = !optional || password !== '';
    // Nothing while the repeat is still on its way to the password
    const match = repeat === '' || (repeat !== password && password.startsWith(repeat)) ? null : repeat === password;

    // Not the Field component: its <label> wraps everything, which would make the rules part of the label
    return (
        <>
            <div className="field">
                <label className="field-label" htmlFor={`${id}-password`}>{label}</label>
                <input id={`${id}-password`} name="password" type="password" required={!optional} maxLength={72}
                       autoComplete="new-password" autoFocus={autoFocus} value={password}
                       onChange={event => setPassword(event.target.value)}
                       aria-describedby={[hint && `${id}-hint`, showRules && `${id}-rules`].filter(Boolean).join(' ') || undefined}/>
                {hint && <span id={`${id}-hint`} className="field-hint">{hint}</span>}
                {showRules && <PasswordRules id={`${id}-rules`} password={password}/>}
            </div>
            <div className="field">
                <label className="field-label" htmlFor={`${id}-repeat`}>{repeatLabel}</label>
                <input id={`${id}-repeat`} name="repeat" type="password" required={!optional} maxLength={72}
                       autoComplete="new-password" value={repeat} onChange={event => setRepeat(event.target.value)}
                       aria-describedby={match === null ? undefined : `${id}-match`}/>
                {match !== null && (
                    <p id={`${id}-match`} className={`password-check ${match ? 'met' : 'missing'}`}>
                        <span className="password-mark" aria-hidden="true">{match ? '✓' : '✗'}</span>
                        {t(match ? 'password.match' : 'password.noMatch')}
                    </p>
                )}
            </div>
        </>
    );
}

// Grey before anything is typed; then each rule says what is missing, or gets a tick once it is met
function PasswordRules({id, password}) {
    const {t} = useLanguage();
    const check = checkPassword(password);
    const typed = password !== '';
    const rules = [
        {key: 'length', met: check.missingCharacters === 0, text: t('password.length', {min: MIN_PASSWORD_LENGTH}),
            missingText: t('password.missingLength', {count: check.missingCharacters, min: MIN_PASSWORD_LENGTH})},
        {key: 'upper', met: check.upper, text: t('password.upper'), missingText: t('password.missingUpper')},
        {key: 'lower', met: check.lower, text: t('password.lower'), missingText: t('password.missingLower')},
        {key: 'digit', met: check.digit, text: t('password.digit'), missingText: t('password.missingDigit')},
    ];
    if (check.tooLong) {
        rules.push({key: 'tooLong', met: false, missingText: t('password.tooLong')});
    }

    return (
        <ul id={id} className="password-rules">
            {rules.map(rule => {
                const state = !typed ? '' : rule.met ? 'met' : 'missing';
                return (
                    <li key={rule.key} className={`password-check ${state}`}>
                        <span className="password-mark" aria-hidden="true">{!typed ? '•' : rule.met ? '✓' : '✗'}</span>
                        {typed && !rule.met ? rule.missingText : rule.text}
                    </li>
                );
            })}
        </ul>
    );
}
