import React from 'react';

export default function Roles() {
  return (
    <section id="roles" style={{ 
      padding: '56px 0 16px 0', 
      display: 'flex', 
      flexDirection: 'column', 
      gap: '32px',
      borderTop: '1px solid #E2E5F0'
    }}>
      
      {/* Header */}
      <div style={{ textAlign: 'left', maxWidth: '800px' }}>
        <span className="badge badge-velvet" style={{ padding: '6px 16px', fontWeight: '800' }}>
          ACCESS MATTERS
        </span>
        <h2 style={{ fontFamily: 'var(--font-sans)', fontSize: '36px', fontWeight: '800', color: '#171717', marginTop: '16px', marginBottom: '12px', letterSpacing: '-0.02em', lineHeight: '1.2' }}>
          Role-based portals at scale.
        </h2>
        <p style={{ fontFamily: 'var(--font-body)', fontSize: '16px', color: '#555555', lineHeight: '1.65', margin: 0 }}>
          Different user personas interact with the LMS portal dynamically. Each role receives a custom tailored portal dashboard mapped at runtime.
        </p>
      </div>

      {/* Table container */}
      <div style={{ overflowX: 'auto', width: '100%', background: '#FFFFFF', borderRadius: '16px', border: '1px solid #E2E5F0', boxShadow: '0 4px 20px rgba(23, 23, 23, 0.03)' }}>
        <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left', minWidth: '600px', fontSize: '14px', fontFamily: 'var(--font-body)' }}>
          <thead>
            <tr style={{ borderBottom: '2px solid #E2E5F0', background: 'rgba(134, 25, 143, 0.05)' }}>
              <th style={{ padding: '20px 24px', color: '#171717', fontWeight: '800', fontSize: '15px', fontFamily: 'var(--font-sans)' }}>Role</th>
              <th style={{ padding: '20px 24px', color: '#171717', fontWeight: '800', fontSize: '15px', fontFamily: 'var(--font-sans)' }}>Tailored Workspace View & Access</th>
            </tr>
          </thead>
          <tbody>
            <tr style={{ borderBottom: '1px solid #E2E5F0', background: 'rgba(134, 25, 143, 0.015)' }}>
              <td style={{ padding: '20px 24px', fontWeight: '700', color: '#171717', display: 'flex', alignItems: 'center', gap: '8px' }}>
                <span>👑</span> Administrator
              </td>
              <td style={{ padding: '20px 24px', color: '#555555', lineHeight: '1.6' }}>Full platform governance, security control, microservice mapping, and global audit logging.</td>
            </tr>
            <tr style={{ borderBottom: '1px solid #E2E5F0' }}>
              <td style={{ padding: '20px 24px', fontWeight: '700', color: '#171717', display: 'flex', alignItems: 'center', gap: '8px' }}>
                <span>🏢</span> Manager
              </td>
              <td style={{ padding: '20px 24px', color: '#555555', lineHeight: '1.6' }}>Manage corporate organizations, departments, universities, assign local trainers, and track metrics.</td>
            </tr>
            <tr style={{ borderBottom: '1px solid #E2E5F0', background: 'rgba(134, 25, 143, 0.015)' }}>
              <td style={{ padding: '20px 24px', fontWeight: '700', color: '#171717', display: 'flex', alignItems: 'center', gap: '8px' }}>
                <span>📝</span> Trainer / Organiser
              </td>
              <td style={{ padding: '20px 24px', color: '#555555', lineHeight: '1.6' }}>Author courses, configure modules and submodules, upload files, manage cohorts, and review student grades.</td>
            </tr>
            <tr>
              <td style={{ padding: '20px 24px', fontWeight: '700', color: '#171717', display: 'flex', alignItems: 'center', gap: '8px' }}>
                <span>🎓</span> Student
              </td>
              <td style={{ padding: '20px 24px', color: '#555555', lineHeight: '1.6' }}>Browse available courses, subscribe to pathways, watch dynamic lecture streams, submit files, and review evaluations.</td>
            </tr>
          </tbody>
        </table>
      </div>

    </section>
  );
}
