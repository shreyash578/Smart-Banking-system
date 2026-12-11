import { lazy, Suspense, useEffect, useRef, useState } from 'react';
import {
  ArrowDownLeft, ArrowLeftRight, ArrowRight, ArrowUpRight, Check,
  ChevronDown, CircleHelp, CreditCard, Landmark, LayoutDashboard, LogOut,
  Menu, Plus, ShieldCheck, Sparkles, Wallet, X,
} from 'lucide-react';
import { api, money } from './api';

const BalanceChart = lazy(() => import('./BalanceChart.jsx'));

function App() {
  const [token, setToken] = useState(() => localStorage.getItem('northstar-token'));
  const [user, setUser] = useState(null);
  const [accounts, setAccounts] = useState([]);
  const [transactions, setTransactions] = useState([]);
  const [customers, setCustomers] = useState([]);
  const [loginError, setLoginError] = useState('');
  const [busy, setBusy] = useState(false);
  const [transferOpen, setTransferOpen] = useState(false);
  const [notice, setNotice] = useState('');
  const [mobileNav, setMobileNav] = useState(false);
  const [activeAccount, setActiveAccount] = useState('all');

  async function loadDashboard() {
    const profile = await api('/auth/me');
    const [accountList, activity] = await Promise.all([api('/accounts'), api('/transactions/recent')]);
    setUser(profile);
    setAccounts(accountList);
    setTransactions(activity);
    setCustomers(profile.role === 'ADMIN' ? await api('/admin/customers') : []);
  }

  useEffect(() => {
    if (!token) return;
    loadDashboard().catch((error) => {
      localStorage.removeItem('northstar-token');
      setToken(null);
      setLoginError(error.message);
    });
  }, [token]);

  async function signIn(event) {
    event.preventDefault();
    setBusy(true);
    setLoginError('');
    const form = new FormData(event.currentTarget);
    try {
      const result = await api('/auth/login', {
        method: 'POST',
        body: JSON.stringify({ email: form.get('email'), password: form.get('password') }),
      });
      localStorage.setItem('northstar-token', result.token);
      setToken(result.token);
    } catch (error) {
      setLoginError(error.message);
    } finally {
      setBusy(false);
    }
  }

  async function signInWithGoogle(credential) {
    setBusy(true);
    setLoginError('');
    try {
      const result = await api('/auth/google', {
        method: 'POST',
        body: JSON.stringify({ credential }),
      });
      localStorage.setItem('northstar-token', result.token);
      setToken(result.token);
    } catch (error) {
      setLoginError(error.message);
    } finally {
      setBusy(false);
    }
  }

  function signOut() {
    localStorage.removeItem('northstar-token');
    setToken(null);
    setUser(null);
    setAccounts([]);
    setTransactions([]);
    setCustomers([]);
  }

  const totalBalance = accounts.reduce((sum, account) => sum + Number(account.balance), 0);
  const visibleTransactions = transactions.filter((item) =>
    activeAccount === 'all' || item.fromAccountId === Number(activeAccount) || item.toAccountId === Number(activeAccount));

  if (!token) {
    return <Login onSubmit={signIn} onGoogleCredential={signInWithGoogle} error={loginError} busy={busy} />;
  }

  return (
    <div className="app-shell">
      <aside className={`sidebar ${mobileNav ? 'sidebar-open' : ''}`}>
        <a className="brand" href="#overview" aria-label="Northstar Bank home">
          <span className="brand-mark"><Landmark size={19} strokeWidth={2.2} /></span>
          <span>northstar<span className="brand-period">.</span></span>
        </a>
        <div className="sidebar-label">Workspace</div>
        <nav className="side-nav" aria-label="Main navigation">
          <a className="nav-link nav-active" href="#overview" onClick={() => setMobileNav(false)}><LayoutDashboard size={18} /> Overview</a>
          <a className="nav-link" href="#accounts" onClick={() => setMobileNav(false)}><Wallet size={18} /> Accounts</a>
          <a className="nav-link" href="#activity" onClick={() => setMobileNav(false)}><ArrowLeftRight size={18} /> Transactions</a>
          <span className="nav-link nav-disabled" aria-disabled="true"><CreditCard size={18} /> Cards <span className="nav-soon">Soon</span></span>
        </nav>
        <div className="sidebar-bottom">
          <div className="support-line"><span className="support-icon"><CircleHelp size={17} /></span><span><strong>Need a hand?</strong><small>We’re here 24/7</small></span><ArrowRight size={15} /></div>
          <button className="profile-button" onClick={signOut}>
            <span className="avatar">{user?.name?.split(' ').map((part) => part[0]).join('').slice(0, 2) ?? 'NS'}</span>
            <span className="profile-copy"><strong>{user?.name ?? 'Your profile'}</strong><small>{user?.role?.toLowerCase() ?? 'customer'}</small></span>
            <LogOut size={16} className="logout-icon" />
          </button>
        </div>
      </aside>

      {mobileNav && <button className="nav-scrim" aria-label="Close navigation" onClick={() => setMobileNav(false)} />}
      <main className="main-area" id="overview">
        <header className="topbar">
          <button className="icon-button mobile-menu" aria-label="Open navigation" onClick={() => setMobileNav(true)}><Menu size={20} /></button>
          <div className="breadcrumb">Your finances <span>/</span> <strong>Overview</strong></div>
          <div className="topbar-actions">
            <div className="date-label">{new Intl.DateTimeFormat('en-US', { weekday: 'short', month: 'short', day: 'numeric' }).format(new Date())}</div>
          </div>
        </header>

        <div className="content-wrap">
          <section className="welcome-row">
            <div>
              <div className="eyebrow"><span className="live-dot" /> YOUR MONEY, IN MOTION</div>
              <h1>Good {greeting()}, {user?.name?.split(' ')[0] ?? 'there'}<span className="heading-period">.</span></h1>
              <p className="welcome-subtitle">Here’s what’s happening with your money today.</p>
            </div>
            <button className="primary-button" onClick={() => setTransferOpen(true)}><ArrowLeftRight size={17} /> Transfer money</button>
          </section>

          <section className="summary-grid" aria-label="Account summary">
            <article className="balance-panel">
              <div className="panel-topline"><span>Total balance</span><button className="text-button" onClick={() => setActiveAccount('all')}>All accounts <ChevronDown size={15} /></button></div>
              <div className="balance-value">{money(totalBalance)}</div>
              <div className="balance-foot"><span>{accounts.length} linked account{accounts.length === 1 ? '' : 's'}</span><span className="foot-dot">·</span><span>Available balance</span></div>
              <div className="balance-chart"><Suspense fallback={null}><BalanceChart accounts={accounts} /></Suspense></div>
            </article>
            <article className="metric-panel income-panel">
              <div className="metric-icon income-icon"><ArrowDownLeft size={18} /></div>
              <div className="metric-label">Money in <span>LATEST 10</span></div>
              <div className="metric-value">{money(transactions.filter((item) => item.type === 'CREDIT').reduce((sum, item) => sum + Number(item.amount), 0))}</div>
              <div className="metric-note"><span className="metric-mark">↗</span> Across all accounts</div>
              <div className="metric-bars" aria-hidden="true"><i /><i /><i /><i /><i /><i /><i /><i /><i /><i /><i /><i /></div>
            </article>
            <article className="metric-panel outgoing-panel">
              <div className="metric-icon outgoing-icon"><ArrowUpRight size={18} /></div>
              <div className="metric-label">Money out <span>LATEST 10</span></div>
              <div className="metric-value">{money(transactions.filter((item) => item.type === 'DEBIT').reduce((sum, item) => sum + Number(item.amount), 0))}</div>
              <div className="metric-note"><span className="metric-mark neutral-mark">↘</span> Across all accounts</div>
              <div className="metric-bars outgoing-bars" aria-hidden="true"><i /><i /><i /><i /><i /><i /><i /><i /><i /><i /><i /><i /></div>
            </article>
          </section>

          <section className="accounts-section" id="accounts">
            <div className="section-heading"><div><div className="eyebrow section-eyebrow">YOUR PORTFOLIO</div><h2>Your accounts <span>{accounts.length}</span></h2></div>{user?.role === 'ADMIN' && <a className="subtle-button" href="#admin"><Plus size={16} /> Manage accounts</a>}</div>
            <div className="account-grid">
              {accounts.map((account, index) => <AccountCard key={account.id} account={account} index={index} />)}
              {accounts.length === 0 && <div className="empty-state">No accounts are linked to this profile yet.</div>}
            </div>
          </section>

          {user?.role === 'ADMIN' && <AdminPanel customers={customers} onCreated={loadDashboard} onNotice={setNotice} />}

          <section className="activity-section" id="activity">
            <div className="section-heading activity-heading"><div><div className="eyebrow section-eyebrow">THE LATEST</div><h2>Recent activity</h2></div><div className="activity-tools"><select aria-label="Filter transactions by account" value={activeAccount} onChange={(event) => setActiveAccount(event.target.value)}><option value="all">All accounts</option>{accounts.map((account) => <option key={account.id} value={account.id}>{account.name}</option>)}</select></div></div>
            <div className="transactions-table">
              <div className="transaction-header"><span>TRANSACTION</span><span>DATE</span><span>ACCOUNT</span><span>STATUS</span><span className="align-right">AMOUNT</span></div>
              {visibleTransactions.length ? visibleTransactions.map((item) => <TransactionRow key={item.id} transaction={item} accounts={accounts} />) : <div className="empty-state">Your transactions will appear here.</div>}
            </div>
          </section>

          <footer className="page-footer"><span>© 2026 Northstar Bank</span><span><ShieldCheck size={14} /> Role-based access controls active</span><a href="#help">Privacy &amp; security</a></footer>
        </div>
      </main>

      {transferOpen && <TransferDialog accounts={accounts} onClose={() => setTransferOpen(false)} onComplete={async () => { setTransferOpen(false); await loadDashboard(); setNotice('Transfer complete. Your balances are up to date.'); }} />}
      {notice && <div className="toast" role="status"><Check size={16} /> {notice}<button aria-label="Dismiss notification" onClick={() => setNotice('')}><X size={15} /></button></div>}
    </div>
  );
}

