/** @type {import('tailwindcss').Config} */
module.exports = {
  content: [
    './index.html',
    './app/**/*.{js,jsx}',
    './components/**/*.{js,jsx}',
    './features/**/*.{js,jsx}',
    './src/**/*.{js,jsx}',
  ],
  darkMode: 'class',
  theme: {
    extend: {
      fontFamily: {
        sans: ['Inter', 'Plus Jakarta Sans', 'ui-sans-serif', 'system-ui', 'sans-serif'],
        display: ['Plus Jakarta Sans', 'Inter', 'ui-sans-serif', 'system-ui', 'sans-serif'],
      },
      colors: {
        brand: {
          primary: 'var(--brand-primary)',
          'primary-dark': 'var(--brand-primary-dark)',
          secondary: 'var(--brand-secondary)',
          success: 'var(--brand-success)',
          cta: 'var(--brand-cta)',
          background: 'var(--brand-background)',
          surface: 'var(--brand-surface)',
          border: 'var(--brand-border)',
          muted: 'var(--brand-muted)',
          'muted-fg': 'var(--brand-muted-fg)',
          warning: 'var(--brand-warning)',
          'text-primary': 'var(--text-primary)',
          'text-secondary': 'var(--text-secondary)',
        },
        accent: {
          teal: 'var(--accent-teal)',
          'teal-dark': 'var(--accent-teal-dark)',
          orange: 'var(--accent-orange)',
          purple: 'var(--accent-purple)',
          pink: 'var(--accent-pink)',
          plum: 'var(--accent-plum)',
        },
      },
      boxShadow: {
        card: '0 1px 3px rgba(23,23,23,0.04), 0 6px 20px rgba(134,25,143,0.05)',
        'card-hover': '0 10px 28px rgba(134,25,143,0.10)',
        modal: '0 25px 50px -12px rgba(23,23,23,0.22)',
      },
      animation: {
        'fade-in': 'fadeIn 0.3s ease-out',
        'slide-up': 'slideUp 0.3s ease-out',
      },
      keyframes: {
        fadeIn: {
          '0%': { opacity: '0' },
          '100%': { opacity: '1' },
        },
        slideUp: {
          '0%': { opacity: '0', transform: 'translateY(8px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
      },
    },
  },
  plugins: [],
};
