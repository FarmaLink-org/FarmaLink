import React, { useEffect, useState } from 'react';
import { AlertTriangle, HelpCircle, Trash2, X } from 'lucide-react';
import { Button } from './Primitives';

interface ModalProps {
  title: string;
  subtitle?: string;
  onClose: () => void;
  wide?: boolean;
  children: React.ReactNode;
  footer?: React.ReactNode;
}

export const Modal: React.FC<ModalProps> = ({ title, subtitle, onClose, wide, children, footer }) => {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => e.key === 'Escape' && onClose();
    document.addEventListener('keydown', onKey);
    const prev = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    return () => {
      document.removeEventListener('keydown', onKey);
      document.body.style.overflow = prev;
    };
  }, [onClose]);

  return (
    <div className="fl-modal-back" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div className={`fl-modal ${wide ? 'wide' : ''}`} role="dialog" aria-modal="true" aria-label={title}>
        <div className="fl-modal-head">
          <div>
            <h3>{title}</h3>
            {subtitle && <p>{subtitle}</p>}
          </div>
          <button type="button" className="fl-icon-btn" onClick={onClose} aria-label="Close">
            <X size={18} />
          </button>
        </div>
        <div className="fl-modal-body">{children}</div>
        {footer && <div className="fl-modal-foot">{footer}</div>}
      </div>
    </div>
  );
};

interface ConfirmProps {
  title: string;
  message: React.ReactNode;
  confirmLabel: string;
  tone?: 'danger' | 'info' | 'warn';
  /** Si se indica, pide un texto obligatorio (p. ej. motivo de anulación). */
  reasonLabel?: string;
  onConfirm: (reason: string) => Promise<void> | void;
  onCancel: () => void;
}

export const ConfirmDialog: React.FC<ConfirmProps> = ({ title, message, confirmLabel, tone = 'info', reasonLabel, onConfirm, onCancel }) => {
  const [busy, setBusy] = useState(false);
  const [reason, setReason] = useState('');
  const Icon = tone === 'danger' ? Trash2 : tone === 'warn' ? AlertTriangle : HelpCircle;
  const needsReason = Boolean(reasonLabel);
  const disabled = busy || (needsReason && reason.trim().length < 5);

  const run = async () => {
    setBusy(true);
    try {
      await onConfirm(reason);
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal
      title={title}
      onClose={busy ? () => undefined : onCancel}
      footer={
        <>
          <Button variant="secondary" onClick={onCancel} disabled={busy}>Cancel</Button>
          <Button variant={tone === 'danger' ? 'danger' : 'primary'} onClick={run} loading={busy} disabled={disabled}>{confirmLabel}</Button>
        </>
      }
    >
      <div className="fl-row" style={{ alignItems: 'flex-start', flexWrap: 'nowrap', gap: 14 }}>
        <div className={`fl-confirm-ico ${tone}`}><Icon size={22} /></div>
        <div style={{ flex: 1 }}>
          <div className="fl-muted" style={{ fontSize: '0.92rem' }}>{message}</div>
          {needsReason && (
            <label className="fl-field fl-mt">
              {reasonLabel}
              <textarea className="fl-textarea" value={reason} onChange={(e) => setReason(e.target.value)} placeholder="At least 5 characters" autoFocus />
            </label>
          )}
        </div>
      </div>
    </Modal>
  );
};
