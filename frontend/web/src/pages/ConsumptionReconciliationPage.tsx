import React, { useState } from 'react';

export const ConsumptionReconciliationPage: React.FC = () => {
  const [reconciliationStatus, setReconciliationStatus] = useState<string>('Borrador del mes');

  return (
    <section className="fl-card">
      <h2 style={{ marginTop: 0, color: 'var(--fl-primary-dark)' }}>
        Registro de Consumo en Línea y Conciliación para Rol de Pagos
      </h2>
      <p style={{ color: 'var(--fl-text-muted)' }}>
        RF-06 a RF-10 y RF-14: Validación de cupo en tiempo real, visibilidad compartida y aprobación de descuentos.
      </p>
      <p>
        <strong>Estado actual de conciliación:</strong>{' '}
        <span className="fl-status-warn">{reconciliationStatus}</span>
      </p>
      <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
        <button
          type="button"
          className="fl-btn"
          onClick={() => setReconciliationStatus('Aprobada para descuento en rol de pagos')}
        >
          Aprobar Conciliación Mensual
        </button>
        <button type="button" className="fl-btn fl-btn-accent">
          Exportar Reporte (CSV / Excel / PDF)
        </button>
      </div>
    </section>
  );
};