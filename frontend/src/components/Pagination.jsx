import {useCallback, useEffect, useState} from 'react';
import {useSearchParams} from 'react-router-dom';
import {withParam} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';

// The page number in the address (?page=3), counted from 1 as people do; the API counts from 0.
// Page 1 is left out of the address.
export function usePageParam() {
    const [searchParams, setSearchParams] = useSearchParams();
    const page = Math.max(1, Number.parseInt(searchParams.get('page'), 10) || 1);
    const setPage = useCallback(
        (next, options) => setSearchParams(previous => withParam(previous, 'page', next > 1 ? String(next) : ''), options),
        [setSearchParams]);
    return [page, setPage];
}

// Sends the user to the last page when the one in the address is past the end (a car was deleted, or an
// old link), instead of showing an empty list. Only an answer for this very page counts: while the next
// page loads, the previous one is still on screen.
export function useStayWithinPages(result, page, setPage) {
    useEffect(() => {
        if (result && result.page === page - 1 && page > 1 && page > result.totalPages) {
            setPage(Math.max(1, result.totalPages), {replace: true});
        }
    }, [result, page, setPage]);
}

function useNarrowScreen() {
    const query = '(max-width: 560px)';
    const [narrow, setNarrow] = useState(() => window.matchMedia(query).matches);
    useEffect(() => {
        const media = window.matchMedia(query);
        const update = () => setNarrow(media.matches);
        media.addEventListener('change', update);
        return () => media.removeEventListener('change', update);
    }, []);
    return narrow;
}

// The page numbers to show: always the first and last, and the pages next to the current one, with "…" for
// the rest. A gap of a single page shows that page rather than "…". For example 1 … 4 5 [6] 7 8 … 244.
export function pageItems(current, total, neighbours) {
    const shown = new Set([1, total]);
    for (let page = current - neighbours; page <= current + neighbours; page++) {
        if (page >= 1 && page <= total) {
            shown.add(page);
        }
    }
    const sorted = [...shown].sort((a, b) => a - b);
    const items = [];
    sorted.forEach((page, index) => {
        const previous = sorted[index - 1];
        if (previous !== undefined && page - previous === 2) {
            items.push(previous + 1);
        } else if (previous !== undefined && page - previous > 2) {
            items.push(`gap-${previous}`);
        }
        items.push(page);
    });
    return items;
}

// Previous, the page numbers and Next, under a list. Nothing when everything fits on one page.
// Changing the page scrolls back up to scrollTo (the top of the results), just below the sticky top bar.
export default function Pagination({page, totalPages, onChange, scrollTo}) {
    const {t} = useLanguage();
    const narrow = useNarrowScreen();
    if (totalPages <= 1) {
        return null;
    }

    function go(next) {
        onChange(next);
        // A jump rather than a smooth scroll: it's a new page of results, and smooth scrolling is cut short
        // in some browsers when the new cars arrive mid-way
        if (scrollTo?.current) {
            const topbarHeight = document.querySelector('.topbar')?.offsetHeight ?? 0;
            const top = scrollTo.current.getBoundingClientRect().top + window.scrollY - topbarHeight - 16;
            window.scrollTo({top});
        }
    }

    return (
        <nav className="pagination" aria-label={t('pages.label')}>
            <button type="button" className="page-step" disabled={page <= 1} onClick={() => go(page - 1)}
                    aria-label={t('pages.previous')}>
                <span aria-hidden="true">‹</span>
                <span className="page-step-text">{t('pages.previous')}</span>
            </button>
            {pageItems(page, totalPages, narrow ? 1 : 2).map(item => (typeof item === 'number' ? (
                <button key={item} type="button" className={`page-number ${item === page ? 'current' : ''}`}
                        aria-current={item === page ? 'page' : undefined} aria-label={t('pages.page', {page: item})}
                        onClick={() => item !== page && go(item)}>
                    {item}
                </button>
            ) : (
                <span key={item} className="page-gap" aria-hidden="true">…</span>
            )))}
            <button type="button" className="page-step" disabled={page >= totalPages} onClick={() => go(page + 1)}
                    aria-label={t('pages.next')}>
                <span className="page-step-text">{t('pages.next')}</span>
                <span aria-hidden="true">›</span>
            </button>
        </nav>
    );
}
