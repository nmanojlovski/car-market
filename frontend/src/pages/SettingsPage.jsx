import {useState} from 'react';
import {Link, Navigate, NavLink, useNavigate, useParams} from 'react-router-dom';
import {LogoEditor} from '../components/CompanyLogo.jsx';
import CustomerForm from '../components/CustomerForm.jsx';
import DangerZone from '../components/DangerZone.jsx';
import Field, {RequiredLegend} from '../components/Field.jsx';
import {Form, SubmitButton} from '../components/Form.jsx';
import NewPasswordFields from '../components/NewPasswordFields.jsx';
import {LoadError, Loading, PageHeader} from '../components/PageParts.jsx';
import {useToast} from '../components/Toast.jsx';
import {useLoad, useTitle} from '../hooks.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {passwordProblem} from '../password.js';
import {sellerPath} from '../paths.js';
import {useSession} from '../session/SessionContext.jsx';

function EyeIcon() {
    return (
        <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true" fill="none" stroke="currentColor"
             strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z"/>
            <circle cx="12" cy="12" r="3"/>
        </svg>
    );
}

function LockIcon() {
    return (
        <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true" fill="none" stroke="currentColor"
             strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <rect x="4" y="11" width="16" height="10" rx="2"/>
            <path d="M8 11V7a4 4 0 0 1 8 0v4"/>
        </svg>
    );
}

function TrashIcon() {
    return (
        <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true" fill="none" stroke="currentColor"
             strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"/>
        </svg>
    );
}

// The parts of the settings page, each at its own address so it can be linked to
const SECTIONS = [
    {id: 'public', path: '/settings', label: 'settings.public', Icon: EyeIcon},
    {id: 'login', path: '/settings/login', label: 'settings.login', Icon: LockIcon},
    {id: 'delete', path: '/settings/delete', label: 'settings.delete', Icon: TrashIcon, danger: true},
];

// Whether buyers see a section's details, shown next to its heading
function Visibility({isPublic}) {
    const {t} = useLanguage();
    return (
        <span className={`visibility ${isPublic ? 'public' : 'private'}`}>
            {isPublic ? <EyeIcon/> : <LockIcon/>}
            {t(isPublic ? 'settings.publicBadge' : 'settings.privateBadge')}
        </span>
    );
}

function SectionHead({title, intro, visibility}) {
    return (
        <>
            <div className="settings-section-head">
                <h2>{title}</h2>
                {visibility}
            </div>
            {intro && <p className="settings-section-intro">{intro}</p>}
        </>
    );
}

// The seller details buyers see next to every car: create them, or change them
function PublicSection({customer, reload}) {
    const {t} = useLanguage();
    const {session, api, refreshAccount} = useSession();
    const toast = useToast();
    const navigate = useNavigate();

    return (
        <section className="settings-section">
            <SectionHead title={t('settings.public')} visibility={<Visibility isPublic/>}
                         intro={t(customer ? 'settings.publicIntro' : 'settings.publicIntroNew')}/>
            {customer && (
                <Link className="text-link" to={sellerPath(customer.id, customer.slug)}>{t('settings.viewPublic')} →</Link>
            )}
            {customer?.sellerType === 'COMPANY' && <LogoEditor customer={customer} onChange={reload}/>}
            {customer ? (
                <CustomerForm key={customer.id} customer={customer} submitLabel={t('saveChanges')} onSubmit={async values => {
                    await api('PUT', `/api/customers/${customer.id}`, values);
                    toast(t('profile.saved'));
                    reload();
                }}/>
            ) : session.account.emailVerified === false ? (
                // The API refuses a seller profile until the email is confirmed
                <div className="notice info">{t('verify.toSell')}</div>
            ) : (
                <CustomerForm key="new" submitLabel={t('profile.create')} onSubmit={async values => {
                    await api('POST', '/api/customers', values);
                    await refreshAccount();
                    toast(t('profile.created'));
                    navigate('/my-cars');
                }}/>
            )}
        </section>
    );
}

