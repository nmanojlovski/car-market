import {Link} from 'react-router-dom';
import {useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';

export default function NotFoundPage() {
    const {t} = useLanguage();
    useTitle('title.notFound');

    return (
        <div className="empty">
            <p>{t('notFound.text')}</p>
            <Link className="button" to="/">{t('notFound.home')}</Link>
        </div>
    );
}
