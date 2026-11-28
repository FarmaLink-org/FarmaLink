import React, { useState } from 'react';
import { UserRole } from '../types/farmalink';

interface ConsumptionReconciliationPageProps {
  role: UserRole;
}

export const ConsumptionReconciliationPage: React.FC<ConsumptionReconciliationPageProps> = ({
  role
}) => {
  const [reconciliationStatus, setReconciliationStatus] = useState<string>('Borrador del mes');

  return (
    <section className="fl-card">
      <h2 style={{ marginTop: 0, color: 'var(--fl-primary-dark)' }}>
        Registro de Consumo en Línea y Conciliación para Rol de Pagos
      </h2>
      <p style={{ color: 'var(--fl-text-muted)' }}>
        {role === 'PHARMACY'
          ? 'Registra consumos en sucursal validando cupo en tiempo real sin usar Excel.'
          : 'Revisa consumos en tiempo real y aprueba el descuento mensual para rol de pagos.'}
      </p>
      <p>
        <strong>Estado actual de conciliación:</strong>{' '}
        <span className="fl-status-warn">{reconciliationStatus}</span>
      </p>
      <div className="fl-table-wrap">
        <table className="fl-table">
          <thead>
            <tr>
              <th>Ticket</th>
              <th>Empleado</th>
              <th>Sucursal</th>
              <th>Monto</th>
              <th>Estado Cupo</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td>TX-901</td>
              <td>Camila Paredes</td>
              <td>Sucursal Centro #1</td>
              <td>$42.50</td>
              <td><span className="fl-status-ok">VALIDADO</span></td>
            </tr>
            <tr>
              <td>TX-902</td>
              <td>Diego Mendoza</td>
              <td>Sucursal Norte #2</td>
              <td>$64.00</td>
              <td><span className="fl-status-warn">REVISAR DESVINCULACIÓN</span></td>
            </tr>
          </tbody>
        </table>
      </div>
      <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap', marginTop: 16 }}>
        {role === 'COMPANY' && (
          <button
            type="button"
            className="fl-btn"
            onClick={() => setReconciliationStatus('Aprobada para descuento en rol de pagos')}
          >
            Aprobar Conciliación Mensual
          </button>
        )}
        <button type="button" className="fl-btn fl-btn-accent">
          Exportar Reporte (CSV / Excel / PDF)
        </button>
      </div>
    </section>
  );
};