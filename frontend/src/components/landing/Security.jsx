import React from 'react';
import { Shield, Check } from 'lucide-react';

export default function Security() {
  const securityFeatures = [
    'Dynamic RBAC enforced at every API gateway request',
    'TLS encryption across all microservice transport layers',
    'Short-lived signed URLs for course media & training materials',
    'Full multi-tenant database schema isolation',
    'Complete audit logging trail for sensitive management actions'
  ];

  return (
    <section id="security" style={{ 
      padding: '56px 0 16px 0', 
      display: 'grid', 
      gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))', 
      gap: '40px', 
      alignItems: 'center',
      borderTop: '1px solid #E2E5F0'
    }}>
      
      {/* Left side info */}
      <div>
        <span className="badge badge-velvet" style={{ padding: '6px 16px', fontWeight: '800' }}>
          ZERO-TRUST ARCHITECTURE
        </span>
        <h2 style={{ fontFamily: 'var(--font-sans)', fontSize: '36px', fontWeight: '800', color: '#171717', marginTop: '16px', marginBottom: '12px', letterSpacing: '-0.02em', lineHeight: '1.2' }}>
          Security isn't an afterthought. It's the foundation.
        </h2>
        <p style={{ fontFamily: 'var(--font-body)', fontSize: '16px', color: '#555555', lineHeight: '1.65', margin: 0 }}>
          Our platform operates on a rigid Zero-Trust security approach, ensuring that institutional intellectual property and student privacy remains protected.
        </p>
      </div>

      {/* Right side checklist */}
      <div style={{ 
        background: '#FFFFFF', 
        border: '1px solid #E2E5F0', 
        borderRadius: '16px', 
        padding: '30px', 
        display: 'flex', 
        flexDirection: 'column', 
        gap: '20px',
        boxShadow: '0 4px 20px rgba(23, 23, 23, 0.03)'
      }}>
        {securityFeatures.map((feature, idx) => (
          <div key={idx} style={{ display: 'flex', gap: '14px', alignItems: 'center' }}>
            <div style={{
              background: 'rgba(134, 25, 143, 0.1)',
              width: '32px',
              height: '32px',
              borderRadius: '50%',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              flexShrink: 0
            }}>
              <Check size={16} color="#86198F" strokeWidth={3} />
            </div>
            <span style={{ fontFamily: 'var(--font-body)', fontSize: '14px', fontWeight: '600', color: '#171717' }}>
              {feature}
            </span>
          </div>
        ))}
      </div>

    </section>
  );
}
