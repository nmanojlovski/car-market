import {Navigate, Route, Routes} from 'react-router-dom';
import TopBar from './components/TopBar.jsx';
import AccountPage from './pages/AccountPage.jsx';
import CarsPage from './pages/CarsPage.jsx';
import HomePage from './pages/HomePage.jsx';
import LoginPage from './pages/LoginPage.jsx';
import MyCarsPage from './pages/MyCarsPage.jsx';
import NotFoundPage from './pages/NotFoundPage.jsx';
import ProfilePage from './pages/ProfilePage.jsx';
import SignupPage from './pages/SignupPage.jsx';
import {useSession} from './session/SessionContext.jsx';

// Pages that need a login send everyone else to the login screen
function RequireLogin({children}) {
    const {session} = useSession();
    return session ? children : <Navigate to="/login" replace/>;
}

// Logged-in users have no business on the login and sign-up screens
function GuestOnly({children}) {
    const {session} = useSession();
    return session ? <Navigate to="/cars" replace/> : children;
}

export default function App() {
    return (
        <>
            <TopBar/>
            <main>
                <Routes>
                    <Route path="/" element={<HomePage/>}/>
                    <Route path="/login" element={<GuestOnly><LoginPage/></GuestOnly>}/>
                    <Route path="/signup" element={<GuestOnly><SignupPage/></GuestOnly>}/>
                    <Route path="/cars" element={<RequireLogin><CarsPage/></RequireLogin>}/>
                    <Route path="/my-cars" element={<RequireLogin><MyCarsPage/></RequireLogin>}/>
                    <Route path="/profile" element={<RequireLogin><ProfilePage/></RequireLogin>}/>
                    <Route path="/account" element={<RequireLogin><AccountPage/></RequireLogin>}/>
                    <Route path="*" element={<NotFoundPage/>}/>
                </Routes>
            </main>
        </>
    );
}
