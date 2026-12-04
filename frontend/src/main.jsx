import {StrictMode} from 'react';
import {createRoot} from 'react-dom/client';
import {BrowserRouter} from 'react-router-dom';
import App from './App.jsx';
import {ToastProvider} from './components/Toast.jsx';
import {FavoritesProvider} from './favorites/FavoritesContext.jsx';
import {LanguageProvider} from './i18n/LanguageContext.jsx';
import {SessionProvider} from './session/SessionContext.jsx';
import './styles.css';

// Addresses used to keep the page after a # (/#/cars/...). Links shared back then still work: the part after
// the # becomes the address, before anything is drawn.
if (window.location.hash.startsWith('#/')) {
    window.history.replaceState(null, '', window.location.hash.slice(1));
}

// Real addresses (/cars/..., /sellers/...), which search engines can tell apart. Spring Boot answers each of
// them with this page (see WebPageController), with a head describing that page.
createRoot(document.getElementById('root')).render(
    <StrictMode>
        <BrowserRouter>
            <LanguageProvider>
                <ToastProvider>
                    <SessionProvider>
                        <FavoritesProvider>
                            <App/>
                        </FavoritesProvider>
                    </SessionProvider>
                </ToastProvider>
            </LanguageProvider>
        </BrowserRouter>
    </StrictMode>,
);
