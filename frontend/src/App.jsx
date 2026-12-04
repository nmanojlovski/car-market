import {Navigate, Route, Routes} from 'react-router-dom';
import Footer from './components/Footer.jsx';
import TopBar from './components/TopBar.jsx';
import VerifyBanner from './components/VerifyBanner.jsx';
import AdminPage from './pages/AdminPage.jsx';
import CarDetailsPage from './pages/CarDetailsPage.jsx';
import CarsPage from './pages/CarsPage.jsx';
import FavoritesPage from './pages/FavoritesPage.jsx';
import ForgotPasswordPage from './pages/ForgotPasswordPage.jsx';
import HomePage from './pages/HomePage.jsx';
import LegalPage from './pages/LegalPage.jsx';
import LoginPage from './pages/LoginPage.jsx';
import MyCarsPage from './pages/MyCarsPage.jsx';
import NotFoundPage from './pages/NotFoundPage.jsx';
import ResetPasswordPage from './pages/ResetPasswordPage.jsx';
import SellerPage from './pages/SellerPage.jsx';
import SettingsPage from './pages/SettingsPage.jsx';
import SignupPage from './pages/SignupPage.jsx';
import VerifyEmailPage from './pages/VerifyEmailPage.jsx';
import {useSession} from './session/SessionContext.jsx';

// Pages that need a login send everyone else to the login screen
function RequireLogin({children}) {
    const {session} = useSession();
    return session ? children : <Navigate to="/login" replace/>;
}

// The admin page exists only for admins; everyone else gets the usual "not found", as for any unknown address.
// The API checks the role on every admin request as well, so this only decides what the page shows.
function RequireAdmin({children}) {
    const {session} = useSession();
    return session?.account?.role === 'ADMIN' ? children : <NotFoundPage/>;
}

// Logged-in users have no business on the login and sign-up screens
function GuestOnly({children}) {
    const {session} = useSession();
    return session ? <Navigate to="/" replace/> : children;
}

export default function App() {
    return (
        <>
            <TopBar/>
            <VerifyBanner/>
            <main>
                <Routes>
                    <Route path="/" element={<HomePage/>}/>
                    <Route path="/login" element={<GuestOnly><LoginPage/></GuestOnly>}/>
                    <Route path="/signup" element={<GuestOnly><SignupPage/></GuestOnly>}/>
                    {/* Opened from links in emails, logged in or not (see the server's SecurityPatterns.ACCOUNT) */}
                    <Route path="/verify-email" element={<VerifyEmailPage/>}/>
                    <Route path="/forgot-password" element={<ForgotPasswordPage/>}/>
                    <Route path="/reset-password" element={<ResetPasswordPage/>}/>
                    <Route path="/terms" element={<LegalPage kind="terms"/>}/>
                    <Route path="/privacy" element={<LegalPage kind="privacy"/>}/>
                    <Route path="/cars" element={<CarsPage/>}/>
                    <Route path="/cars/:key" element={<CarDetailsPage/>}/>
                    <Route path="/sellers/:key" element={<SellerPage/>}/>
                    <Route path="/favorites" element={<RequireLogin><FavoritesPage/></RequireLogin>}/>
                    <Route path="/my-cars" element={<RequireLogin><MyCarsPage/></RequireLogin>}/>
                    <Route path="/settings/:section?" element={<RequireLogin><SettingsPage/></RequireLogin>}/>
                    <Route path="/admin/:tab?" element={<RequireAdmin><AdminPage/></RequireAdmin>}/>
                    {/* The old Profile and Account pages are now parts of the settings page */}
                    <Route path="/profile" element={<Navigate to="/settings" replace/>}/>
                    <Route path="/account" element={<Navigate to="/settings/login" replace/>}/>
                    <Route path="*" element={<NotFoundPage/>}/>
                </Routes>
            </main>
            <Footer/>
        </>
    );
}
