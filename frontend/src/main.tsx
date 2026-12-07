import {createContext, lazy, Suspense, useContext, useEffect, useState, type FormEvent, type ReactNode} from 'react';
import {createRoot} from 'react-dom/client';
import {BrowserRouter, Link, NavLink, Navigate, Outlet, Route, Routes, useLocation} from 'react-router-dom';
import {ArrowRight, Boxes, ChevronDown, FileText, LayoutDashboard, LogOut, Menu, Receipt, Users, UserRoundCog, X} from 'lucide-react';
import {api, message, readProfile, saveProfile, type Profile} from './api';
import {Fields, Notice, formValues, type Field} from './ui';

import {Customers, Inventory, StaffPage} from './records';
import {Invoices, Expenses} from './billing';
import './styles.css';

const Dashboard = lazy(() => import('./dashboard').then(module => ({default: module.Dashboard})));
const Auth = createContext<Profile | null>(null);
const navigation = [
  ['/dashboard', 'Dashboard', LayoutDashboard], ['/inventory', 'Inventory', Boxes], ['/customers', 'Customers', Users],
  ['/invoices', 'Invoices', FileText], ['/expenses', 'Expenses', Receipt], ['/staff', 'Staff', UserRoundCog],
] as const;

function Brand() {
  return <div className="brand"><span className="brand-icon"><Boxes size={22}/></span><div>BizFlow{' '}<span>ERP</span></div></div>;
}
function Shell() {
  const profile = useContext(Auth);
  const location = useLocation();
  const [menu, setMenu] = useState(false);
  useEffect(() => {setMenu(false);}, [location.pathname]);
  if (!profile) return <Navigate to="/login" replace/>;
  const allowed = navigation.filter(([path]) => path !== '/staff' || profile.role === 'ADMIN');
  const activeLabel = allowed.find(([path]) => path === location.pathname)?.[1] ?? 'Workspace';
  const initials = profile.userName.split(/\s+/).slice(0, 2).map(word => word[0]?.toUpperCase()).join('');
  return <div className="shell">
    {menu && <button className="scrim" aria-label="Close navigation" onClick={() => setMenu(false)}/>}
    <aside className={'sidebar' + (menu ? ' open' : '')}>
      <div className="sidebar-brand"><Brand/><button className="icon menu-close" onClick={() => setMenu(false)} aria-label="Close navigation"><X size={20}/></button></div>
      <div className="workspace"><span className="workspace-mark">{profile.companyName.slice(0, 1).toUpperCase()}</span><div><strong>{profile.companyName}</strong><small>Business workspace</small></div><ChevronDown size={13} aria-hidden="true"/></div>
      <div className="nav-label">Workspace</div>
      <nav aria-label="Workspace">{allowed.map(([path, label, Icon]) => <NavLink key={path} to={path}><Icon size={18}/>{label}</NavLink>)}</nav>
      <div className="sidebar-bottom"><button onClick={() => saveProfile(null)}><LogOut size={17}/> Sign out</button></div>
    </aside>
    <div className="shell-main"><header className="topbar">
      <div className="breadcrumb"><button className="icon menu-toggle" onClick={() => setMenu(true)} aria-label="Open navigation"><Menu size={21}/></button>
      <span>{profile.companyName}</span><span aria-hidden="true">/</span><strong>{activeLabel}</strong></div>
      <div className="identity"><span className="badge blue">{profile.role}</span><span className="avatar" title={profile.userName}>{initials}</span><strong>{profile.userName}</strong></div>
    </header><main><Outlet context={profile}/></main></div>
  </div>;
}

