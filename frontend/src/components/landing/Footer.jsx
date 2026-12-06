'use client';

import React, { useState } from 'react';
import { GraduationCap } from 'lucide-react';

export default function Footer() {
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [emailAddress, setEmailAddress] = useState('');
  const [isSubscribed, setIsSubscribed] = useState(false);

  const handleSubscribe = (e) => {
    e.preventDefault();
    if (emailAddress) {
      setIsSubscribed(true);
      setTimeout(() => {
        setIsSubscribed(false);
        setFirstName('');
        setLastName('');
        setEmailAddress('');
      }, 3000);
    }
  };

  return (
    <footer
      className="w-full border-t border-[#E2E5F0] bg-[#FFFFFF] px-5 pt-16 pb-10 text-[14px] text-[#171717] sm:px-8"
      style={{ fontFamily: 'var(--font-body)' }}
    >
      <div className="mx-auto mb-12 grid max-w-[1200px] grid-cols-1 gap-10 md:grid-cols-2 lg:grid-cols-[1.5fr_1fr_1.2fr_1.3fr]">
        
        {/* Column 1: Brand Info & Form */}
        <div style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
            <GraduationCap size={24} color="#86198F" />
            <span style={{ fontFamily: 'var(--font-sans)', fontSize: '20px', fontWeight: '800', color: '#86198F' }}>Xebia Academy</span>
          </div>
          
          <p style={{ color: '#555555', lineHeight: '1.65' }}>
            Xebia Academy is part of Xebia, a leading consultancy boutique with over 5,500 consultants and trainers across the globe.
          </p>
          
          <p style={{ color: '#171717', fontWeight: '700', lineHeight: '1.5' }}>
            Would you like to stay updated? Leave your personal details below to subscribe to our newsletter.
          </p>

          {/* Newsletter form */}
          {isSubscribed ? (
            <div style={{ background: 'rgba(134, 25, 143, 0.08)', border: '1px solid #86198F', padding: '16px', borderRadius: '8px', color: '#86198F', fontWeight: '600' }}>
              ✓ Thank you for subscribing!
            </div>
          ) : (
            <form onSubmit={handleSubscribe} style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
              <div>
                <label style={{ display: 'block', fontSize: '13px', fontWeight: '700', marginBottom: '8px', color: '#171717' }}>First Name*</label>
                <input 
                  type="text" 
                  value={firstName}
                  onChange={(e) => setFirstName(e.target.value)}
                  required
                  style={{ width: '100%', padding: '10px 0', border: 'none', borderBottom: '1px solid #CBD5E1', outline: 'none', fontSize: '14px', color: '#171717', background: 'transparent' }} 
                />
              </div>
              <div>
                <label style={{ display: 'block', fontSize: '13px', fontWeight: '700', marginBottom: '8px', color: '#171717' }}>Last name</label>
                <input 
                  type="text" 
                  value={lastName}
                  onChange={(e) => setLastName(e.target.value)}
                  style={{ width: '100%', padding: '10px 0', border: 'none', borderBottom: '1px solid #CBD5E1', outline: 'none', fontSize: '14px', color: '#171717', background: 'transparent' }} 
                />
              </div>
              <div>
                <label style={{ display: 'block', fontSize: '13px', fontWeight: '700', marginBottom: '8px', color: '#171717' }}>Email Address*</label>
                <input 
                  type="email" 
                  value={emailAddress}
                  onChange={(e) => setEmailAddress(e.target.value)}
                  required
                  style={{ width: '100%', padding: '10px 0', border: 'none', borderBottom: '1px solid #CBD5E1', outline: 'none', fontSize: '14px', color: '#171717', background: 'transparent' }} 
                />
              </div>
              
              <p style={{ fontSize: '12px', color: '#555555', lineHeight: '1.55' }}>
                Xebia Group needs your contact details to communicate with you about our products and services. You can opt-out at any time. For details check our <a href="#privacy" style={{ color: '#171717', fontWeight: '700' }}>Privacy Policy</a>.
              </p>

              <button 
                type="submit" 
                style={{
                  background: '#FF6B00',
                  color: '#FFFFFF',
                  border: 'none',
                  padding: '12px 28px',
                  borderRadius: '9999px',
                  fontSize: '14px',
                  fontWeight: '700',
                  cursor: 'pointer',
                  width: 'fit-content',
                  boxShadow: '0 4px 12px rgba(255, 107, 0, 0.25)',
                  transition: 'background 0.2s, transform 0.2s'
                }}
                onMouseOver={(e) => { e.currentTarget.style.background = '#E65D00'; e.currentTarget.style.transform = 'translateY(-1px)'; }}
                onMouseOut={(e) => { e.currentTarget.style.background = '#FF6B00'; e.currentTarget.style.transform = 'translateY(0)'; }}
              >
                Subscribe Now
              </button>
            </form>
          )}
        </div>

        {/* Column 2: Target Aud */}
        <div>
          <h4 style={{ fontSize: '12px', textTransform: 'uppercase', color: '#555555', letterSpacing: '0.06em', marginBottom: '20px', fontWeight: '700' }}>For:</h4>
          <ul style={{ listStyle: 'none', padding: 0, display: 'flex', flexDirection: 'column', gap: '16px' }}>
            <li><a href="#teams" style={{ color: '#171717', textDecoration: 'none', fontWeight: '600', fontSize: '15px' }}>Teams and organizations</a></li>
            <li><a href="#individuals" style={{ color: '#171717', textDecoration: 'none', fontWeight: '600', fontSize: '15px' }}>Individuals</a></li>
          </ul>
        </div>

        {/* Column 3: Domains with Helix Icon representation */}
        <div>
          <h4 style={{ fontSize: '12px', textTransform: 'uppercase', color: '#555555', letterSpacing: '0.06em', marginBottom: '20px', fontWeight: '700' }}>Domains</h4>
          <ul style={{ listStyle: 'none', padding: 0, display: 'flex', flexDirection: 'column', gap: '14px' }}>
            {[
              'Agile', 'Cloud', 'DevOps', 'Data and AI', 'Leadership', 
              'Intelligent Automation', 'GitHub', 'Microsoft', 
              'Product Management', 'Scrum', 'Security', 'Software Development'
            ].map(domain => (
              <li key={domain} style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                <span style={{ 
                  width: '12px', 
                  height: '12px', 
                  borderRadius: '50%', 
                  background: 'radial-gradient(circle at 30% 30%, #A21CAF, #86198F)', 
                  display: 'inline-block',
                  boxShadow: '0 2px 4px rgba(134, 25, 143, 0.25)' 
                }}></span>
                <a href={`#${domain.toLowerCase().replace(/ /g, '-')}`} style={{ color: '#171717', textDecoration: 'none', fontWeight: '600', fontSize: '14px' }}>{domain}</a>
              </li>
            ))}
          </ul>
        </div>

        {/* Column 4: Locations & About */}
        <div style={{ display: 'flex', flexDirection: 'column', gap: '30px' }}>
          <div>
            <h4 style={{ fontSize: '12px', textTransform: 'uppercase', color: '#555555', letterSpacing: '0.06em', marginBottom: '20px', fontWeight: '700' }}>Locations:</h4>
            <ul style={{ listStyle: 'none', padding: 0, display: 'flex', flexDirection: 'column', gap: '12px', fontWeight: '600', fontSize: '14px', color: '#171717' }}>
              <li>Hilversum(NL)</li>
              <li>Amsterdam(NL)</li>
              <li>Antwerp(BE)</li>
            </ul>
          </div>

          <div>
            <h4 style={{ fontSize: '12px', textTransform: 'uppercase', color: '#555555', letterSpacing: '0.06em', marginBottom: '20px', fontWeight: '700' }}>About us:</h4>
            <ul style={{ listStyle: 'none', padding: 0, display: 'flex', flexDirection: 'column', gap: '12px', fontWeight: '600', fontSize: '14px' }}>
              <li><a href="https://xebia.com" target="_blank" rel="noopener noreferrer" style={{ color: '#171717', textDecoration: 'none' }}>Xebia.com</a></li>
              <li><a href="#faq" style={{ color: '#171717', textDecoration: 'none' }}>FAQ</a></li>
              <li><a href="#contact" style={{ color: '#171717', textDecoration: 'none' }}>Contact</a></li>
              <li style={{ color: '#171717', marginTop: '8px' }}>+31 (0)20 760 9844</li>
              <li><a href="mailto:academy@xebia.com" style={{ color: '#171717', textDecoration: 'none' }}>academy@xebia.com</a></li>
            </ul>
          </div>
        </div>

      </div>

      {/* Copyright bar */}
      <div className="mx-auto flex max-w-[1200px] flex-wrap items-center justify-between gap-4 border-t border-[#E2E5F0] pt-6 text-[13px] font-semibold text-[#555555]">
        <span>© {new Date().getFullYear()} Xebia Academy. All rights reserved.</span>
        <div style={{ display: 'flex', gap: '20px' }}>
          <a href="#terms" style={{ color: '#555555', textDecoration: 'none' }}>Terms & Conditions</a>
          <a href="#privacy" style={{ color: '#555555', textDecoration: 'none' }}>Privacy Policy</a>
        </div>
      </div>
    </footer>
  );
}
