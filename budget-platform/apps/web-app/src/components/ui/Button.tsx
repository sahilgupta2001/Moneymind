import { ButtonHTMLAttributes, forwardRef } from 'react'

type Variant = 'primary' | 'secondary' | 'ghost' | 'danger'
type Size = 'sm' | 'md' | 'lg'

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: Variant
  size?: Size
  loading?: boolean
}

const variantClasses: Record<Variant, string> = {
  primary:
    'bg-gradient-to-br from-primary-500 to-primary-700 text-white shadow-soft hover:from-primary-400 hover:to-primary-600 hover:shadow-glow-primary focus:ring-primary-500 active:scale-[0.96] active:shadow-soft',
  secondary:
    'border border-white/70 bg-white/75 text-primary-700 backdrop-blur hover:bg-white/95 hover:border-white hover:shadow-glass focus:ring-primary-400 active:scale-[0.96]',
  ghost:
    'text-primary-600 hover:bg-primary-50/90 hover:text-primary-800 focus:ring-primary-400 active:scale-[0.96]',
  danger:
    'bg-gradient-to-br from-negative-500 to-negative-700 text-white shadow-soft hover:from-negative-400 hover:to-negative-600 hover:shadow-glass focus:ring-negative-500 active:scale-[0.96]',
}

const sizeClasses: Record<Size, string> = {
  sm: 'px-3 py-1.5 text-sm',
  md: 'px-4 py-2 text-sm',
  lg: 'px-6 py-3 text-base',
}

export const Button = forwardRef<HTMLButtonElement, ButtonProps>(
  ({ variant = 'primary', size = 'md', loading = false, children, disabled, className = '', ...props }, ref) => {
    return (
      <button
        ref={ref}
        disabled={disabled || loading}
        className={`
          inline-flex cursor-pointer items-center justify-center rounded-xl font-medium
          transition-all duration-200 ease-spring focus:outline-none focus:ring-2 focus:ring-offset-2
          hover:-translate-y-px
          disabled:cursor-not-allowed disabled:opacity-50 disabled:hover:translate-y-0 disabled:hover:shadow-none
          ${variantClasses[variant]} ${sizeClasses[size]} ${className}
        `}
        {...props}
      >
        {loading && (
          <svg className="mr-2 h-4 w-4 animate-spin" fill="none" viewBox="0 0 24 24">
            <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" />
            <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4z" />
          </svg>
        )}
        {children}
      </button>
    )
  }
)

Button.displayName = 'Button'