// Username, email and password: what you log in with, which buyers never see
function LoginSection() {
    const {t, describeError} = useLanguage();
    const {session, setSession, api, logoutEverywhere} = useSession();
    const toast = useToast();
    const [loggingOut, setLoggingOut] = useState(false);
    // Bumped after saving, so the form starts fresh (and the password field empties)
    const [formVersion, setFormVersion] = useState(0);
    // Read from the session, so a change shows straight after saving
    const account = session.account;

    // The email can't be changed (the server refuses), so it is sent back as it is. The password sent is the one
    // to have from now on: the new one, or else the current one (the server lets that stay, even if it is from
    // before the password rules). The server checks the current one, so someone at a computer left logged in
    // can't take the account over. A new password logs out every other browser; this one stays logged in.
    async function saveAccount({username, current, password, repeat}) {
        if (password !== '' || repeat !== '') {
            const problem = passwordProblem(password, repeat);
            if (problem) {
                throw new Error(t(problem));
            }
        }
        const newPassword = password || current;
        const updated = await api('PUT', `/api/accounts/${account.id}`,
            {username, email: account.email, password: newPassword, currentPassword: current});
        setSession({...session, account: updated});
        toast(t('account.updated'));
        setFormVersion(version => version + 1);
    }

    return (
        <section className="settings-section">
            <SectionHead title={t('settings.login')} intro={t('settings.loginIntro')}
                         visibility={<Visibility isPublic={false}/>}/>
            <Form key={formVersion} className="form" onSubmit={saveAccount}>
                <RequiredLegend/>
                <Field label={t('login.username')} required>
                    <input name="username" required maxLength={40} autoComplete="username" defaultValue={account.username}/>
                </Field>
                <Field label={t('signup.email')}
                       hint={t(account.emailVerified === false ? 'account.emailUnconfirmed' : 'account.emailFixed')}>
                    <input type="email" readOnly value={account.email}/>
                </Field>
                <Field label={t('account.currentPassword')} hint={t('account.currentPasswordHint')} required>
                    <input name="current" type="password" required maxLength={72} autoComplete="current-password"/>
                </Field>
                <NewPasswordFields label={t('reset.password')} repeatLabel={t('reset.repeat')}
                                   hint={t('account.newPasswordHint')} optional/>
                <div className="form-actions">
                    <SubmitButton>{t('saveChanges')}</SubmitButton>
                </div>
            </Form>
            <div className="logout-everywhere">
                <p className="muted">{t('account.logoutEverywhereText')}</p>
                <button type="button" className="button secondary" disabled={loggingOut} onClick={async () => {
                    setLoggingOut(true);
                    try {
                        await logoutEverywhere();
                        toast(t('account.loggedOutEverywhere'));
                    } catch (error) {
                        setLoggingOut(false);
                        if (!error.lostLogin) {
                            toast(describeError(error));
                        }
                    }
                }}>{t('account.logoutEverywhere')}</button>
            </div>
        </section>
    );
}

// Deleting the seller details (and with them every listing), or the whole account
function DeleteSection({customer, reload}) {
    const {t} = useLanguage();
    const {session, api, refreshAccount, logout} = useSession();
    const toast = useToast();

    return (
        <section className="settings-section">
            <SectionHead title={t('settings.delete')} intro={t('settings.deleteIntro')}/>
            {customer && (
                <DangerZone
                    title={t('profile.deleteTitle')}
                    text={t('profile.deleteText')}
                    buttonLabel={t('profile.deleteButton')}
                    confirmText={t('profile.deleteConfirm')}
                    onConfirm={async () => {
                        await api('DELETE', `/api/customers/${customer.id}`);
                        await refreshAccount();
                        toast(t('profile.deleted'));
                        reload();
                    }}/>
            )}
            <DangerZone
                title={t('account.deleteTitle')}
                text={t('account.deleteText')}
                buttonLabel={t('account.deleteButton')}
                confirmText={t('account.deleteConfirm')}
                onConfirm={async () => {
                    await api('DELETE', `/api/accounts/${session.account.id}`);
                    toast(t('account.deleted'));
                    logout();
                }}/>
        </section>
    );
}

// One page for everything about you: the seller details buyers see, how you log in, and deleting either.
// Replaces the old Profile and Account pages, whose difference was hard to tell from their names.
export default function SettingsPage() {
    const {t, formatDate} = useLanguage();
    const {session, api, refreshAccount} = useSession();
    const {section = 'public'} = useParams();
    useTitle('title.settings');

    const {data, error, reload} = useLoad(async () => {
        const account = await refreshAccount();
        const customer = account.customerId ? await api('GET', `/api/customers/${account.customerId}`) : null;
        return {customer};
    });

    if (!SECTIONS.some(candidate => candidate.id === section)) {
        return <Navigate to="/settings" replace/>;
    }
    if (error) {
        return <LoadError error={error}/>;
    }
    if (!data || !session) {
        return <Loading/>;
    }

    const {customer} = data;
    return (
        <>
            <PageHeader title={t('settings.title')}
                        intro={t('account.since', {date: formatDate(session.account.createdAt)})}/>
            <div className="settings">
                <nav className="settings-nav" aria-label={t('settings.sections')}>
                    {SECTIONS.map(({id, path, label, Icon, danger}) => (
                        <NavLink key={id} to={path} end className={danger ? 'danger' : undefined}>
                            <Icon/>
                            <span>{t(label)}</span>
                        </NavLink>
                    ))}
                </nav>
                <div className="settings-body">
                    {section === 'public' && <PublicSection customer={customer} reload={reload}/>}
                    {section === 'login' && <LoginSection/>}
                    {section === 'delete' && <DeleteSection customer={customer} reload={reload}/>}
                </div>
            </div>
        </>
    );
}
