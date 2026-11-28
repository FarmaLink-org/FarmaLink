import React from 'react';
import { AlertTriangle, CheckCircle2, FlaskConical, Info, Radio, Search, XCircle } from 'lucide-react';

type Variant = 'primary' | 'secondary' | 'ghost' | 'danger' | 'success';

interface ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: Variant;
  size?: 'md' | 'sm';
  block?: boolean;
  loading?: boolean;
  icon?: React.ReactNode;
}

export const Button: React.FC<ButtonProps> = ({ variant = 'primary', size = 'md', block, loading, icon, children, className = '', disabled, type = 'button', ...rest }) => {
  const v = variant === 'primary' ? '' : `fl-btn-${variant}`;
  return (
    <button type={type} className={`fl-btn ${v} ${size === 'sm' ? 'fl-btn-sm' : ''} ${block ? 'fl-btn-block' : ''} ${className}`} disabled={disabled || loading} {...rest}>
      {loading ? <span className={`fl-spinner ${variant === 'secondary' || variant === 'ghost' ? 'dark' : ''}`} /> : icon}
      {children}
    </button>
  );
};

type Tone = 'ok' | 'warn' | 'danger' | 'info' | 'neutral' | 'violet';

export const Badge: React.FC<{ tone?: Tone; children: React.ReactNode; dot?: boolean }> = ({ tone = 'neutral', children, dot = true }) => (
  <span className={`fl-badge fl-badge-${tone} ${dot ? '' : 'nodot'}`}>{children}</span>
);

/** Source labels are intentionally omitted from customer-facing UI. */
export const SourceTag: React.FC<{ kind: 'mock' | 'live'; label?: string }> = () => null;

export const PageHeader: React.FC<{ title: string; subtitle?: string; source?: 'mock' | 'live' | null; actions?: React.ReactNode }> = ({ title, subtitle, source, actions }) => (
  <div className="fl-page-head">
    <div>
      <h1 className="fl-page-title">{title}{source && <SourceTag kind={source} />}</h1>
      {subtitle && <p className="fl-page-sub">{subtitle}</p>}
    </div>
    {actions && <div className="fl-page-actions">{actions}</div>}
  </div>
);

export const Card: React.FC<{ title?: string; subtitle?: string; actions?: React.ReactNode; children: React.ReactNode; flush?: boolean; className?: string }> = ({ title, subtitle, actions, children, flush, className = '' }) => (
  <section className={`fl-card ${className}`}>
    {(title || actions) && (
      <div className="fl-card-head">
        <div>
          {title && <h3>{title}</h3>}
          {subtitle && <p>{subtitle}</p>}
        </div>
        {actions}
      </div>
    )}
    <div className={flush ? '' : 'fl-card-body'} style={flush ? { paddingTop: title ? 14 : 0 } : undefined}>{children}</div>
  </section>
);

export const EmptyState: React.FC<{ icon?: React.ReactNode; title: string; message?: string; action?: React.ReactNode }> = ({ icon, title, message, action }) => (
  <div className="fl-empty">
    <div className="fl-empty-ico">{icon ?? <Search size={26} />}</div>
    <h4>{title}</h4>
    {message && <p>{message}</p>}
    {action}
  </div>
);

export const Skeleton: React.FC<{ h?: number; w?: string | number; style?: React.CSSProperties }> = ({ h = 16, w = '100%', style }) => (
  <div className="fl-skel" style={{ height: h, width: w, ...style }} />
);

export const SkeletonCards: React.FC<{ count?: number }> = ({ count = 4 }) => (
  <div className="fl-grid fl-grid-kpis">
    {Array.from({ length: count }).map((_, i) => (
      <div key={i} className="fl-card fl-kpi">
        <Skeleton h={12} w="55%" />
        <Skeleton h={30} w="70%" />
        <Skeleton h={10} w="45%" />
      </div>
    ))}
  </div>
);

export const TableSkeleton: React.FC<{ rows?: number }> = ({ rows = 5 }) => (
  <div style={{ padding: '8px 22px 22px', display: 'flex', flexDirection: 'column', gap: 14 }}>
    {Array.from({ length: rows }).map((_, i) => <Skeleton key={i} h={22} />)}
  </div>
);

export const Alert: React.FC<{ tone?: 'info' | 'warn' | 'danger' | 'ok'; title?: string; children?: React.ReactNode; action?: React.ReactNode }> = ({ tone = 'info', title, children, action }) => {
  const Icon = tone === 'ok' ? CheckCircle2 : tone === 'danger' ? XCircle : tone === 'warn' ? AlertTriangle : Info;
  return (
    <div className={`fl-alert fl-alert-${tone}`} role={tone === 'danger' ? 'alert' : undefined}>
      <Icon size={18} />
      <div style={{ flex: 1 }}>
        {title && <strong>{title}</strong>}
        {children}
      </div>
      {action}
    </div>
  );
};

export const ErrorState: React.FC<{ message: string; onRetry?: () => void }> = ({ message, onRetry }) => (
  <Alert tone="danger" title="Unable to load information" action={onRetry && <Button size="sm" variant="secondary" onClick={onRetry}>Retry</Button>}>
    {message}
  </Alert>
);

export const Progress: React.FC<{ value: number; tone?: 'auto' | 'info' | 'ok' | 'warn' | 'danger'; showLabel?: boolean }> = ({ value, tone = 'auto', showLabel = true }) => {
  const v = Math.max(0, Math.min(100, value));
  const t = tone === 'auto' ? (value >= 100 ? 'danger' : value >= 85 ? 'warn' : 'ok') : tone;
  return (
    <div className="fl-progress-row">
      <div className={`fl-progress ${t}`} style={{ flex: 1 }} role="progressbar" aria-valuenow={Math.round(v)} aria-valuemin={0} aria-valuemax={100}><span style={{ width: `${v}%` }} /></div>
      {showLabel && <small>{Math.round(value)}%</small>}
    </div>
  );
};

export const Tabs: React.FC<{ tabs: { id: string; label: string; count?: number; icon?: React.ReactNode }[]; value: string; onChange: (id: string) => void }> = ({ tabs, value, onChange }) => (
  <div className="fl-tabs" role="tablist">
    {tabs.map((t) => (
      <button key={t.id} type="button" role="tab" aria-selected={value === t.id} className={`fl-tab ${value === t.id ? 'active' : ''}`} onClick={() => onChange(t.id)}>
        {t.icon}{t.label}{t.count !== undefined && <Badge tone="neutral" dot={false}>{t.count}</Badge>}
      </button>
    ))}
  </div>
);

export const SearchBox: React.FC<{ value: string; onChange: (v: string) => void; placeholder?: string }> = ({ value, onChange, placeholder = 'Search…' }) => (
  <div className="fl-search">
    <Search size={16} />
    <input className="fl-input" value={value} onChange={(e) => onChange(e.target.value)} placeholder={placeholder} aria-label={placeholder} />
  </div>
);

/** Campo de formulario con etiqueta, ayuda y error. */
export const Field: React.FC<{ label: string; hint?: string; error?: string | null; span2?: boolean; children: React.ReactNode }> = ({ label, hint, error, span2, children }) => (
  <label className={`fl-field ${span2 ? 'fl-span-2' : ''}`}>
    {label}
    {children}
    {hint && !error && <span className="hint">{hint}</span>}
    {error && <span className="err">{error}</span>}
  </label>
);
