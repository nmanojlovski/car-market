import {Fragment} from 'react';
import {PageHeader} from '../components/PageParts.jsx';
import {useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {LEGAL} from '../legalTexts.js';

// Everything between six asterisks (******) in the legal texts is still to be filled in or checked: it is shown in
// a yellow box so it can't be missed
function Marked({text}) {
    return text.split(/(\*{6}.*?\*{6})/).map((part, index) => (
        part.startsWith('******')
            ? <mark key={index} className="legal-todo">{part}</mark>
            : <Fragment key={index}>{part}</Fragment>
    ));
}

// The Terms of Use (kind "terms") or the Privacy Policy (kind "privacy")
export default function LegalPage({kind}) {
    const {t, language} = useLanguage();
    const text = LEGAL[language][kind];
    useTitle(null, text.title);

    return (
        <>
            {/* ****** REMOVE THIS BANNER ONLY WHEN A LAWYER HAS APPROVED THE FINAL TEXTS ****** */}
            <div className="legal-warning" role="note">
                <strong>****************************************************************</strong>
                <p>{t('legal.warning')}</p>
                <strong>****************************************************************</strong>
            </div>
            <PageHeader title={text.title} intro={<Marked text={text.updated}/>}/>
            <article className="legal">
                {text.sections.map(section => (
                    <section key={section.h}>
                        <h2>{section.h}</h2>
                        {section.p?.map(paragraph => <p key={paragraph}><Marked text={paragraph}/></p>)}
                        {section.items && (
                            <ul>
                                {section.items.map(item => <li key={item}><Marked text={item}/></li>)}
                            </ul>
                        )}
                    </section>
                ))}
            </article>
        </>
    );
}
