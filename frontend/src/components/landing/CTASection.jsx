import React from 'react';

export default function CTASection({ onSignInClick }) {
  return (
    <section id="cta" style={{
      background: 'linear-gradient(135deg, rgba(134, 25, 143, 0.04) 0%, rgba(255, 107, 0, 0.05) 100%)',
      border: '1px solid rgba(134, 25, 143, 0.14)',
      borderRadius: '24px',
      padding: '52px 32px',
      textAlign: 'center',
      display: 'flex',
      flexDirection: 'column',
      alignItems: 'center',
      gap: '20px',
      margin: '16px 0 16px 0'
    }}>
      <h2 style={{ fontFamily: 'var(--font-sans)', fontSize: '36px', fontWeight: '800', color: '#171717', margin: 0, letterSpacing: '-0.02em', lineHeight: '1.2' }}>
        Ready to unify your training delivery?
      </h2>
      <p style={{ fontFamily: 'var(--font-body)', fontSize: '16px', color: '#555555', maxWidth: '600px', lineHeight: '1.65', margin: 0 }}>
        Join institutions and departments moving from fragmented learning ecosystems to one secure, scalable platform.
      </p>
      
      <div style={{ display: 'flex', gap: '16px', flexWrap: 'wrap', justifyContent: 'center', marginTop: '8px' }}>
        <button 
          onClick={onSignInClick} 
          style={{ 
            background: '#FF6B00', 
            color: '#FFFFFF', 
            border: 'none',
            padding: '14px 32px', 
            fontSize: '15px',
            fontWeight: '700',
            borderRadius: '9999px',
            cursor: 'pointer',
            boxShadow: '0 6px 18px rgba(255, 107, 0, 0.25)',
            transition: 'background 0.2s, transform 0.2s'
          }}
          onMouseOver={(e) => { e.currentTarget.style.background = '#E65D00'; e.currentTarget.style.transform = 'translateY(-1px)'; }}
          onMouseOut={(e) => { e.currentTarget.style.background = '#FF6B00'; e.currentTarget.style.transform = 'translateY(0)'; }}
        >
          Get Started Now
        </button>
        <button 
          onClick={onSignInClick} 
          style={{ 
            background: '#FFFFFF', 
            color: '#86198F', 
            border: '2px solid #86198F',
            padding: '12px 32px', 
            fontSize: '15px',
            fontWeight: '700',
            borderRadius: '9999px',
            cursor: 'pointer',
            transition: 'background 0.2s, color 0.2s, transform 0.2s'
          }}
          onMouseOver={(e) => { e.currentTarget.style.background = '#86198F'; e.currentTarget.style.color = '#FFFFFF'; e.currentTarget.style.transform = 'translateY(-1px)'; }}
          onMouseOut={(e) => { e.currentTarget.style.background = '#FFFFFF'; e.currentTarget.style.color = '#86198F'; e.currentTarget.style.transform = 'translateY(0)'; }}
        >
          Talk to Our Team
        </button>
      </div>
    </section>
  );
}
