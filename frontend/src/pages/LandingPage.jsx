import React from 'react';
import { useNavigate } from 'react-router-dom';
import Navbar from '../components/common/Navbar';
import Hero from '../components/landing/Hero';
import Problem from '../components/landing/Problem';
import Features from '../components/landing/Features';
import HowItWorks from '../components/landing/HowItWorks';
import Architecture from '../components/landing/Architecture';
import Security from '../components/landing/Security';
import Roles from '../components/landing/Roles';
import CTASection from '../components/landing/CTASection';
import Footer from '../components/landing/Footer';

export default function LandingPage() {
  const navigate = useNavigate();

  return (
    <div
      className="flex min-h-screen flex-col"
      style={{
        background:
          'radial-gradient(ellipse 80% 45% at 50% 0%, rgba(134, 25, 143, 0.05) 0%, #F8F9FC 65%)',
        backgroundColor: '#F8F9FC',
        color: '#171717',
      }}
    >
      <Navbar onSignInClick={() => navigate('/portal-selector')} />

      <main
        id="overview"
        className="mx-auto flex w-full max-w-[1200px] flex-1 flex-col gap-12 px-5 pt-8 pb-16 sm:px-8 sm:pt-10 lg:gap-14"
      >
        <Hero onSignInClick={() => navigate('/portal-selector')} />
        <Problem />
        <Features />
        <HowItWorks />
        <Architecture />
        <Security />
        <Roles />
        <CTASection onSignInClick={() => navigate('/portal-selector')} />
      </main>

      <Footer />
    </div>
  );
}