function AdminPanel({ customers, onCreated, onNotice }) {
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function createCustomer(event) {
    event.preventDefault();
    setError('');
    setBusy(true);
    const formElement = event.currentTarget;
    const form = new FormData(formElement);
    try {
      await api('/admin/customers', { method: 'POST', body: JSON.stringify({
        name: form.get('name'), email: form.get('email'), password: form.get('password'),
      }) });
      formElement.reset();
      await onCreated();
      onNotice('Customer created successfully.');
    } catch (problem) {
      setError(problem.message);
    } finally {
      setBusy(false);
    }
  }

  async function createAccount(event) {
    event.preventDefault();
    setError('');
    setBusy(true);
    const formElement = event.currentTarget;
    const form = new FormData(formElement);
    try {
      await api('/admin/accounts', { method: 'POST', body: JSON.stringify({
        customerEmail: form.get('customerEmail'), name: form.get('accountName'),
        type: form.get('type'), openingBalance: Number(form.get('openingBalance')),
      }) });
      formElement.reset();
      await onCreated();
      onNotice('Account created successfully.');
    } catch (problem) {
      setError(problem.message);
    } finally {
      setBusy(false);
    }
  }

  return <section className="admin-section" id="admin">
    <div className="section-heading"><div><div className="eyebrow section-eyebrow">ADMINISTRATION</div><h2>Customer &amp; account management</h2></div><span className="admin-count">{customers.length} customers</span></div>
    <div className="admin-grid">
      <form className="admin-form" onSubmit={createCustomer}>
        <h3>New customer</h3>
        <label htmlFor="customer-name">Full name</label><input id="customer-name" name="name" maxLength="120" required />
        <label htmlFor="customer-email">Email address</label><input id="customer-email" name="email" type="email" maxLength="190" required />
        <label htmlFor="customer-password">Temporary password <span>(12+ characters)</span></label><input id="customer-password" name="password" type="password" minLength="12" maxLength="72" required />
        <button className="subtle-button" type="submit" disabled={busy}><Plus size={15} /> Create customer</button>
      </form>
      <form className="admin-form" onSubmit={createAccount}>
        <h3>New account</h3>
        <label htmlFor="account-customer">Customer</label><select id="account-customer" name="customerEmail" required>{customers.map((customer) => <option key={customer.id} value={customer.email}>{customer.name} · {customer.email}</option>)}</select>
        <label htmlFor="account-name">Account name</label><input id="account-name" name="accountName" maxLength="80" placeholder="Everyday checking" required />
        <div className="admin-inline-fields"><span><label htmlFor="account-type">Type</label><select id="account-type" name="type"><option value="CHECKING">Checking</option><option value="SAVINGS">Savings</option></select></span><span><label htmlFor="account-opening-balance">Opening balance</label><input id="account-opening-balance" name="openingBalance" type="number" min="0" step="0.01" defaultValue="0" required /></span></div>
        <button className="subtle-button" type="submit" disabled={busy}><Plus size={15} /> Create account</button>
      </form>
      {error && <div className="form-error admin-error" role="alert">{error}</div>}
    </div>
  </section>;
}

