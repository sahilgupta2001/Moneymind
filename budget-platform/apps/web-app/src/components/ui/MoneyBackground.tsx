import { useMemo } from 'react'

const SYMBOLS = ['₹', '$', '€', '£', '¥', '₿', '¢', '₩']

interface FloatingSymbol {
  symbol: string
  left: number
  size: number
  duration: number
  delay: number
  opacity: number
}

interface MoneyBackgroundProps {
  /** Pin to the viewport (parallax layer for long scrolling pages) instead of the parent box. */
  fixed?: boolean
}

/**
 * Animated money-themed backdrop: currency symbols drift upward across the screen,
 * over ambient gradient orbs and a faint grid. Decorative only (aria-hidden).
 */
export function MoneyBackground({ fixed = false }: MoneyBackgroundProps) {
  // Generated once per mount so positions stay stable across re-renders.
  const symbols = useMemo<FloatingSymbol[]>(
    () =>
      Array.from({ length: 18 }, (_, i) => {
        const duration = 16 + Math.random() * 14
        return {
          symbol: SYMBOLS[i % SYMBOLS.length],
          left: Math.random() * 100,
          size: 14 + Math.random() * 30,
          duration,
          // Negative delay starts each symbol partway through its cycle, so on first paint
          // they're already spread across the whole screen and flow continuously.
          delay: -Math.random() * duration,
          opacity: 0.18 + Math.random() * 0.28,
        }
      }),
    []
  )

  return (
    <div className={`pointer-events-none ${fixed ? 'fixed' : 'absolute'} inset-0 overflow-hidden`} aria-hidden="true">
      {/* Ambient gradient orbs */}
      <div className="absolute -left-40 -top-40 h-[500px] w-[500px] rounded-full bg-primary-500/25 blur-3xl animate-float" />
      <div className="absolute -bottom-44 -right-28 h-[480px] w-[480px] rounded-full bg-gold-500/20 blur-3xl animate-float-slow" />
      <div className="absolute left-1/3 top-1/2 h-72 w-72 rounded-full bg-primary-400/15 blur-3xl animate-float-delayed" />
      <div className="absolute right-1/4 top-1/4 h-56 w-56 rounded-full bg-gold-400/12 blur-2xl animate-float" />

      {/* Faint grid */}
      <div
        className="absolute inset-0 opacity-[0.03]"
        style={{
          backgroundImage:
            'linear-gradient(rgba(255,255,255,0.8) 1px, transparent 1px), linear-gradient(90deg, rgba(255,255,255,0.8) 1px, transparent 1px)',
          backgroundSize: '52px 52px',
        }}
      />

      {/* Rising currency symbols */}
      {symbols.map((s, i) => (
        <span
          key={i}
          className="absolute bottom-0 select-none font-bold text-gold-300 animate-rise"
          style={{
            left: `${s.left}%`,
            fontSize: `${s.size}px`,
            opacity: s.opacity,
            animationDuration: `${s.duration}s`,
            animationDelay: `${s.delay}s`,
            textShadow: '0 0 18px rgba(200,160,74,0.35)',
          }}
        >
          {s.symbol}
        </span>
      ))}
    </div>
  )
}
