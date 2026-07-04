import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { MoneyBackground } from '@/components/ui/MoneyBackground'
import { Reveal } from '@/components/ui/Reveal'
import { CountUp } from '@/components/ui/CountUp'

const features = [
  {
    icon: (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} strokeLinecap="round" strokeLinejoin="round" className="h-6 w-6">
        <circle cx="12" cy="12" r="9" /><path d="M12 12 7 7" /><path d="M12 3v9" />
      </svg>
    ),
    title: 'Smart Budgets',
    description: 'Set spending limits per category and get real-time alerts before you overshoot.',
    accent: 'from-positive-500/30 to-positive-600/10',
  },
  {
    icon: (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} strokeLinecap="round" strokeLinejoin="round" className="h-6 w-6">
        <circle cx="12" cy="12" r="9" /><circle cx="12" cy="12" r="5" /><circle cx="12" cy="12" r="1" />
      </svg>
    ),
    title: 'Goal Tracking',
    description: 'Define savings targets, track progress visually, and hit milestones faster.',
    accent: 'from-gold-400/30 to-gold-600/10',
  },
  {
    icon: (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} strokeLinecap="round" strokeLinejoin="round" className="h-6 w-6">
        <path d="M9 18h6" /><path d="M10 21h4" /><path d="M12 3a6 6 0 0 0-3.6 10.8c.5.4.8.9.9 1.5l.1.7h5.2l.1-.7c.1-.6.4-1.1.9-1.5A6 6 0 0 0 12 3z" />
      </svg>
    ),
    title: 'AI Insights',
    description: 'Your personal AI advisor surfaces patterns and recommends actions in plain language.',
    accent: 'from-primary-400/30 to-primary-600/10',
  },
  {
    icon: (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} strokeLinecap="round" strokeLinejoin="round" className="h-6 w-6">
        <path d="M3 8h14l-3-3" /><path d="M21 16H7l3 3" />
      </svg>
    ),
    title: 'Multi-Currency',
    description: 'Manage wallets and transactions in any currency with live exchange rates.',
    accent: 'from-gold-400/30 to-primary-500/10',
  },
  {
    icon: (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} strokeLinecap="round" strokeLinejoin="round" className="h-6 w-6">
        <path d="M3 3v18h18" /><path d="m7 14 3-3 3 3 5-5" />
      </svg>
    ),
    title: 'Deep Analytics',
    description: 'Six-month trend charts, category breakdowns, and a savings rate at a glance.',
    accent: 'from-positive-500/30 to-primary-500/10',
  },
  {
    icon: (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} strokeLinecap="round" strokeLinejoin="round" className="h-6 w-6">
        <path d="M4 6a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-7l-4 4v-4H6a2 2 0 0 1-2-2z" /><path d="M9 9h6M9 12h3" />
      </svg>
    ),
    title: 'AI Assistant',
    description: 'Ask anything about your finances and get contextual, grounded answers instantly.',
    accent: 'from-primary-400/30 to-gold-500/10',
  },
]

const stats = [
  { end: 19, suffix: '+', label: 'Financial modules' },
  { end: 150, suffix: '+', label: 'Currencies supported' },
  { end: 100, suffix: '%', label: 'Private & self-hosted' },
  { text: '24/7', label: 'AI-powered insights' },
]

const steps = [
  {
    n: '01',
    title: 'Create your account',
    description: 'Sign up in seconds with email or Google. Your data stays private and self-hosted.',
  },
  {
    n: '02',
    title: 'Connect your money',
    description: 'Add wallets, categories, and transactions in any currency. Import or log as you go.',
  },
  {
    n: '03',
    title: 'Master your finances',
    description: 'Set budgets and goals, then let AI surface insights and keep you on track.',
  },
]

const currencies = ['₹ INR', '$ USD', '€ EUR', '£ GBP', '¥ JPY', '₿ BTC', '₩ KRW', '¢ CAD', '₣ CHF', '₺ TRY']

