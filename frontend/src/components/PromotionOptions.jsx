import {PROMOTION_DAYS} from '../constants.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';

// The two services a seller can add to a listing, each for 30 days, in the listing form: what each looks like (a
// small drawing), what it does, and whether it is on already. Each is a checkbox; the form turns the ticked ones
// on after saving (POST /api/cars/{id}/promotions). Free for now; paying comes later (see the README's
// "Promoting a listing").
export default function PromotionOptions({car}) {
    const {t} = useLanguage();
    return (
        <fieldset className="promotions full" id="promote">
            <legend>{t('promote.title')}</legend>
            <p className="muted promotions-intro">{t('promote.intro', {days: PROMOTION_DAYS})}</p>
            <div className="promotion-options">
                <PromotionOption name="promoteHighlighted" title={t('promote.highlighted')}
                                 points={[t('promote.highlightedPoint1'), t('promote.highlightedPoint2')]}
                                 example={<HighlightedExample/>}
                                 on={car?.highlighted} until={car?.highlightedUntil}/>
                <PromotionOption name="promoteSponsored" title={t('promote.sponsored')}
                                 points={[t('promote.sponsoredPoint1'), t('promote.sponsoredPoint2'),
                                     t('promote.sponsoredPoint3', {tag: t('card.sponsored')})]}
                                 example={<SponsoredExample/>}
                                 on={car?.sponsored} until={car?.sponsoredUntil}/>
            </div>
        </fieldset>
    );
}

function PromotionOption({name, title, points, example, on, until}) {
    const {t, formatDate} = useLanguage();
    return (
        <label className="promotion-option">
            <span className="promotion-head">
                {/* Named by the title alone: the whole option is its label, drawing and all */}
                <input type="checkbox" name={name} aria-label={title}/>
                <strong>{title}</strong>
                <span className="badge">{t('promote.freeForNow')}</span>
            </span>
            {example}
            <ul className="promotion-points">
                {points.map(point => <li key={point}>{point}</li>)}
            </ul>
            {on && (
                <span className="promotion-status">
                    {until ? t('promote.onUntil', {date: formatDate(until)}) : t('promote.onForGood')}
                </span>
            )}
            {/* Nothing to add to one an admin turned on for good */}
            {!(on && !until) && (
                <span className="muted promotion-lasts">
                    {t(on ? 'promote.extends' : 'promote.lasts', {days: PROMOTION_DAYS})}
                </span>
            )}
        </label>
    );
}

// Three small cards in a row, the middle one orange
function HighlightedExample() {
    return (
        <span className="promotion-example cards" aria-hidden="true">
            <MiniCard/>
            <MiniCard highlighted/>
            <MiniCard/>
        </span>
    );
}

function MiniCard({highlighted}) {
    return (
        <span className={`mini-card ${highlighted ? 'highlighted' : ''}`}>
            <span className="mini-photo"/>
            <span className="mini-line"/>
            <span className="mini-line short"/>
        </span>
    );
}

// Search results, with priority listings in the first of every ten places: 1st, then 11th
function SponsoredExample() {
    const {t} = useLanguage();
    return (
        <span className="promotion-example results" aria-hidden="true">
            {[1, 2, 3, null, 11, 12].map(place => place === null ? (
                <span key="gap" className="mini-gap">⋮</span>
            ) : (
                <span key={place} className={`mini-result ${place % 10 === 1 ? 'sponsored' : ''}`}>
                    <span className="mini-place">{place}.</span>
                    <span className="mini-photo"/>
                    <span className="mini-line"/>
                    {place % 10 === 1 && <span className="sponsored-tag">{t('card.sponsored')}</span>}
                </span>
            ))}
        </span>
    );
}
