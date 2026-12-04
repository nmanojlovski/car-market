import {useState} from 'react';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {useToast} from './Toast.jsx';

// "Copy link" for a car's page or a seller's page, to paste into Viber, Facebook, a message or anywhere else.
// The preview that chat apps and Facebook then show (picture, title) comes from the page's own tags (see
// WebPageController).
//
// path is the page's address without the site (/cars/audi-a4-2019-<id>).
export default function ShareButtons({path}) {
    const {t} = useLanguage();
    const toast = useToast();
    const [copied, setCopied] = useState(false);

    async function copy() {
        try {
            await copyText(`${window.location.origin}${path}`);
            setCopied(true);
            toast(t('share.copied'));
            setTimeout(() => setCopied(false), 2000);
        } catch {
            toast(t('share.copyFailed'));
        }
    }

    return (
        <div className="share">
            <button type="button" className="button small secondary share-button" onClick={copy}>
                <LinkIcon/>{t(copied ? 'share.copiedShort' : 'share.copy')}
            </button>
        </div>
    );
}

// The clipboard is only there on secure pages (https, localhost); elsewhere the old way still works
async function copyText(text) {
    if (navigator.clipboard?.writeText) {
        await navigator.clipboard.writeText(text);
        return;
    }
    const field = document.createElement('textarea');
    field.value = text;
    field.setAttribute('readonly', '');
    field.style.position = 'fixed';
    field.style.opacity = '0';
    document.body.appendChild(field);
    field.select();
    try {
        if (!document.execCommand('copy')) {
            throw new Error('copy refused');
        }
    } finally {
        field.remove();
    }
}

function LinkIcon() {
    return (
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"
             strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <path d="M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1"/>
        </svg>
    );
}
