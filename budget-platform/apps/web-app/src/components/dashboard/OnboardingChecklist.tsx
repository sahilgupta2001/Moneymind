import { Link } from 'react-router-dom'
import { Card } from '@/components/ui/Card'

export interface OnboardingStep {
  label: string
  description: string
  to: string
  done: boolean
}

const check = (
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={2.5} strokeLinecap="round" strokeLinejoin="round" className="h-3.5 w-3.5">
    <path d="m20 6-11 11-5-5" />
  </svg>
)

/**
 * First-run guidance: a small checklist that walks a new user through the core setup steps.
 * Renders nothing once every step is complete, so it disappears for established users.
 */
export function OnboardingChecklist({ steps }: { steps: OnboardingStep[] }) {
  const done = steps.filter((s) => s.done).length
  if (done === steps.length) return null

  const nextStep = steps.find((s) => !s.done)

  return (
    <Card className="border-gold-300/50 bg-gold-50/60">
      <div className="mb-4 flex items-center justify-between gap-4">
        <div>
          <h2 className="text-base font-semibold text-primary-800">Get started with MoneyMind</h2>
          <p className="text-xs text-primary-500">A few quick steps to set up your finances.</p>
        </div>
        <span className="shrink-0 text-xs font-semibold text-primary-500">{done} of {steps.length}</span>
      </div>

      <ul className="space-y-2">
        {steps.map((step) => (
          <li key={step.to}>
            <Link
              to={step.to}
              className={`flex items-center gap-3 rounded-xl px-3 py-2 transition-colors ${
                step.done ? 'opacity-60' : 'hover:bg-white/70'
              }`}
            >
              <span
                className={`flex h-6 w-6 shrink-0 items-center justify-center rounded-full border ${
                  step.done
                    ? 'border-positive-500 bg-positive-500 text-white'
                    : 'border-primary-300 text-transparent'
                }`}
                aria-hidden="true"
              >
                {check}
              </span>
              <span className="min-w-0 flex-1">
                <span className={`block text-sm font-medium ${step.done ? 'text-primary-500 line-through' : 'text-primary-800'}`}>
                  {step.label}
                </span>
                <span className="block truncate text-xs text-primary-400">{step.description}</span>
              </span>
              {step === nextStep && (
                <span className="shrink-0 text-xs font-semibold text-primary-600">Start →</span>
              )}
            </Link>
          </li>
        ))}
      </ul>
    </Card>
  )
}
