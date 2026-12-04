import {useEffect, useRef, useState} from 'react';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import LazyLocationMap from './LazyLocationMap.jsx';

// The small map on a seller's page, with a button that opens the same place on a big map over the page.
// The big one closes with its button, with Escape, or by clicking outside it, and the small one is as it was.
export default function ExpandableMap({position, label}) {
    const {t} = useLanguage();
    const [open, setOpen] = useState(false);
    const opener = useRef(null);
    const closer = useRef(null);

    useEffect(() => {
        if (!open) {
            return undefined;
        }
        const onKey = event => event.key === 'Escape' && setOpen(false);
        document.addEventListener('keydown', onKey);
        // The page behind doesn't scroll while the big map is open
        const overflow = document.body.style.overflow;
        document.body.style.overflow = 'hidden';
        closer.current?.focus();
        const button = opener.current;
        return () => {
            document.removeEventListener('keydown', onKey);
            document.body.style.overflow = overflow;
            button?.focus();
        };
    }, [open]);

    return (
        <div className="map-frame">
            <LazyLocationMap position={position} label={label}/>
            <button ref={opener} type="button" className="map-toggle" onClick={() => setOpen(true)}
                    aria-label={t('map.expand')} title={t('map.expand')}>
                <ExpandIcon/>
            </button>
            {open && (
                <div className="map-overlay" onMouseDown={event => event.target === event.currentTarget && setOpen(false)}>
                    <div className="map-overlay-box" role="dialog" aria-modal="true" aria-label={label}>
                        <LazyLocationMap position={position} label={label}/>
                        <button ref={closer} type="button" className="map-toggle" onClick={() => setOpen(false)}
                                aria-label={t('map.collapse')} title={t('map.collapse')}>
                            <CollapseIcon/>
                        </button>
                    </div>
                </div>
            )}
        </div>
    );
}

function ExpandIcon() {
    return (
        <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2.2"
             strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <path d="M14 4h6v6M10 20H4v-6M20 4l-7 7M4 20l7-7"/>
        </svg>
    );
}

function CollapseIcon() {
    return (
        <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2.2"
             strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <path d="M20 10h-6V4M4 14h6v6M14 10l7-7M3 21l7-7"/>
        </svg>
    );
}
