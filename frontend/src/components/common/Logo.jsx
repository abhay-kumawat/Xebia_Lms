import React from 'react';
import { GraduationCap } from 'lucide-react';

export default function Logo({ size = 22, glow = true }) {
  return (
    <a
      href="/"
      style={{
        display: 'inline-flex',
        alignItems: 'center',
        gap: '12px',
        textDecoration: 'none',
        color: 'inherit',
        flexShrink: 0,
      }}
    >
      <div
        style={{
          background: 'linear-gradient(135deg, #86198F 0%, #701478 100%)',
          width: '42px',
          height: '42px',
          borderRadius: '10px',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          boxShadow: glow ? '0 4px 14px rgba(134, 25, 143, 0.24)' : 'none',
          transition: 'transform 0.2s ease, box-shadow 0.2s ease',
        }}
      >
        <GraduationCap size={size} color="#FFFFFF" strokeWidth={2.2} />
      </div>
      <div style={{ display: 'flex', flexDirection: 'column', gap: '2px' }}>
        <h2
          style={{
            fontFamily: 'var(--font-sans)',
            fontSize: '19px',
            fontWeight: '800',
            lineHeight: 1.05,
            letterSpacing: '-0.02em',
            color: '#86198F',
            margin: 0,
          }}
        >
          xebia <span style={{ color: '#FF6B00' }}>academy</span>
        </h2>
        <span
          style={{
            fontFamily: 'var(--font-body)',
            fontSize: '10px',
            fontWeight: '700',
            color: '#555555',
            textTransform: 'uppercase',
            letterSpacing: '0.08em',
            lineHeight: 1,
          }}
        >
          LMS PORTAL
        </span>
      </div>
    </a>
  );
}