const registration: Field[] = [
  {name:'companyName',label:'Company name',maxLength:150}, {name:'gstNumber',label:'GSTIN',required:false,maxLength:15},
  {name:'address',label:'Business address',required:false,maxLength:255}, {name:'phone',label:'Business phone',type:'tel',maxLength:30},
  {name:'adminName',label:'Administrator name',maxLength:150}, {name:'email',label:'Email',type:'email',maxLength:254},
  {name:'password',label:'Password',type:'password',maxLength:72},
];
function AuthPage({register = false}: {register?: boolean}) {
  const profile = useContext(Auth);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  if (profile) return <Navigate to="/dashboard" replace/>;
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const body = register ? formValues(event, registration) : {email, password};
    setError('');
    setBusy(true);
    try {
      const result = await api.post<Profile>(register ? '/api/auth/register-tenant' : '/api/auth/login', body);
      saveProfile(result.data);
    } catch (error) {setError(message(error));}
    finally {setBusy(false);}
  }
  function demo(role: 'Admin' | 'Staff') {
    setEmail(role.toLowerCase() + '@demo.com');
    setPassword(role + '@123');
  }
  return <main className="auth-layout"><section className="auth-story">
    <Brand/><div><h1>Run your business<br/>in one place.</h1><p>Manage inventory, GST invoices, and expenses from a single workspace.</p></div>
    <div className="auth-decoration" aria-hidden="true"><Boxes size={190} strokeWidth={0.45}/></div>
  </section><section className="auth-content"><div className="auth-card">
    <h2>{register ? 'Create your BizFlow ERP workspace' : 'Sign in to BizFlow ERP'}</h2>
    <p>{register ? 'Set up your business and administrator account.' : 'Enter your details to open your workspace.'}</p>
    <form onSubmit={submit}><Notice text={error}/>
      {register ? <Fields fields={registration}/> : <div className="fields single">
        <label>Email<input type="email" value={email} onChange={e => setEmail(e.target.value)} autoComplete="username" required placeholder="you@company.com"/></label>
        <label>Password<input type="password" value={password} onChange={e => setPassword(e.target.value)} autoComplete="current-password" required placeholder="Enter your password"/></label>
      </div>}
      <button className="primary auth-submit" disabled={busy}>{busy ? 'Please wait…' : register ? 'Create workspace' : 'Sign in'}<ArrowRight size={17}/></button>
    </form>
    {!register && <div className="demo"><button className="secondary" onClick={() => demo('Admin')}>Fill Admin Demo</button><button className="secondary" onClick={() => demo('Staff')}>Fill Staff Demo</button></div>}
    <p>{register ? 'Already have an account?' : 'New to BizFlow ERP?'} <Link to={register ? '/login' : '/register'}>{register ? 'Sign in' : 'Register your business'}</Link></p>
  </div></section></main>;
}

function AdminOnly({children}: {children: ReactNode}) {
  return useContext(Auth)?.role === 'ADMIN' ? children : <Navigate to="/dashboard" replace/>;
}
function App() {
  const [profile, setProfile] = useState(readProfile);
  useEffect(() => {
    const refresh = () => setProfile(readProfile());
    window.addEventListener('tenantflow-auth', refresh);
    window.addEventListener('storage', refresh);
    return () => {window.removeEventListener('tenantflow-auth', refresh); window.removeEventListener('storage', refresh);};
  }, []);
  return <Auth.Provider value={profile}><Routes>
    <Route path="/login" element={<AuthPage key="login"/>}/>
    <Route path="/register" element={<AuthPage key="register" register/>}/>
    <Route element={<Shell key={profile?.token}/>}>
      <Route path="/dashboard" element={<Suspense fallback={<p role="status">Loading dashboard…</p>}><Dashboard/></Suspense>}/><Route path="/inventory" element={<Inventory/>}/>
      <Route path="/customers" element={<Customers/>}/><Route path="/invoices" element={<Invoices/>}/>
      <Route path="/expenses" element={<Expenses/>}/><Route path="/staff" element={<AdminOnly><StaffPage/></AdminOnly>}/>
    </Route>
    <Route path="*" element={<Navigate to="/dashboard" replace/>}/>
  </Routes></Auth.Provider>;
}

createRoot(document.getElementById('root')!).render(<BrowserRouter><App/></BrowserRouter>);
