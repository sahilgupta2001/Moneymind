import { HTMLAttributes } from 'react'

interface CardProps extends HTMLAttributes<HTMLDivElement> {
  padding?: boolean
  interactive?: boolean
  glow?: boolean
}

export function Card({ children, padding = true, interactive = false, glow = false, className = '', ...props }: CardProps) {
  return (
    <div
      className={`
        glass rounded-2xl transition-all duration-300 ease-spring
        ${interactive ? 'glass-hover cursor-pointer hover:shadow-glow-primary' : ''}
        ${glow ? 'ring-1 ring-primary-200/50 hover:ring-primary-300/60' : ''}
        ${padding ? 'p-6' : ''}
        ${className}
      `}
      {...props}
    >
      {children}
    </div>
  )
}