function greeting() {
  const hour = new Date().getHours();
  return hour < 12 ? 'morning' : hour < 17 ? 'afternoon' : 'evening';
}

function Login({ onSubmit, onGoogleCredential, error, busy }) {
  const [showPassword, setShowPassword] = useState(false);
  const [recoveryBusy, setRecoveryBusy] = useState(false);
  const [recoveryError, setRecoveryError] = useState('');
  const [recoveryMessage, setRecoveryMessage] = useState('');
  const resetParams = new URLSearchParams(window.location.search);
  const [mode, setMode] = useState(() => resetParams.has('token') ? 'reset' : 'login');
  const [recoveryEmail, setRecoveryEmail] = useState(() => resetParams.get('email') ?? '');
  const [resetToken] = useState(() => resetParams.get('token') ?? '');
  const [googleSetupNotice, setGoogleSetupNotice] = useState('');
  const googleButton = useRef(null);
  const googleCredentialHandler = useRef(onGoogleCredential);
  const googleClientId = import.meta.env.VITE_GOOGLE_CLIENT_ID ?? '';

  useEffect(() => {
    googleCredentialHandler.current = onGoogleCredential;
  }, [onGoogleCredential]);

  useEffect(() => {
    if (!googleClientId || !googleButton.current) return undefined;
    let active = true;
    const renderButton = () => {
      if (!active || !googleButton.current || !window.google?.accounts?.id) return;
      window.google.accounts.id.initialize({
        client_id: googleClientId,
        callback: (response) => {
          if (response.credential) googleCredentialHandler.current(response.credential);
        },
      });
      window.google.accounts.id.renderButton(googleButton.current, {
        type: 'standard', theme: 'outline', size: 'large', text: 'continue_with',
        shape: 'rectangular', logo_alignment: 'left', width: googleButton.current.clientWidth,
      });
    };

    let script = document.getElementById('google-identity-services');
    if (window.google?.accounts?.id) {
      renderButton();
    } else if (script) {
      script.addEventListener('load', renderButton, { once: true });
    } else {
      script = document.createElement('script');
      script.id = 'google-identity-services';
      script.src = 'https://accounts.google.com/gsi/client';
      script.async = true;
      script.defer = true;
      script.addEventListener('load', renderButton, { once: true });
      document.head.appendChild(script);
    }

    return () => {
      active = false;
      if (googleButton.current) googleButton.current.replaceChildren();
    };
  }, [googleClientId]);

  async function requestReset(event) {
    event.preventDefault();
    setRecoveryError('');
    setRecoveryMessage('');
    setRecoveryBusy(true);
    const form = new FormData(event.currentTarget);
    const email = String(form.get('email')).trim();
    setRecoveryEmail(email);
    try {
      await api('/auth/password/forgot', {
        method: 'POST',
        body: JSON.stringify({ email }),
      });
      setRecoveryMessage('If that address is registered, a reset link has been sent. In local Compose, check the inbox below.');
    } catch (problem) {
      setRecoveryError(problem.message);
    } finally {
      setRecoveryBusy(false);
    }
  }

  async function submitReset(event) {
    event.preventDefault();
    setRecoveryError('');
    setRecoveryMessage('');
    const form = new FormData(event.currentTarget);
    const password = String(form.get('password'));
    if (password !== form.get('confirmPassword')) {
      setRecoveryError('Those passwords do not match.');
      return;
    }

    setRecoveryBusy(true);
    try {
      await api('/auth/password/reset', {
        method: 'POST',
        body: JSON.stringify({ email: recoveryEmail, token: resetToken, newPassword: password }),
      });
      window.history.replaceState(null, '', window.location.pathname);
      setMode('login');
      setRecoveryMessage('Password updated. Sign in with your new password.');
    } catch (problem) {
      setRecoveryError(problem.message);
    } finally {
      setRecoveryBusy(false);
    }
  }

  function returnToLogin() {
    setMode('login');
    setRecoveryError('');
    setRecoveryMessage('');
  }

  return <main className="login-page">
    <div className="login-art" aria-hidden="true"><div className="art-orbit orbit-one" /><div className="art-orbit orbit-two" /><div className="art-sun" /><div className="art-caption"><span>01 / 03</span><strong>Make room<br />for what’s next.</strong><small>Thoughtful banking, built around you.</small></div><div className="art-grid" /></div>
    <div className="login-side"><a className="brand login-brand" href="#home"><span className="brand-mark"><Landmark size={19} /></span><span>northstar<span className="brand-period">.</span></span></a>
      <div className="login-form-wrap"><div className="eyebrow"><span className="live-dot" /> {mode === 'login' ? 'SECURE MEMBER ACCESS' : 'ACCOUNT RECOVERY'}</div>
        <h1>{mode === 'login' ? <>Welcome<br />back<span className="heading-period">.</span></> : mode === 'forgot' ? <>Reset your<br />password<span className="heading-period">.</span></> : <>Choose a new<br />password<span className="heading-period">.</span></>}</h1>
        <p className="login-intro">{mode === 'login' ? 'Your financial picture, right where you left it.' : mode === 'forgot' ? 'We’ll send a secure, one-time reset link to your email.' : `Set a new password for ${recoveryEmail}.`}</p>
        {mode === 'login' && <form className="login-form" onSubmit={onSubmit}>
          <label htmlFor="email">Email address</label><input id="email" name="email" type="email" placeholder="you@example.com" autoComplete="username" required />
          <div className="password-label"><label htmlFor="password">Password</label><button type="button" onClick={() => { setMode('forgot'); setRecoveryError(''); setRecoveryMessage(''); }}>Forgot password?</button></div>
          <div className="password-field"><input id="password" name="password" type={showPassword ? 'text' : 'password'} placeholder="Enter your password" autoComplete="current-password" required /><button type="button" onClick={() => setShowPassword(!showPassword)}>{showPassword ? 'Hide' : 'Show'}</button></div>
          {error && <div className="form-error" role="alert">{error}</div>}
          {recoveryMessage && <div className="form-message" role="status">{recoveryMessage}</div>}
          <button className="primary-button login-submit" type="submit" disabled={busy}>{busy ? 'Signing in…' : 'Sign in'} <ArrowRight size={17} /></button>
        </form>}
        {mode === 'forgot' && <form className="login-form" onSubmit={requestReset}>
          <label htmlFor="recovery-email">Email address</label><input id="recovery-email" name="email" type="email" placeholder="you@example.com" autoComplete="email" value={recoveryEmail} onChange={(event) => setRecoveryEmail(event.target.value)} required />
          {recoveryError && <div className="form-error" role="alert">{recoveryError}</div>}
          {recoveryMessage && <div className="form-message" role="status">{recoveryMessage} <a href="http://localhost:8025" target="_blank" rel="noreferrer">Open local inbox</a></div>}
          <button className="primary-button login-submit" type="submit" disabled={recoveryBusy}>{recoveryBusy ? 'Sending…' : 'Send reset link'} <ArrowRight size={17} /></button>
          <button className="login-back" type="button" onClick={returnToLogin}>Back to sign in</button>
        </form>}
        {mode === 'reset' && <form className="login-form" onSubmit={submitReset}>
          {!resetToken && <div className="form-error" role="alert">This reset link is missing its token. Request a new one to continue.</div>}
          <label htmlFor="new-password">New password</label><input id="new-password" name="password" type="password" autoComplete="new-password" minLength="12" maxLength="72" required />
          <label htmlFor="confirm-password">Confirm new password</label><input id="confirm-password" name="confirmPassword" type="password" autoComplete="new-password" minLength="12" maxLength="72" required />
          {recoveryError && <div className="form-error" role="alert">{recoveryError}</div>}
          <button className="primary-button login-submit" type="submit" disabled={recoveryBusy || !resetToken}>{recoveryBusy ? 'Updating…' : 'Update password'} <ArrowRight size={17} /></button>
          <button className="login-back" type="button" onClick={returnToLogin}>Back to sign in</button>
        </form>}
        {mode !== 'login' && <div className="login-security"><ShieldCheck size={17} /><span>Reset links expire after 20 minutes and can only be used once.</span></div>}
        {mode === 'login' && <>
          <div className="google-divider"><span>OR CONTINUE WITH</span></div>
          {googleClientId
            ? <div className="google-button-slot" ref={googleButton} />
            : <button className="google-login-fallback" type="button" onClick={() => setGoogleSetupNotice('Google sign-in needs a Google OAuth client ID. Set GOOGLE_CLIENT_ID in the project .env file, then restart the app.')}>
              <GoogleMark /> <span>Continue with Google</span>
            </button>}
          {googleSetupNotice && <div className="form-error" role="status">{googleSetupNotice}</div>}
          <div className="login-security"><ShieldCheck size={17} /><span>Password-protected sign-in with expiring access tokens.</span></div>
        </>}
      </div><div className="login-foot"><span>© 2026 Northstar Bank</span><a href="#support">Get support <ArrowRight size={13} /></a></div>
    </div>
  </main>;
}

