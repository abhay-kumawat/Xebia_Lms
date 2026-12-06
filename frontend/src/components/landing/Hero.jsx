import React from 'react';
import { ArrowRight } from 'lucide-react';

export default function Hero({ onSignInClick }) {
  return (
    <section
      className="grid w-full grid-cols-1 items-center gap-10 py-4 lg:grid-cols-12 lg:gap-12 lg:py-6"
      style={{ fontFamily: 'var(--font-sans)' }}
    >
      {/* Left Column: Copywriting & Actions */}
      <div className="flex flex-col items-start gap-5 lg:col-span-6">
        {/* Small Badge */}
        <span
          className="badge badge-velvet"
          style={{
            padding: '6px 14px',
            fontWeight: '700',
            letterSpacing: '0.07em',
            fontSize: '12px',
          }}
        >
          XEBIA KNOWLEDGE PORTAL
        </span>

        {/* Corporate Heading */}
        <h1
          className="text-[40px] font-extrabold leading-[1.08] tracking-[-0.03em] text-[#171717] sm:text-[52px] lg:text-[58px]"
          style={{ margin: 0, fontFamily: 'var(--font-sans)' }}
        >
          Authority in
          <br />
          <span className="text-[#171717]">digital learning.</span>
        </h1>

        {/* Signature Xebia Multicolored Gradient Spectrum Bar */}
        <div
          aria-hidden="true"
          style={{
            height: '5px',
            width: '100%',
            maxWidth: '300px',
            backgroundImage:
              'linear-gradient(90deg, #86198F 0%, #5C31CE 28%, #D9029C 55%, #FF6B00 100%)',
            borderRadius: '9999px',
            margin: '2px 0',
          }}
        />

        {/* Subheading description */}
        <p
          className="max-w-[540px] text-[17px] leading-[1.65] text-[#333333] sm:text-[18px]"
          style={{ margin: 0, fontFamily: 'var(--font-body)' }}
        >
          We help companies, universities, and institutions become digital learning leaders. From strategy to execution, we cover all fields of digital technology and technical education.
        </p>

        {/* Call to Actions */}
        <div className="mt-2 flex flex-wrap items-center gap-4">
          <button
            type="button"
            onClick={onSignInClick}
            className="xebia-cta-btn"
          >
            <span>Enter LMS Portal</span>
            <ArrowRight size={18} strokeWidth={2.4} className="xebia-cta-arrow" />
          </button>
        </div>
      </div>

      {/* Right Column: Branded Illustration Image */}
      <div className="relative flex w-full items-center justify-center lg:col-span-6 lg:justify-end">
        {/* Subtle ambient brand glow behind showcase frame */}
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -inset-4 rounded-[32px] opacity-70 blur-2xl"
          style={{
            background:
              'radial-gradient(circle at 35% 30%, rgba(134, 25, 143, 0.14), transparent 60%), radial-gradient(circle at 75% 75%, rgba(255, 107, 0, 0.12), transparent 55%)',
          }}
        />

        <div className="xebia-hero-visual-card w-full max-w-[490px]">
          <img
            src="/hero-illustration.png"
            alt="Xebia LMS Portal"
            className="block h-auto w-full rounded-2xl object-contain"
          />
        </div>
      </div>
    </section>
  );
}
