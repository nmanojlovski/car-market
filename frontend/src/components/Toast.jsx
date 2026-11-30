import {createContext, useCallback, useContext, useRef, useState} from 'react';

const ToastContext = createContext(() => {});

// Short messages ("Car listed") that slide in at the bottom of the page for three seconds
export function ToastProvider({children}) {
    const [message, setMessage] = useState('');
    const [visible, setVisible] = useState(false);
    const timer = useRef(null);

    const toast = useCallback(text => {
        setMessage(text);
        setVisible(true);
        clearTimeout(timer.current);
        timer.current = setTimeout(() => setVisible(false), 3000);
    }, []);

    return (
        <ToastContext.Provider value={toast}>
            {children}
            <div id="toast" className={visible ? 'show' : ''} role="status" aria-live="polite">{message}</div>
        </ToastContext.Provider>
    );
}

export function useToast() {
    return useContext(ToastContext);
}
