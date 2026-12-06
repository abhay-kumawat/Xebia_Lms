import React, { useEffect, useState } from 'react';
import { Key, Menu, X } from 'lucide-react';
import Logo from './Logo';

const NAV_LINKS = [
  { label: 'Overview', href: '/#overview' },
  { label: 'Problem', href: '/#problem' },
  { label: 'Features', href: '/#features' },
  { label: 'Workflow', href: '/#how-it-works' },
  { label: 'Architecture', href: '/#architecture' },
  { label: 'Roles', href: '/#roles' },
];

export default function Navbar({ onSignInClick }) {
  const [scrolled, setScrolled] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 10);
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  return (
    <header
      className="sticky top-0 z-50 w-full transition-all duration-200"
      style={{
        backgroundColor: scrolled ? 'rgba(255, 255, 255, 0.96)' : 'rgba(255, 255, 255, 0.90)',
        backdropFilter: 'blur(16px)',
        WebkitBackdropFilter: 'blur(16px)',
        borderBottom: scrolled ? '1px solid #E2E5F0' : '1px solid rgba(226, 229, 240, 0.75)',
        boxShadow: scrolled ? '0 6px 24px rgba(23, 23, 23, 0.06)' : 'none',
      }}
    >
      <div className="mx-auto flex max-w-[1200px] items-center justify-between gap-6 px-5 py-3.5 sm:px-8">
        <Logo />

        {/* Desktop Navigation */}
        <nav aria-label="Primary Navigation" className="hidden items-center gap-8 lg:gap-10 md:flex">
          {NAV_LINKS.map((item) => (
            <a key={item.href} href={item.href} className="xebia-nav-link">
              {item.label}
            </a>
          ))}
        </nav>

        {/* Actions */}
        <div className="flex items-center gap-3">
          <button
            type="button"
            onClick={onSignInClick}
            className="xebia-signin-btn"
          >
            <Key size={15} strokeWidth={2.2} />
            <span>Sign In</span>
          </button>

          <button
            type="button"
            onClick={() => setMobileOpen((prev) => !prev)}
            aria-label={mobileOpen ? 'Close navigation menu' : 'Open navigation menu'}
            aria-expanded={mobileOpen}
            className="inline-flex h-10 w-10 items-center justify-center rounded-lg border border-[#E2E5F0] bg-white text-[#252525] transition-colors hover:border-[#86198F] hover:text-[#86198F] md:hidden"
          >
            {mobileOpen ? <X size={20} /> : <Menu size={20} />}
          </button>
        </div>
      </div>

      {/* Mobile Navigation Drawer */}
      {mobileOpen && (
        <nav
          aria-label="Mobile Navigation"
          className="border-t border-[#E2E5F0] bg-white px-5 py-4 md:hidden"
        >
          <div className="flex flex-col gap-2">
            {NAV_LINKS.map((item) => (
              <a
                key={item.href}
                href={item.href}
                onClick={() => setMobileOpen(false)}
                className="rounded-lg px-3 py-2.5 text-[15px] font-semibold text-[#252525] transition-colors hover:bg-[#F8F9FC] hover:text-[#86198F]"
              >
                {item.label}
              </a>
            ))}
          </div>
        </nav>
      )}
    </header>
  );
}