function GoogleMark() {
  return <svg className="google-mark" viewBox="0 0 48 48" aria-hidden="true">
    <path fill="#4285F4" d="M43.6 24.5c0-1.4-.1-2.8-.4-4.1H24v7.8h11a9.4 9.4 0 0 1-4.1 6.2v5.1h6.7c3.9-3.6 6-8.8 6-15Z" />
    <path fill="#34A853" d="M24 44c5.5 0 10.1-1.8 13.5-4.8l-6.7-5.1c-1.9 1.3-4.2 2-6.8 2-5.2 0-9.6-3.5-11.2-8.2H5.9v5.3A20 20 0 0 0 24 44Z" />
    <path fill="#FBBC05" d="M12.8 27.9a12 12 0 0 1 0-7.7v-5.3H5.9a20 20 0 0 0 0 18.3l6.9-5.3Z" />
    <path fill="#EA4335" d="M24 12c3 0 5.7 1 7.8 3.1l5.8-5.8A19.2 19.2 0 0 0 24 4 20 20 0 0 0 5.9 14.9l6.9 5.3C14.4 15.5 18.8 12 24 12Z" />
  </svg>;
}

function AccountCard({ account }) {
  const checking = account.type === 'CHECKING';
  return <article className={`account-card ${checking ? 'account-checking' : 'account-savings'}`}>
    <div className="account-card-top"><span className={`account-type-icon ${checking ? 'checking-type' : 'savings-type'}`}>{checking ? <Wallet size={17} /> : <Sparkles size={17} />}</span><span className="account-status"><i /> ACTIVE</span></div>
    <div className="account-name">{account.name}</div><div className="account-number">•••• {account.accountNumber?.slice(-4) ?? '0000'} <span>·</span> {account.type?.toLowerCase()}</div>
    <div className="account-card-bottom"><strong>{money(account.balance)}</strong><span className="account-arrow"><ArrowUpRight size={16} /></span></div>
    <div className="account-decoration" aria-hidden="true"><i /><i /><i /></div>
  </article>;
}

