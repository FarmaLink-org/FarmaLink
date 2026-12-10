import React from 'react';

/** Isotipo FarmaLink: cruz farmacéutica enlazada (link). */
export const LogoMark: React.FC<{ size?: number }> = ({ size = 22 }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" aria-hidden="true">
    <path d="M9 3h6v6h6v6h-6v6H9v-6H3V9h6V3z" fill="#fff" fillOpacity="0.95" />
    <circle cx="12" cy="12" r="2.6" fill="#1d63b8" />
  </svg>
);
