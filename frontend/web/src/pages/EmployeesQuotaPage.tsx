import React from 'react';
import { EmployeeQuotaItem } from '../types/farmalink';

const SAMPLE_EMPLOYEES: EmployeeQuotaItem[] = [
  {
    id: 'EMP-101',
    employeeName: 'Camila Paredes',
    department: 'Operaciones',
    assignedQuota: 150,
    usedAmount: 95,
    employmentStatus: 'ACTIVE'
  },
  {
    id: 'EMP-102',
    employeeName: 'Diego Mendoza',
    department: 'Logística',
    assignedQuota: 150,
    usedAmount: 64,
    employmentStatus: 'OFFBOARDED_PENDING'
  }
];

export const EmployeesQuotaPage: React.FC = () => {
  return (
    <section className="fl-card">
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12 }}>
        <div>
          <h2 style={{ margin: 0, color: 'var(--fl-primary-dark)' }}>
            Empleados, Asignación de Cupos y Desvinculaciones
          </h2>
          <p style={{ margin: '4px 0 0', color: 'var(--fl-text-muted)' }}>
            RF-03, RF-04, RF-05 y RF-11: Control de cupos y alertas de consumo abierto al desvincularse.
          </p>
        </div>
        <button type="button" className="fl-btn fl-btn-accent">
          Carga Masiva (CSV/Excel)
        </button>
      </div>

      <table className="fl-table">
        <thead>
          <tr>
            <th>ID</th>
            <th>Empleado</th>
            <th>Área</th>
            <th>Cupo Asignado</th>
            <th>Consumido</th>
            <th>Estado Laboral</th>
          </tr>
        </thead>
        <tbody>
          {SAMPLE_EMPLOYEES.map((emp) => (
            <tr key={emp.id}>
              <td>{emp.id}</td>
              <td>{emp.employeeName}</td>
              <td>{emp.department}</td>
              <td>${emp.assignedQuota.toFixed(2)}</td>
              <td>${emp.usedAmount.toFixed(2)}</td>
              <td>
                <span
                  className={
                    emp.employmentStatus === 'ACTIVE' ? 'fl-status-ok' : 'fl-status-err'
                  }
                >
                  {emp.employmentStatus === 'ACTIVE'
                    ? 'ACTIVO'
                    : 'DESVINCULADO — CONSUMO PENDIENTE'}
                </span>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
};