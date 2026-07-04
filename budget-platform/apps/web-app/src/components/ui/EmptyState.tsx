import { ReactNode } from 'react'
import { Link } from 'react-router-dom'

interface EmptyStateProps {
  title: string
  description?: string
  icon?: ReactNode
  action?: { label: string; to: string }
  compact?: boolean
}

export function EmptyState({ title, description, icon, action, compact = false }: EmptyStateProps) {
  return (
    <div className={`flex flex-col items-center text-center animate-fade-up ${compact ? 'py-6' : 'py-12'}`}>
      {icon && (
        <div className="mb-4 flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-primary-100/80 to-primary-50/60 text-primary-500 shadow-soft ring-1 ring-primary-200/40">
          {icon}
        </div>
      )}
      <p className="text-sm font-semibold text-primary-700">{title}</p>
      {description && <p className="mt-1.5 max-w-xs text-xs leading-relaxed text-primary-400">{description}</p>}
      {action && (
        <Link
          to={action.to}
          className="mt-5 inline-flex items-center justify-center rounded-xl bg-gradient-to-br from-primary-500 to-primary-700 px-4 py-2 text-sm font-medium text-white shadow-soft transition-all duration-200 hover:-translate-y-px hover:from-primary-400 hover:to-primary-600 hover:shadow-glow-primary focus:outline-none focus:ring-2 focus:ring-primary-500 focus:ring-offset-2 active:scale-[0.96]"
        >
          {action.label}
        </Link>
      )}
    </div>
  )
}
