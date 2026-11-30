import {StrictMode} from 'react';
import {createRoot} from 'react-dom/client';
import {HashRouter} from 'react-router-dom';
import App from './App.jsx';
import {ToastProvider} from './components/Toast.jsx';
import {LanguageProvider} from './i18n/LanguageContext.jsx';
import {SessionProvider} from './session/SessionContext.jsx';
import './styles.css';

// HashRouter keeps page addresses after a # (like /#/cars), so Spring Boot only ever has to serve index.html
createRoot(document.getElementById('root')).render(
    <StrictMode>
        <HashRouter>
            <LanguageProvider>
                <ToastProvider>
                    <SessionProvider>
                        <App/>
                    </SessionProvider>
                </ToastProvider>
            </LanguageProvider>
        </HashRouter>
    </StrictMode>,
);
