import React from 'react';
import type { LabelValue } from '../../types/farmalink';
import { money, moneyCompact } from '../../utils/format';

export const CHART_COLORS = ['#1d63b8', '#4aa8ee', '#0b8a7a', '#5b4bc4', '#d98a0b', '#c93a3a'];

/** Barras verticales con valores en USD. */
export const BarChart: React.FC<{ data: LabelValue[]; height?: number; color?: string; format?: (n: number) => string }> = ({ data, height = 220, color = '#2b7de0', format = money }) => {
  const W = 640, H = height, pad = { l: 46, r: 8, t: 12, b: 28 };
  const max = Math.max(...data.map((d) => d.value), 1);
  const nice = niceMax(max);
  const bw = (W - pad.l - pad.r) / data.length;
  const ticks = [0, 0.25, 0.5, 0.75, 1].map((t) => nice * t);
  return (
    <svg className="fl-chart" viewBox={`0 0 ${W} ${H}`} role="img" aria-label="Bar chart">
      {ticks.map((t) => {
        const y = pad.t + (H - pad.t - pad.b) * (1 - t / nice);
        return (
          <g key={t}>
            <line x1={pad.l} x2={W - pad.r} y1={y} y2={y} stroke="#e3ebf3" />
            <text x={pad.l - 8} y={y + 4} textAnchor="end">{moneyCompact(t).replace('.00', '')}</text>
          </g>
        );
      })}
      {data.map((d, i) => {
        const h = (H - pad.t - pad.b) * (d.value / nice);
        const x = pad.l + i * bw + bw * 0.18;
        return (
          <g key={d.label + i}>
            <rect x={x} y={H - pad.b - h} width={bw * 0.64} height={Math.max(h, 0)} rx={5} fill={color}><title>{`${d.label}: ${format(d.value)}`}</title></rect>
            <text x={x + bw * 0.32} y={H - 9} textAnchor="middle">{d.label}</text>
          </g>
        );
      })}
    </svg>
  );
};

/** Department/línea para tendencias. */
export const AreaChart: React.FC<{ data: LabelValue[]; height?: number; color?: string }> = ({ data, height = 220, color = '#1d63b8' }) => {
  const W = 640, H = height, pad = { l: 46, r: 14, t: 14, b: 28 };
  const max = niceMax(Math.max(...data.map((d) => d.value), 1));
  const x = (i: number) => pad.l + (data.length === 1 ? (W - pad.l - pad.r) / 2 : (i * (W - pad.l - pad.r)) / (data.length - 1));
  const y = (v: number) => pad.t + (H - pad.t - pad.b) * (1 - v / max);
  const line = data.map((d, i) => `${i === 0 ? 'M' : 'L'}${x(i)},${y(d.value)}`).join(' ');
  const area = `${line} L${x(data.length - 1)},${H - pad.b} L${x(0)},${H - pad.b} Z`;
  const gid = `ag-${color.replace('#', '')}`;
  const ticks = [0, 0.25, 0.5, 0.75, 1].map((t) => max * t);
  return (
    <svg className="fl-chart" viewBox={`0 0 ${W} ${H}`} role="img" aria-label="Trend chart">
      <defs>
        <linearGradient id={gid} x1="0" x2="0" y1="0" y2="1">
          <stop offset="0%" stopColor={color} stopOpacity="0.28" />
          <stop offset="100%" stopColor={color} stopOpacity="0.02" />
        </linearGradient>
      </defs>
      {ticks.map((t) => (
        <g key={t}>
          <line x1={pad.l} x2={W - pad.r} y1={y(t)} y2={y(t)} stroke="#e3ebf3" />
          <text x={pad.l - 8} y={y(t) + 4} textAnchor="end">{moneyCompact(t).replace('.00', '')}</text>
        </g>
      ))}
      <path d={area} fill={`url(#${gid})`} />
      <path d={line} fill="none" stroke={color} strokeWidth={2.5} strokeLinejoin="round" strokeLinecap="round" />
      {data.map((d, i) => (
        <g key={d.label + i}>
          <circle cx={x(i)} cy={y(d.value)} r={4} fill="#fff" stroke={color} strokeWidth={2}><title>{`${d.label}: ${money(d.value)}`}</title></circle>
          <text x={x(i)} y={H - 9} textAnchor="middle">{d.label}</text>
        </g>
      ))}
    </svg>
  );
};

/** Dona con total al centro. */
export const Donut: React.FC<{ data: LabelValue[]; centerLabel?: string; centerValue?: string; size?: number }> = ({ data, centerLabel, centerValue, size = 170 }) => {
  const total = data.reduce((s, d) => s + d.value, 0) || 1;
  const r = 62, c = 2 * Math.PI * r;
  let offset = 0;
  return (
    <div className="fl-donut-wrap">
      <svg viewBox="0 0 170 170" width={size} height={size} role="img" aria-label="Distribution chart" style={{ flex: 'none' }}>
        <circle cx={85} cy={85} r={r} fill="none" stroke="#e8eff7" strokeWidth={22} />
        {data.map((d, i) => {
          const len = (d.value / total) * c;
          const el = (
            <circle key={d.label} cx={85} cy={85} r={r} fill="none" stroke={CHART_COLORS[i % CHART_COLORS.length]} strokeWidth={22}
              strokeDasharray={`${Math.max(len - 2, 0)} ${c - Math.max(len - 2, 0)}`} strokeDashoffset={-offset} transform="rotate(-90 85 85)"><title>{`${d.label}: ${d.value}`}</title></circle>
          );
          offset += len;
          return el;
        })}
        <text x={85} y={centerLabel ? 86 : 92} textAnchor="middle" className="fl-donut-center">{centerValue ?? total}</text>
        {centerLabel && <text x={85} y={104} textAnchor="middle" className="fl-donut-sub">{centerLabel}</text>}
      </svg>
      <div className="fl-legend" style={{ flexDirection: 'column', gap: 8, marginTop: 0 }}>
        {data.map((d, i) => (
          <span key={d.label}><i style={{ background: CHART_COLORS[i % CHART_COLORS.length] }} />{d.label} · <strong>{d.value}</strong></span>
        ))}
      </div>
    </div>
  );
};

/** Ranking horizontal. */
export const HBarList: React.FC<{ data: LabelValue[]; format?: (n: number) => string; color?: string }> = ({ data, format = money, color = '#2b7de0' }) => {
  const max = Math.max(...data.map((d) => d.value), 1);
  return (
    <div className="fl-hbar">
      {data.map((d) => (
        <div className="fl-hbar-row" key={d.label}>
          <span className="fl-hbar-label" title={d.label}>{d.label}</span>
          <div className="fl-progress" style={{ height: 10 }}><span style={{ width: `${(d.value / max) * 100}%`, background: color }} /></div>
          <span className="fl-hbar-val">{format(d.value)}</span>
        </div>
      ))}
    </div>
  );
};

function niceMax(v: number): number {
  const exp = Math.pow(10, Math.floor(Math.log10(v)));
  const f = v / exp;
  const nf = f <= 1 ? 1 : f <= 2 ? 2 : f <= 2.5 ? 2.5 : f <= 5 ? 5 : 10;
  return nf * exp;
}
