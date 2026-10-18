import { ReactNode } from 'react'
import { createPortal } from 'react-dom'

interface ModalProps {
  children: ReactNode
  className?: string
}

export function Modal({ children, className = 'w-full max-w-md' }: ModalProps) {
  return createPortal(
    <div className="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto bg-primary-900/40 p-4 backdrop-blur-sm sm:items-center">
      <div className={`my-auto max-h-[calc(100dvh-2rem)] max-w-full overflow-y-auto ${className}`}>
        {children}
      </div>
    </div>,
    document.body,
  )
}
