import { Outlet } from 'react-router-dom'
import { MoneyBackground } from '@/components/ui/MoneyBackground'

export function AuthLayout() {
  return (
    <div
      className="relative flex min-h-screen items-center justify-center overflow-x-hidden px-4 py-10 sm:py-12"
      style={{ background: 'linear-gradient(160deg, #0b1220 0%, #0f1f3a 38%, #16294a 68%, #1a2f52 100%)' }}
    >
      {/* Animated money-themed backdrop */}
      <MoneyBackground />

      <div className="relative w-full max-w-md animate-card-in">
        <div className="mb-10 flex flex-col items-center text-center">
          {/* Spinning coin logo */}
          <div className="mb-4 [perspective:600px]">
            <div className="relative flex h-16 w-16 items-center justify-center rounded-full animate-coin-flip shadow-glass-lg"
              style={{
                background: 'linear-gradient(135deg, #e0bd63 0%, #c8a04a 45%, #a9842f 100%)',
                boxShadow: '0 0 30px -4px rgba(200,160,74,0.6), inset 0 2px 4px rgba(255,255,255,0.4), inset 0 -2px 6px rgba(0,0,0,0.2)',
              }}
            >
              <span className="text-3xl font-bold text-primary-900 drop-shadow">M</span>
              {/* coin rim */}
              <div className="absolute inset-1 rounded-full border-2 border-gold-200/40" />
            </div>
          </div>

          <h1 className="text-3xl font-bold tracking-tight text-white">
            Money<span className="text-gold-300">Mind</span>
          </h1>
          <p className="mt-1.5 text-sm text-primary-300/80">Your premium personal finance platform</p>
        </div>
        <Outlet />
      </div>
    </div>
  )
}