function TransactionRow({ transaction, accounts }) {
  const outgoing = transaction.type === 'DEBIT';
  const account = accounts.find((item) => item.id === (outgoing ? transaction.fromAccountId : transaction.toAccountId));
  const date = new Date(transaction.createdAt);
  const title = transaction.description || (outgoing ? 'Payment' : 'Deposit');
  return <div className="transaction-row">
    <span className="transaction-name"><i className={`transaction-icon ${outgoing ? 'tx-out' : 'tx-in'}`}>{outgoing ? <ArrowUpRight size={16} /> : <ArrowDownLeft size={16} />}</i><span><strong>{title}</strong><small>{transaction.counterparty ?? (outgoing ? 'Transfer' : 'Incoming transfer')}</small></span></span>
    <span className="transaction-date">{Number.isNaN(date.getTime()) ? 'Recently' : new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric', year: 'numeric' }).format(date)}</span>
    <span className="transaction-account">{account?.name ?? 'Account'}</span><span className="transaction-status"><i /> {transaction.status ?? 'Completed'}</span>
    <strong className={`transaction-amount ${outgoing ? 'amount-out' : 'amount-in'}`}>{outgoing ? '−' : '+'}{money(transaction.amount)}</strong>
  </div>;
}

function TransferDialog({ accounts, onClose, onComplete }) {
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  async function submit(event) {
    event.preventDefault();
    setError('');
    setBusy(true);
    const form = new FormData(event.currentTarget);
    try {
      await api('/transactions/transfer', { method: 'POST', body: JSON.stringify({
        fromAccountId: Number(form.get('fromAccountId')),
        toAccountNumber: form.get('toAccountNumber'),
        amount: Number(form.get('amount')),
        description: form.get('description'),
      }) });
      await onComplete();
    } catch (problem) {
      setError(problem.message);
    } finally {
      setBusy(false);
    }
  }
  return <div className="modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose(); }}><section className="transfer-modal" role="dialog" aria-modal="true" aria-labelledby="transfer-title"><header><div><div className="eyebrow section-eyebrow">MOVE MONEY</div><h2 id="transfer-title">Make a transfer</h2></div><button className="icon-button" aria-label="Close transfer dialog" onClick={onClose}><X size={19} /></button></header>
    <form onSubmit={submit}><label htmlFor="fromAccountId">From account</label><select id="fromAccountId" name="fromAccountId" required>{accounts.map((account) => <option key={account.id} value={account.id}>{account.name} · {money(account.balance)}</option>)}</select>
      <label htmlFor="toAccountNumber">Recipient account number</label><input id="toAccountNumber" name="toAccountNumber" placeholder="Enter account number" required />
      <div className="amount-label"><label htmlFor="amount">Amount</label><span>USD</span></div><input id="amount" name="amount" type="number" min="0.01" step="0.01" placeholder="0.00" required />
      <label htmlFor="description">Note <span className="optional-label">Optional</span></label><input id="description" name="description" maxLength="120" placeholder="What’s this for?" />
      {error && <div className="form-error" role="alert">{error}</div>}<button className="primary-button transfer-submit" type="submit" disabled={busy}>{busy ? 'Processing…' : 'Review transfer'} <ArrowRight size={17} /></button>
    </form><div className="transfer-disclaimer"><ShieldCheck size={15} /> Transfers are processed securely.</div></section></div>;
}

export default App;