import { InputHTMLAttributes, forwardRef } from 'react'

interface InputProps extends InputHTMLAttributes<HTMLInputElement> {
  label?: string
  error?: string
}

export const Input = forwardRef<HTMLInputElement, InputProps>(
  ({ label, error, id, className = '', ...props }, ref) => {
    return (
      <div className="flex flex-col gap-1.5">
        {label && (
          <label htmlFor={id} className="text-sm font-medium text-primary-700">
            {label}
          </label>
        )}
        <input
          ref={ref}
          id={id}
          className={`
            rounded-xl border bg-white/75 px-3.5 py-2.5 text-sm text-primary-900 shadow-soft backdrop-blur
            placeholder:text-primary-400/60
            transition-all duration-200 ease-spring
            focus:outline-none focus:ring-2 focus:ring-offset-1 focus:bg-white/95 focus:shadow-glass
            disabled:cursor-not-allowed disabled:bg-primary-100/70 disabled:opacity-60
            ${error
              ? 'border-negative-400 focus:ring-negative-400 focus:border-negative-400'
              : 'border-white/70 focus:ring-primary-500 focus:border-primary-400/60'
            }
            ${className}
          `}
          {...props}
        />
        {error && (
          <p className="flex items-center gap-1 text-xs text-negative-600 animate-fade-in">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={2} className="h-3 w-3 shrink-0">
              <circle cx="12" cy="12" r="10" />
              <path d="M12 8v4M12 16h.01" strokeLinecap="round" />
            </svg>
            {error}
          </p>
        )}
      </div>
    )
  }
)

Input.displayName = 'Input'
