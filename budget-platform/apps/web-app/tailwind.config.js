/** @type {import('tailwindcss').Config} */
export default {
  content: [
    './index.html',
    './src/**/*.{js,ts,jsx,tsx}',
  ],
  theme: {
    extend: {
      fontFamily: {
        sans: ['"IBM Plex Sans"', 'ui-sans-serif', 'system-ui', 'sans-serif'],
      },
      colors: {
        primary: {
          50: '#eef2ff',
          100: '#e0e7ff',
          200: '#c7d2fe',
          300: '#a5b4fc',
          400: '#5b6b8c',
          500: '#334669',
          600: '#1e3a5f',
          700: '#16294a',
          800: '#0f1f3a',
          900: '#0b1220',
        },
        gold: {
          50: '#fbf7ec',
          100: '#f6ecd0',
          200: '#ecd79c',
          300: '#e0bd63',
          400: '#d4a73f',
          500: '#c8a04a',
          600: '#a9842f',
          700: '#866527',
          800: '#5f4820',
          900: '#3d2f16',
        },
        positive: {
          50: '#ecfdf5',
          500: '#10b981',
          600: '#059669',
          700: '#047857',
        },
        negative: {
          50: '#fff1f2',
          500: '#f43f5e',
          600: '#e11d48',
          700: '#be123c',
        },
        warning: {
          50: '#fffbeb',
          500: '#f59e0b',
          600: '#d97706',
        },
      },
      borderRadius: {
        '2xl': '1rem',
        '3xl': '1.5rem',
      },
      boxShadow: {
        glass: '0 8px 32px -8px rgba(15, 31, 58, 0.18), 0 2px 8px -2px rgba(15, 31, 58, 0.08)',
        'glass-lg': '0 24px 64px -16px rgba(15, 31, 58, 0.28), 0 8px 24px -8px rgba(15, 31, 58, 0.12)',
        soft: '0 1px 3px rgba(15, 31, 58, 0.06), 0 1px 2px rgba(15, 31, 58, 0.04)',
        'glow-primary': '0 0 20px -4px rgba(30, 58, 95, 0.5)',
        'glow-gold': '0 0 20px -4px rgba(200, 160, 74, 0.4)',
        'inner-glow': 'inset 0 1px 0 rgba(255,255,255,0.15)',
      },
      backdropBlur: {
        xs: '2px',
      },
      keyframes: {
        'fade-up': {
          '0%': { opacity: '0', transform: 'translateY(14px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
        'fade-in': {
          '0%': { opacity: '0' },
          '100%': { opacity: '1' },
        },
        'slide-down': {
          '0%': { opacity: '0', transform: 'translateY(-8px) scale(0.97)' },
          '100%': { opacity: '1', transform: 'translateY(0) scale(1)' },
        },
        'slide-up': {
          '0%': { opacity: '0', transform: 'translateY(8px) scale(0.97)' },
          '100%': { opacity: '1', transform: 'translateY(0) scale(1)' },
        },
        float: {
          '0%, 100%': { transform: 'translateY(0px) scale(1)' },
          '50%': { transform: 'translateY(-28px) scale(1.04)' },
        },
        'glow-pulse': {
          '0%, 100%': { opacity: '0.5' },
          '50%': { opacity: '1' },
        },
        shimmer: {
          '0%': { backgroundPosition: '-200% 0' },
          '100%': { backgroundPosition: '200% 0' },
        },
        'spin-slow': {
          '0%': { transform: 'rotate(0deg)' },
          '100%': { transform: 'rotate(360deg)' },
        },
        // Money symbols drifting upward and fading out
        rise: {
          '0%': { transform: 'translateY(0) rotate(0deg)', opacity: '0' },
          '12%': { opacity: '0.5' },
          '88%': { opacity: '0.5' },
          '100%': { transform: 'translateY(-110vh) rotate(360deg)', opacity: '0' },
        },
        // Coin flip on its vertical axis
        'coin-flip': {
          '0%, 100%': { transform: 'rotateY(0deg)' },
          '50%': { transform: 'rotateY(180deg)' },
        },
        // Gentle horizontal sway
        sway: {
          '0%, 100%': { transform: 'translateX(0)' },
          '50%': { transform: 'translateX(18px)' },
        },
        // Card entrance
        'card-in': {
          '0%': { opacity: '0', transform: 'translateY(24px) scale(0.97)' },
          '100%': { opacity: '1', transform: 'translateY(0) scale(1)' },
        },
        // Slowly drifting gradient (needs background-size > 100%)
        'gradient-shift': {
          '0%, 100%': { backgroundPosition: '0% 50%' },
          '50%': { backgroundPosition: '100% 50%' },
        },
        // Horizontal scrolling ticker (duplicate content, translate -50%)
        marquee: {
          '0%': { transform: 'translateX(0)' },
          '100%': { transform: 'translateX(-50%)' },
        },
        // Bar growing up from its base
        'grow-bar': {
          '0%': { transform: 'scaleY(0)' },
          '100%': { transform: 'scaleY(1)' },
        },
        // Expanding ring pulse
        'pulse-ring': {
          '0%': { transform: 'scale(0.8)', opacity: '0.6' },
          '100%': { transform: 'scale(2.2)', opacity: '0' },
        },
        // Small vertical bob (scroll indicator)
        bob: {
          '0%, 100%': { transform: 'translateY(0)' },
          '50%': { transform: 'translateY(8px)' },
        },
        // Subtle 3D tilt loop
        tilt: {
          '0%, 100%': { transform: 'rotate(-1deg)' },
          '50%': { transform: 'rotate(1deg)' },
        },
      },
      animation: {
        'fade-up': 'fade-up 0.4s cubic-bezier(0.16, 1, 0.3, 1) both',
        'fade-in': 'fade-in 0.3s ease both',
        'slide-down': 'slide-down 0.2s cubic-bezier(0.16, 1, 0.3, 1) both',
        'slide-up': 'slide-up 0.2s cubic-bezier(0.16, 1, 0.3, 1) both',
        float: 'float 7s ease-in-out infinite',
        'float-slow': 'float 10s ease-in-out infinite 2s',
        'float-delayed': 'float 8s ease-in-out infinite 4s',
        'glow-pulse': 'glow-pulse 3s ease-in-out infinite',
        shimmer: 'shimmer 2.5s linear infinite',
        'spin-slow': 'spin-slow 8s linear infinite',
        rise: 'rise linear infinite',
        'coin-flip': 'coin-flip 4s ease-in-out infinite',
        sway: 'sway 6s ease-in-out infinite',
        'card-in': 'card-in 0.6s cubic-bezier(0.16, 1, 0.3, 1) both',
        'gradient-shift': 'gradient-shift 8s ease infinite',
        marquee: 'marquee 28s linear infinite',
        'grow-bar': 'grow-bar 0.9s cubic-bezier(0.16, 1, 0.3, 1) both',
        'pulse-ring': 'pulse-ring 3s ease-out infinite',
        bob: 'bob 1.6s ease-in-out infinite',
        tilt: 'tilt 6s ease-in-out infinite',
      },
      transitionTimingFunction: {
        spring: 'cubic-bezier(0.16, 1, 0.3, 1)',
      },
    },
  },
  plugins: [],
}