export function HomePage() {
  const [scrolled, setScrolled] = useState(false)

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 20)
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => window.removeEventListener('scroll', onScroll)
  }, [])

  return (
    <div className="relative min-h-screen overflow-x-hidden text-white">
      {/* Animated gradient base + money backdrop (fixed parallax layer) */}
      <div
        className="fixed inset-0 -z-10 animate-gradient-shift"
        style={{
          background: 'linear-gradient(135deg, #0b1220 0%, #0f1f3a 30%, #16294a 55%, #1a2f52 80%, #0f1f3a 100%)',
          backgroundSize: '300% 300%',
        }}
      />
      <MoneyBackground fixed />

      {/* Sticky navbar */}
      <nav
        className={`sticky top-0 z-30 transition-all duration-300 ${
          scrolled ? 'border-b border-white/10 bg-primary-900/60 backdrop-blur-xl shadow-glass' : ''
        }`}
      >
        <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-4 sm:px-10">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-primary-400 to-primary-700 shadow-glow-primary">
              <span className="text-base font-bold text-gold-300">M</span>
            </div>
            <span className="text-xl font-bold tracking-tight">
              Money<span className="text-gold-300">Mind</span>
            </span>
          </div>
          <div className="flex items-center gap-2 sm:gap-3">
            <Link
              to="/login"
              className="rounded-xl px-4 py-2 text-sm font-medium text-primary-200 transition-all duration-200 hover:bg-white/10 hover:text-white"
            >
              Sign in
            </Link>
            <Link
              to="/register"
              className="rounded-xl bg-gradient-to-br from-gold-400 to-gold-600 px-4 py-2 text-sm font-semibold text-primary-900 shadow-soft transition-all duration-200 hover:-translate-y-px hover:shadow-glow-gold active:scale-[0.96]"
            >
              Get started
            </Link>
          </div>
        </div>
      </nav>

      {/* Hero */}
      <section className="relative z-10 mx-auto max-w-5xl px-6 pb-20 pt-16 text-center sm:px-10 sm:pt-24 lg:px-16">
        <div className="animate-fade-up">
          <div className="relative mb-7 inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/10 px-4 py-1.5 text-xs font-medium text-gold-200 backdrop-blur-sm">
            <span className="relative flex h-2 w-2">
              <span className="absolute inline-flex h-full w-full rounded-full bg-gold-400 animate-pulse-ring" />
              <span className="relative inline-flex h-2 w-2 rounded-full bg-gold-400" />
            </span>
            Personal finance, reimagined with AI
          </div>

          <h1 className="mb-6 text-5xl font-bold leading-[1.08] tracking-tight sm:text-6xl lg:text-7xl">
            Your money,{' '}
            <span
              className="bg-gradient-to-r from-gold-200 via-gold-400 to-gold-200 bg-clip-text text-transparent animate-gradient-shift"
              style={{ backgroundSize: '200% auto' }}
            >
              mastered.
            </span>
          </h1>

          <p className="mx-auto mb-10 max-w-xl text-lg leading-relaxed text-primary-200/90">
            MoneyMind brings budgets, goals, analytics, and an AI financial advisor together in one
            elegant, privacy-first platform.
          </p>

          <div className="flex flex-col items-center justify-center gap-3 sm:flex-row">
            <Link
              to="/register"
              className="group inline-flex items-center gap-2 rounded-xl bg-gradient-to-br from-gold-400 to-gold-600 px-7 py-3.5 text-base font-semibold text-primary-900 shadow-glass transition-all duration-200 hover:-translate-y-0.5 hover:shadow-glow-gold active:scale-[0.97]"
            >
              Start for free
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={2.2} strokeLinecap="round" strokeLinejoin="round" className="h-4 w-4 transition-transform duration-200 group-hover:translate-x-1">
                <path d="M5 12h14M12 5l7 7-7 7" />
              </svg>
            </Link>
            <Link
              to="/login"
              className="inline-flex items-center gap-2 rounded-xl border border-white/20 bg-white/10 px-7 py-3.5 text-base font-medium text-white backdrop-blur-sm transition-all duration-200 hover:-translate-y-0.5 hover:border-white/35 hover:bg-white/15 active:scale-[0.97]"
            >
              Sign in
            </Link>
          </div>
        </div>

        {/* Hero dashboard preview */}
        <div className="relative mt-16 animate-fade-up" style={{ animationDelay: '120ms' }}>
          {/* Glow behind the card */}
          <div className="absolute inset-x-10 top-8 -z-10 h-full rounded-[2rem] bg-gradient-to-br from-primary-500/30 to-gold-500/20 blur-3xl" />
          <div
            className="mx-auto max-w-3xl overflow-hidden rounded-3xl border border-white/15 shadow-glass-lg backdrop-blur-xl"
            style={{ background: 'rgba(255,255,255,0.07)' }}
          >
            <div className="flex items-center gap-2 border-b border-white/10 px-5 py-3.5">
              <span className="h-2.5 w-2.5 rounded-full bg-negative-500/70" />
              <span className="h-2.5 w-2.5 rounded-full bg-warning-500/70" />
              <span className="h-2.5 w-2.5 rounded-full bg-positive-500/70" />
              <div className="mx-auto h-2 w-40 rounded-full bg-white/10" />
            </div>
            <div className="grid grid-cols-3 gap-3 p-5">
              {[
                { label: 'Net Worth', value: '₹4,28,500', color: 'from-positive-600/30 to-positive-500/10', text: 'text-positive-400' },
                { label: 'This Month', value: '₹32,400', color: 'from-primary-600/30 to-primary-500/10', text: 'text-primary-300' },
                { label: 'Savings Rate', value: '24%', color: 'from-gold-600/30 to-gold-500/10', text: 'text-gold-300' },
              ].map((card, i) => (
                <div
                  key={card.label}
                  className={`rounded-xl border border-white/10 bg-gradient-to-br ${card.color} p-4 animate-fade-up`}
                  style={{ animationDelay: `${250 + i * 100}ms` }}
                >
                  <p className="mb-1 text-[10px] font-medium uppercase tracking-wide text-white/50">{card.label}</p>
                  <p className={`text-lg font-bold ${card.text}`}>{card.value}</p>
                </div>
              ))}
              <div className="col-span-2 rounded-xl border border-white/10 bg-white/5 p-4">
                <p className="mb-3 text-[10px] font-medium uppercase tracking-wide text-white/40">6-Month Trend</p>
                <div className="flex h-16 items-end gap-1.5">
                  {[40, 65, 50, 80, 55, 90].map((h, i) => (
                    <div
                      key={i}
                      className="flex-1 origin-bottom rounded-sm bg-gradient-to-t from-primary-500/70 to-gold-400/40 animate-grow-bar"
                      style={{ height: `${h}%`, animationDelay: `${500 + i * 90}ms` }}
                    />
                  ))}
                </div>
              </div>
              <div className="rounded-xl border border-white/10 bg-white/5 p-4">
                <p className="mb-3 text-[10px] font-medium uppercase tracking-wide text-white/40">Budgets</p>
                <div className="space-y-2">
                  {[
                    { name: 'Food', pct: 72, color: 'bg-positive-500' },
                    { name: 'Travel', pct: 45, color: 'bg-gold-400' },
                    { name: 'Bills', pct: 91, color: 'bg-negative-500' },
                  ].map((b) => (
                    <div key={b.name}>
                      <div className="mb-0.5 flex justify-between">
                        <span className="text-[9px] text-white/50">{b.name}</span>
                        <span className="text-[9px] text-white/50">{b.pct}%</span>
                      </div>
                      <div className="h-1 overflow-hidden rounded-full bg-white/10">
                        <div className={`h-full origin-left rounded-full ${b.color} animate-grow-bar`} style={{ width: `${b.pct}%` }} />
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>
        </div>

        {/* Scroll indicator */}
        <div className="mt-14 flex justify-center">
          <div className="flex h-9 w-6 items-start justify-center rounded-full border-2 border-white/25 p-1.5">
            <span className="h-1.5 w-1 rounded-full bg-white/60 animate-bob" />
          </div>
        </div>
      </section>

      {/* Currency marquee ticker */}
      <section className="relative z-10 border-y border-white/10 bg-white/[0.03] py-5 backdrop-blur-sm">
        <div className="relative overflow-hidden">
          {/* edge fades */}
          <div className="pointer-events-none absolute inset-y-0 left-0 z-10 w-24 bg-gradient-to-r from-[#101d36] to-transparent" />
          <div className="pointer-events-none absolute inset-y-0 right-0 z-10 w-24 bg-gradient-to-l from-[#101d36] to-transparent" />
          <div className="flex w-max animate-marquee gap-12">
            {[...currencies, ...currencies].map((c, i) => (
              <span key={i} className="whitespace-nowrap text-lg font-semibold tracking-wide text-primary-200/50">
                {c}
              </span>
            ))}
          </div>
        </div>
      </section>

      {/* Stats */}
      <section className="relative z-10 py-16">
        <div className="mx-auto grid max-w-4xl grid-cols-2 gap-8 px-6 sm:grid-cols-4 sm:px-10">
          {stats.map((s, i) => (
            <Reveal key={s.label} delay={i * 90} from="scale">
              <div className="text-center">
                <p className="bg-gradient-to-br from-white to-primary-300 bg-clip-text text-4xl font-bold text-transparent">
                  {'text' in s ? s.text : <CountUp end={s.end!} suffix={s.suffix} />}
                </p>
                <p className="mt-1.5 text-sm text-primary-400">{s.label}</p>
              </div>
            </Reveal>
          ))}
        </div>
      </section>

      {/* Features */}
      <section className="relative z-10 mx-auto max-w-6xl px-6 py-20 sm:px-10 lg:px-16">
        <Reveal>
          <div className="mb-14 text-center">
            <span className="text-xs font-semibold uppercase tracking-[0.2em] text-gold-300/80">Features</span>
            <h2 className="mt-3 text-3xl font-bold tracking-tight sm:text-4xl">Everything your finances need</h2>
            <p className="mt-3 text-base text-primary-300/80">One platform. Every tool. Zero compromises.</p>
          </div>
        </Reveal>
        <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
          {features.map((f, i) => (
            <Reveal key={f.title} delay={(i % 3) * 100}>
              <div className="group relative h-full overflow-hidden rounded-2xl border border-white/10 bg-white/5 p-6 backdrop-blur-sm transition-all duration-300 hover:-translate-y-1.5 hover:border-white/25 hover:bg-white/10 hover:shadow-glass-lg">
                {/* hover glow */}
                <div className={`pointer-events-none absolute -right-8 -top-8 h-28 w-28 rounded-full bg-gradient-to-br ${f.accent} opacity-0 blur-2xl transition-opacity duration-500 group-hover:opacity-100`} />
                <div className={`relative mb-4 inline-flex h-12 w-12 items-center justify-center rounded-xl bg-gradient-to-br ${f.accent} text-gold-200 ring-1 ring-white/10 transition-all duration-300 group-hover:scale-110 group-hover:shadow-glow-primary`}>
                  {f.icon}
                </div>
                <h3 className="relative mb-2 text-base font-semibold text-white">{f.title}</h3>
                <p className="relative text-sm leading-relaxed text-primary-300/80">{f.description}</p>
              </div>
            </Reveal>
          ))}
        </div>
      </section>

      {/* How it works */}
      <section className="relative z-10 mx-auto max-w-6xl px-6 py-20 sm:px-10 lg:px-16">
        <Reveal>
          <div className="mb-14 text-center">
            <span className="text-xs font-semibold uppercase tracking-[0.2em] text-gold-300/80">How it works</span>
            <h2 className="mt-3 text-3xl font-bold tracking-tight sm:text-4xl">Up and running in three steps</h2>
          </div>
        </Reveal>
        <div className="relative grid gap-6 md:grid-cols-3">
          {/* connecting line */}
          <div className="pointer-events-none absolute left-0 right-0 top-12 hidden h-px bg-gradient-to-r from-transparent via-white/15 to-transparent md:block" />
          {steps.map((step, i) => (
            <Reveal key={step.n} delay={i * 130}>
              <div className="relative h-full rounded-2xl border border-white/10 bg-white/5 p-7 text-center backdrop-blur-sm transition-all duration-300 hover:-translate-y-1 hover:border-white/20 hover:bg-white/10">
                <div className="mx-auto mb-5 flex h-12 w-12 items-center justify-center rounded-full bg-gradient-to-br from-gold-400 to-gold-600 text-base font-bold text-primary-900 shadow-glow-gold">
                  {step.n}
                </div>
                <h3 className="mb-2 text-lg font-semibold text-white">{step.title}</h3>
                <p className="text-sm leading-relaxed text-primary-300/80">{step.description}</p>
              </div>
            </Reveal>
          ))}
        </div>
      </section>

      {/* CTA */}
      <section className="relative z-10 mx-auto max-w-3xl px-6 py-20 sm:px-10">
        <Reveal from="scale">
          <div
            className="relative overflow-hidden rounded-3xl border border-white/15 p-10 text-center backdrop-blur-xl sm:p-14"
            style={{ background: 'linear-gradient(135deg, rgba(30,58,95,0.7) 0%, rgba(22,41,74,0.85) 100%)' }}
          >
            {/* shimmer sweep */}
            <div
              className="pointer-events-none absolute inset-0 animate-shimmer opacity-60"
              style={{
                background: 'linear-gradient(110deg, transparent 35%, rgba(200,160,74,0.12) 50%, transparent 65%)',
                backgroundSize: '200% 100%',
              }}
            />
            <div className="relative">
              <div className="mx-auto mb-8 h-px w-16 bg-gradient-to-r from-transparent via-gold-400 to-transparent" />
              <h2 className="mb-4 text-3xl font-bold tracking-tight sm:text-4xl">Ready to take control?</h2>
              <p className="mb-8 text-base text-primary-200/85">
                Join MoneyMind and start making every rupee count. Free to get started, no credit card needed.
              </p>
              <Link
                to="/register"
                className="group inline-flex items-center gap-2 rounded-xl bg-gradient-to-br from-gold-400 to-gold-600 px-8 py-3.5 text-base font-semibold text-primary-900 shadow-glow-gold transition-all duration-200 hover:-translate-y-0.5 active:scale-[0.97]"
              >
                Create your account
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={2.2} strokeLinecap="round" strokeLinejoin="round" className="h-4 w-4 transition-transform duration-200 group-hover:translate-x-1">
                  <path d="M5 12h14M12 5l7 7-7 7" />
                </svg>
              </Link>
              <p className="mt-4 text-xs text-primary-400">
                Already have an account?{' '}
                <Link to="/login" className="text-primary-200 underline underline-offset-2 transition-colors hover:text-white">
                  Sign in
                </Link>
              </p>
            </div>
          </div>
        </Reveal>
      </section>

      {/* Footer */}
      <footer className="relative z-10 border-t border-white/10 px-6 py-8 text-center sm:px-10">
        <p className="text-sm text-primary-400">
          © {new Date().getFullYear()} MoneyMind · Your premium personal finance platform
        </p>
      </footer>
    </div>
  )
}
