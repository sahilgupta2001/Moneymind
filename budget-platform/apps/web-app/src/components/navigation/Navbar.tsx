import { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '@/context/AuthContext'

function initials(name?: string): string {
  if (!name) return 'U'
  const parts = name.trim().split(/\s+/)
  return ((parts[0]?.[0] ?? '') + (parts[1]?.[0] ?? '')).toUpperCase() || 'U'
}

interface NavbarProps {
  onMenuClick: () => void
}

export function Navbar({ onMenuClick }: NavbarProps) {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const menuRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    function onClick(e: MouseEvent) {
      if (menuRef.current && !menuRef.current.contains(e.target as Node)) setOpen(false)
    }
    function onKey(e: KeyboardEvent) {
      if (e.key === 'Escape') setOpen(false)
    }
    document.addEventListener('mousedown', onClick)
    document.addEventListener('keydown', onKey)
    return () => {
      document.removeEventListener('mousedown', onClick)
      document.removeEventListener('keydown', onKey)
    }
  }, [])

  const handleLogout = async () => {
    await logout()
    navigate('/login', { replace: true })
  }

  return (
    <header className="glass-strong z-10 flex h-16 shrink-0 items-center justify-between gap-3 border-x-0 border-t-0 border-b border-white/40 px-4 sm:px-6">
      <button
        onClick={onMenuClick}
        aria-label="Open menu"
        className="flex h-9 w-9 cursor-pointer items-center justify-center rounded-xl text-primary-500 transition-all duration-200 hover:bg-white/70 hover:text-primary-800 hover:shadow-soft md:hidden"
      >
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} strokeLinecap="round" className="h-5 w-5">
          <path d="M3 6h18M3 12h18M3 18h18" />
        </svg>
      </button>

      <div className="flex flex-1 items-center justify-end gap-3">
        <div className="relative" ref={menuRef}>
          <button
            onClick={() => setOpen((v) => !v)}
            className="flex cursor-pointer items-center gap-3 rounded-xl border border-transparent px-2 py-1.5 transition-all duration-200 hover:bg-white/70 hover:border-white/60 hover:shadow-soft"
            aria-haspopup="menu"
            aria-expanded={open}
          >
            <div className="hidden text-right sm:block">
              <p className="text-sm font-semibold leading-tight text-primary-800">{user?.name ?? 'User'}</p>
              <p className="text-xs leading-tight text-primary-400">{user?.baseCurrency ?? ''}</p>
            </div>
            <div className="relative flex h-9 w-9 items-center justify-center rounded-full bg-gradient-to-br from-primary-500 to-primary-700 shadow-soft ring-2 ring-white/60 transition-all duration-200 hover:ring-white/90">
              <span className="text-xs font-bold text-gold-300">{initials(user?.name)}</span>
            </div>
          </button>

          {open && (
            <div
              role="menu"
              className="glass-strong absolute right-0 mt-2 w-60 overflow-hidden rounded-2xl py-1 animate-slide-down shadow-glass-lg"
            >
              <div className="border-b border-white/50 px-4 py-3 bg-gradient-to-r from-primary-50/30 to-transparent">
                <p className="truncate text-sm font-semibold text-primary-800">{user?.name ?? 'User'}</p>
                <p className="truncate text-xs text-primary-400 mt-0.5">{user?.email ?? ''}</p>
              </div>
              <button
                role="menuitem"
                onClick={() => { setOpen(false); navigate('/settings') }}
                className="flex w-full cursor-pointer items-center gap-2.5 px-4 py-2.5 text-left text-sm text-primary-600 transition-all duration-200 hover:bg-white/70 hover:text-primary-800"
              >
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} className="h-4 w-4" aria-hidden="true">
                  <circle cx="12" cy="12" r="3" />
                  <path d="M12 3v2M12 19v2M3 12h2M19 12h2" strokeLinecap="round" />
                </svg>
                Settings
              </button>
              <button
                role="menuitem"
                onClick={handleLogout}
                className="flex w-full cursor-pointer items-center gap-2.5 px-4 py-2.5 text-left text-sm text-negative-600 transition-all duration-200 hover:bg-negative-50/80"
              >
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} strokeLinecap="round" strokeLinejoin="round" className="h-4 w-4" aria-hidden="true">
                  <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
                  <path d="m16 17 5-5-5-5" />
                  <path d="M21 12H9" />
                </svg>
                Sign out
              </button>
            </div>
          )}
        </div>
      </div>
    </header>
  )
}
