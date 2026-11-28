import React, { useEffect, useMemo, useState } from 'react';
import { Eye, EyeOff, Handshake, Stethoscope, Wallet, ArrowRight, Check, ShieldCheck, LockKeyhole, Mail, Building2, UserRound } from 'lucide-react';
import { farmaLinkApi } from '../services/apiClient';
import { useAuth } from '../auth/AuthContext';
import { Alert, Button } from '../components/ui/Primitives';
import { LogoMark } from '../components/layout/Logo';

type Svc = 'checking' | 'on' | 'off';
type Mode = 'login' | 'register';
type PasswordRule = { label: string; test: (value: string) => boolean };

const passwordRules: PasswordRule[] = [
  { label: 'At least 8 characters', test: value => value.length >= 8 },
  { label: 'One uppercase letter (A–Z)', test: value => /[A-Z]/.test(value) },
  { label: 'One lowercase letter (a–z)', test: value => /[a-z]/.test(value) },
  { label: 'One number (0–9)', test: value => /\d/.test(value) },
  { label: 'One special character (!@#$%)', test: value => /[^\w\s]/.test(value) },
];

export const LoginPage: React.FC = () => {
  const { signIn } = useAuth();
  const [mode, setMode] = useState<Mode>('login');
  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [fullName, setFullName] = useState('');
  const [organizationName, setOrganizationName] = useState('');
  const [role, setRole] = useState<'COMPANY' | 'PHARMACY'>('COMPANY');
  const [showPwd, setShowPwd] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [identityUp, setIdentityUp] = useState<Svc>('checking');
  const [orgUp, setOrgUp] = useState<Svc>('checking');

  const passwordChecks = useMemo(() => passwordRules.map(rule => ({ ...rule, valid: rule.test(password) })), [password]);
  const passwordIsValid = passwordChecks.every(rule => rule.valid);

  useEffect(() => {
    farmaLinkApi.getIdentityHealth().then(() => setIdentityUp('on')).catch(() => setIdentityUp('off'));
    farmaLinkApi.getOrganizationHealth().then(() => setOrgUp('on')).catch(() => setOrgUp('off'));
  }, []);

  const validate = () => {
    const next: Record<string, string> = {};
    if (mode === 'register' && fullName.trim().length < 2) next.fullName = 'Please enter your full name (at least 2 characters).';
    if (mode === 'register' && !organizationName.trim()) next.organizationName = 'Organization name is required.';
    if (!identifier.trim()) next.identifier = mode === 'login' ? 'Enter your email or username.' : 'Work email is required.';
    else if (mode === 'register' && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(identifier.trim())) next.identifier = 'Enter a valid email address.';
    if (!password) next.password = 'Password is required.';
    else if (mode === 'register' && !passwordIsValid) next.password = 'Please meet all password requirements.';
    setFieldErrors(next);
    return Object.keys(next).length === 0;
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    if (!validate()) return;
    setLoading(true);
    try {
      const result = mode === 'login'
        ? await farmaLinkApi.loginWithMicroservices({ identifier: identifier.trim(), password, useActiveDirectory: false })
        : await farmaLinkApi.registerAccount({ fullName: fullName.trim(), email: identifier.trim(), password, role, organizationName: organizationName.trim() });
      if (!result.organizationContext) throw new Error('Your account was authenticated, but workspace information could not be loaded. Please try again.');
      signIn(result);
      window.location.hash = '#/dashboard';
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Something went wrong. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  const switchMode = (next: Mode) => {
    setMode(next);
    setError(null);
    setFieldErrors({});
    setPassword('');
  };
  const updateField = (key: string, setter: (value: string) => void) => (value: string) => {
    setter(value);
    setFieldErrors(current => ({ ...current, [key]: '' }));
    setError(null);
  };
  const dot = (status: Svc) => status === 'on' ? 'on' : status === 'off' ? 'off' : '';

  return (
    <div className="fl-login">
      <section className="fl-login-art" aria-label="FarmaLink introduction">
        <div className="fl-login-brand">
          <div className="fl-brand-mark"><LogoMark /></div>
          <div><div className="fl-brand-title">FarmaLink</div><div className="fl-brand-sub">HEALTHCARE BENEFITS PLATFORM</div></div>
        </div>
        <div className="fl-login-story">
          <span className="fl-eyebrow"><span /> SMARTER BENEFITS. BETTER CARE.</span>
          <h2>Healthcare benefits,<br /><em>beautifully connected.</em></h2>
          <p>One secure workspace to manage pharmacy benefits, employee purchases and payroll reconciliation.</p>
          <div className="fl-points">
            <div className="fl-point"><span className="fl-point-ico"><Stethoscope size={19} /></span><span><strong>Benefit validation</strong>Verify eligible purchases and benefit limits.</span></div>
            <div className="fl-point"><span className="fl-point-ico"><Wallet size={19} /></span><span><strong>Payroll reconciliation</strong>Review and approve monthly deductions.</span></div>
            <div className="fl-point"><span className="fl-point-ico"><Handshake size={19} /></span><span><strong>Connected organizations</strong>Bring companies, branches and pharmacies together.</span></div>
          </div>
        </div>
        <div className="fl-login-foot"><span>© {new Date().getFullYear()} FarmaLink</span><span><ShieldCheck size={14} /> Secure workspace</span></div>
        <div className="fl-art-orb orb-one" /><div className="fl-art-orb orb-two" />
      </section>

      <section className="fl-login-form-wrap">
        <div className="fl-login-card">
          <div className="fl-mobile-brand"><div className="fl-brand-mark"><LogoMark /></div><strong>FarmaLink</strong></div>
          <div className="fl-auth-switch" role="tablist" aria-label="Authentication options">
            <button type="button" role="tab" aria-selected={mode === 'login'} className={mode === 'login' ? 'active' : ''} onClick={() => switchMode('login')}>Sign in</button>
            <button type="button" role="tab" aria-selected={mode === 'register'} className={mode === 'register' ? 'active' : ''} onClick={() => switchMode('register')}>Create account</button>
          </div>
          <div className="fl-login-heading">
            <span className="fl-form-kicker">{mode === 'login' ? 'YOUR WORKSPACE AWAITS' : 'GET STARTED WITH FARMLINK'}</span>
            <h1>{mode === 'login' ? 'Welcome back' : 'Create your account'}</h1>
            <p>{mode === 'login' ? 'Enter your credentials to access your workspace.' : 'Set up your organization workspace in just a few steps.'}</p>
          </div>

          <form onSubmit={handleSubmit} className="fl-form" noValidate>
            {mode === 'register' && <>
              <label className="fl-field" htmlFor="fullName">
                <span className="fl-field-label">Full name <span className="fl-required" aria-hidden="true">*</span></span>
                <span className="fl-input-wrap"><UserRound size={17} /><input id="fullName" required minLength={2} className={`fl-input ${fieldErrors.fullName ? 'is-invalid' : ''}`} autoComplete="name" value={fullName} onChange={e => updateField('fullName', setFullName)(e.target.value)} placeholder="e.g. Alex Morgan" aria-invalid={!!fieldErrors.fullName} /></span>
                {fieldErrors.fullName && <span className="err" role="alert">{fieldErrors.fullName}</span>}
              </label>
              <label className="fl-field" htmlFor="organizationName">
                <span className="fl-field-label">Organization name <span className="fl-required" aria-hidden="true">*</span></span>
                <span className="fl-input-wrap"><Building2 size={17} /><input id="organizationName" required className={`fl-input ${fieldErrors.organizationName ? 'is-invalid' : ''}`} value={organizationName} onChange={e => updateField('organizationName', setOrganizationName)(e.target.value)} placeholder="Company or pharmacy name" aria-invalid={!!fieldErrors.organizationName} /></span>
                {fieldErrors.organizationName && <span className="err" role="alert">{fieldErrors.organizationName}</span>}
              </label>
              <label className="fl-field" htmlFor="accountType">
                <span className="fl-field-label">Account type</span>
                <select id="accountType" className="fl-input" value={role} onChange={e => setRole(e.target.value as 'COMPANY' | 'PHARMACY')}><option value="COMPANY">Company</option><option value="PHARMACY">Pharmacy</option></select>
              </label>
            </>}
            <label className="fl-field" htmlFor="identifier">
              <span className="fl-field-label">{mode === 'login' ? 'Email or username' : 'Work email'} <span className="fl-required" aria-hidden="true">*</span></span>
              <span className="fl-input-wrap"><Mail size={17} /><input id="identifier" required type={mode === 'login' ? 'text' : 'email'} className={`fl-input ${fieldErrors.identifier ? 'is-invalid' : ''}`} autoComplete="username" value={identifier} onChange={e => updateField('identifier', setIdentifier)(e.target.value)} placeholder={mode === 'login' ? 'name@company.com or username' : 'name@company.com'} aria-invalid={!!fieldErrors.identifier} /></span>
              {fieldErrors.identifier && <span className="err" role="alert">{fieldErrors.identifier}</span>}
            </label>
            <label className="fl-field" htmlFor="password">
              <span className="fl-field-label">Password <span className="fl-required" aria-hidden="true">*</span></span>
              <span className={`fl-input-wrap fl-password-wrap ${fieldErrors.password ? 'has-error' : ''}`}><LockKeyhole size={17} /><input id="password" required type={showPwd ? 'text' : 'password'} className={`fl-input ${fieldErrors.password ? 'is-invalid' : ''}`} autoComplete={mode === 'login' ? 'current-password' : 'new-password'} value={password} onChange={e => updateField('password', setPassword)(e.target.value)} placeholder={mode === 'register' ? 'Create a strong password' : 'Enter your password'} aria-invalid={!!fieldErrors.password} aria-describedby={mode === 'register' ? 'password-requirements' : undefined} /><button className="fl-password-toggle" type="button" onClick={() => setShowPwd(v => !v)} aria-label={showPwd ? 'Hide password' : 'Show password'}>{showPwd ? <EyeOff size={18} /> : <Eye size={18} />}</button></span>
              {fieldErrors.password && <span className="err" role="alert">{fieldErrors.password}</span>}
            </label>

            {mode === 'register' && <div className="fl-password-guide" id="password-requirements">
              <div className="fl-password-guide-head"><strong>Password requirements</strong><span>{passwordChecks.filter(rule => rule.valid).length}/{passwordRules.length} completed</span></div>
              <div className="fl-password-meter"><span style={{ width: `${passwordChecks.filter(rule => rule.valid).length / passwordRules.length * 100}%` }} /></div>
              <ul>{passwordChecks.map(rule => <li key={rule.label} className={rule.valid ? 'valid' : ''}><span className="fl-rule-check">{rule.valid && <Check size={11} />}</span>{rule.label}</li>)}</ul>
              {password.length > 0 && !passwordIsValid && <p className="fl-password-note">Complete all requirements to enable account creation.</p>}
            </div>}

            {error && <Alert tone="danger" title="We couldn't complete your request">{error}</Alert>}
            <Button type="submit" block loading={loading} disabled={loading || (mode === 'register' && password.length > 0 && !passwordIsValid)}>{loading ? (mode === 'login' ? 'Signing in…' : 'Creating account…') : (mode === 'login' ? 'Sign in to your workspace' : 'Create account')} <ArrowRight size={17} /></Button>
          </form>

          <div className="fl-login-security"><ShieldCheck size={16} /><span>Your information is protected with secure authentication.</span></div>
        </div>
      </section>
    </div>
  );
};
