import {useLanguage} from '../i18n/LanguageContext.jsx';

export function PageHeader({title, intro, action, eyebrow}) {
    return (
        <div className="toolbar">
            <div>
                {eyebrow && <p className="eyebrow">{eyebrow}</p>}
                <h1 className="page-title">{title}</h1>
                {intro && <p className="page-intro">{intro}</p>}
            </div>
            {action}
        </div>
    );
}

export function Loading() {
    const {t} = useLanguage();
    return <p className="muted">{t('loading')}</p>;
}

export function LoadError({error}) {
    const {describeError} = useLanguage();
    return <div className="notice error">{describeError(error)}</div>;
}
