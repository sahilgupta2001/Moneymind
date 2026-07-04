import { useEffect, useState, ReactNode } from 'react'
import { NavLink, useLocation } from 'react-router-dom'
import { notificationService } from '@/services/api/notification.service'
import { paymentImportService } from '@/services/api/paymentImport.service'

const icon = (path: ReactNode) => (
  <svg
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    strokeWidth={1.75}
    strokeLinecap="round"
    strokeLinejoin="round"
    className="h-[18px] w-[18px] shrink-0"
    aria-hidden="true"
  >
    {path}
  </svg>
)

const icons = {
  dashboard: icon(<><rect x="3" y="3" width="7" height="9" rx="1" /><rect x="14" y="3" width="7" height="5" rx="1" /><rect x="14" y="12" width="7" height="9" rx="1" /><rect x="3" y="16" width="7" height="5" rx="1" /></>),
  wallets: icon(<><path d="M3 7a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z" /><path d="M16 12h.01" /><path d="M3 9h18" /></>),
  categories: icon(<><path d="M7 7h.01" /><path d="M3 5a2 2 0 0 1 2-2h5l9 9a2 2 0 0 1 0 3l-5 5a2 2 0 0 1-3 0L3 11z" /></>),
  transactions: icon(<><path d="M17 3v18" /><path d="m21 7-4-4-4 4" /><path d="M7 21V3" /><path d="m3 17 4 4 4-4" /></>),
  budgets: icon(<><circle cx="12" cy="12" r="9" /><path d="M12 12 7 7" /><path d="M12 3v9" /></>),
  goals: icon(<><circle cx="12" cy="12" r="9" /><circle cx="12" cy="12" r="5" /><circle cx="12" cy="12" r="1" /></>),
  loans: icon(<><path d="M3 10h18" /><path d="M5 6h14a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2z" /><path d="M7 15h3" /></>),
  recurring: icon(<><path d="M3 2v6h6" /><path d="M3.5 8a9 9 0 1 1-.5 5" /><path d="M12 7v5l3 2" /></>),
  smartimport: icon(<><path d="M12 3v12" /><path d="m7 12 5 5 5-5" /><path d="M5 21h14" /></>),
  analytics: icon(<><path d="M3 3v18h18" /><path d="m7 14 3-3 3 3 5-5" /></>),
  insights: icon(<><path d="M9 18h6" /><path d="M10 21h4" /><path d="M12 3a6 6 0 0 0-3.6 10.8c.5.4.8.9.9 1.5l.1.7h5.2l.1-.7c.1-.6.4-1.1.9-1.5A6 6 0 0 0 12 3z" /></>),
  notifications: icon(<><path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9" /><path d="M10.3 21a1.94 1.94 0 0 0 3.4 0" /></>),
  reports: icon(<><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" /><path d="M14 2v6h6" /><path d="M9 13h6M9 17h4" /></>),
  compliance: icon(<><rect x="3" y="4" width="18" height="18" rx="2" /><path d="M16 2v4M8 2v4M3 10h18" /><path d="m9 16 2 2 4-4" /></>),
  vault: icon(<><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" /><path d="M14 2v6h6" /><circle cx="12" cy="15" r="2" /><path d="M12 11v1M12 18v1" /></>),
  coa: icon(<><path d="M3 3v18h18" /><rect x="7" y="12" width="3" height="6" /><rect x="12" y="8" width="3" height="10" /><rect x="17" y="5" width="3" height="13" /></>),
  journal: icon(<><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20" /><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z" /><path d="M9 7h7M9 11h7" /></>),
  scale: icon(<><path d="M12 3v18" /><path d="M5 7h14" /><path d="m5 7-2 6h4z" /><path d="m19 7-2 6h4z" /><path d="M8 21h8" /></>),
  exchange: icon(<><path d="M3 8h14l-3-3" /><path d="M21 16H7l3 3" /></>),
  knowledge: icon(<><path d="M4 5a2 2 0 0 1 2-2h12v18H6a2 2 0 0 1-2-2z" /><path d="M8 7h7M8 11h7" /></>),
  assistant: icon(<><path d="M4 6a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-7l-4 4v-4H6a2 2 0 0 1-2-2z" /><path d="M9 9h6M9 12h3" /></>),
  agents: icon(<><rect x="4" y="8" width="16" height="11" rx="2" /><path d="M12 8V4" /><circle cx="12" cy="3" r="1" /><path d="M9 13h.01M15 13h.01" /><path d="M2 13v3M22 13v3" /></>),
  audit: icon(<><path d="M9 11l3 3 8-8" /><path d="M20 12v6a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h9" /></>),
  settings: icon(<><circle cx="12" cy="12" r="3" /><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z" /></>),
} as const

type NavItem = { label: string; to: string; icon: ReactNode }
type NavGroup = { heading: string; items: NavItem[] }

const navGroups: NavGroup[] = [
  {
    heading: 'Overview',
    items: [{ label: 'Dashboard', to: '/dashboard', icon: icons.dashboard }],
  },
  {
    heading: 'Money',
    items: [
      { label: 'Wallets', to: '/wallets', icon: icons.wallets },
      { label: 'Categories', to: '/categories', icon: icons.categories },
      { label: 'Transactions', to: '/transactions', icon: icons.transactions },
      { label: 'Smart Import', to: '/smart-import', icon: icons.smartimport },
      { label: 'Budgets', to: '/budgets', icon: icons.budgets },
      { label: 'Goals', to: '/goals', icon: icons.goals },
      { label: 'Loans', to: '/loans', icon: icons.loans },
      { label: 'Recurring', to: '/recurring', icon: icons.recurring },
    ],
  },
  {
    heading: 'Insights',
    items: [
      { label: 'Analytics', to: '/analytics', icon: icons.analytics },
      { label: 'AI Insights', to: '/insights', icon: icons.insights },
      { label: 'Reports', to: '/reports', icon: icons.reports },
      { label: 'Compliance', to: '/compliance', icon: icons.compliance },
      { label: 'Document Vault', to: '/vault', icon: icons.vault },
    ],
  },
  {
    heading: 'Accounting',
    items: [
      { label: 'Chart of Accounts', to: '/ledger/accounts', icon: icons.coa },
      { label: 'Journal', to: '/ledger/journal', icon: icons.journal },
      { label: 'Trial Balance', to: '/ledger/trial-balance', icon: icons.scale },
      { label: 'Financial Statements', to: '/ledger/statements', icon: icons.reports },
      { label: 'Fixed Assets', to: '/assets', icon: icons.wallets },
      { label: 'Bank Reconciliation', to: '/reconciliation', icon: icons.recurring },
      { label: 'Invoices', to: '/invoices', icon: icons.transactions },
      { label: 'Payroll', to: '/payroll', icon: icons.agents },
      { label: 'GSTR-2B', to: '/gst2b', icon: icons.exchange },
      { label: 'Notices', to: '/notices', icon: icons.notifications },
      { label: 'Inventory', to: '/inventory', icon: icons.wallets },
    ],
  },
  {
    heading: 'AI',
    items: [
      { label: 'Assistant', to: '/assistant', icon: icons.assistant },
      { label: 'Agents', to: '/agents', icon: icons.agents },
      { label: 'Knowledge Base', to: '/knowledge', icon: icons.knowledge },
    ],
  },
  {
    heading: 'System',
    items: [
      { label: 'Notifications', to: '/notifications', icon: icons.notifications },
      { label: 'Exchange Rates', to: '/exchange-rates', icon: icons.exchange },
      { label: 'Audit Trail', to: '/audit', icon: icons.audit },
      { label: 'Settings', to: '/settings', icon: icons.settings },
    ],
  },
]

interface SidebarProps {
  open: boolean
  onClose: () => void
}

export function Sidebar({ open, onClose }: SidebarProps) {
  const location = useLocation()
  const [unread, setUnread] = useState(0)
  const [pendingImports, setPendingImports] = useState(0)

  useEffect(() => {
    let active = true
    notificationService
      .unreadCount()
      .then((r) => { if (active) setUnread(r.count) })
      .catch(() => {})
    paymentImportService
      .pendingCount()
      .then((r) => { if (active) setPendingImports(r.count) })
      .catch(() => {})
    return () => { active = false }
  }, [location.pathname])

  return (
    <>
      {/* Mobile backdrop */}
      {open && (
        <div
          className="fixed inset-0 z-30 bg-primary-900/50 backdrop-blur-sm md:hidden animate-fade-in"
          onClick={onClose}
          aria-hidden="true"
        />
      )}

      <aside
        className={`
          glass-strong fixed inset-y-0 left-0 z-40 flex w-64 shrink-0 flex-col
          border-y-0 border-l-0 border-r border-white/50
          transition-transform duration-300 ease-spring
          md:static md:z-20 md:translate-x-0
          ${open ? 'translate-x-0' : '-translate-x-full'}
        `}
      >
        {/* Logo header */}
        <div className="flex h-16 items-center justify-between gap-2.5 px-5 border-b border-white/40">
          <div className="flex items-center gap-2.5">
            <div className="relative flex h-8 w-8 items-center justify-center rounded-xl bg-gradient-to-br from-primary-500 to-primary-800 shadow-glow-primary">
              <span className="text-sm font-bold text-gold-300">M</span>
              <div className="absolute inset-0 rounded-xl ring-1 ring-white/20" />
            </div>
            <span className="text-lg font-bold tracking-tight text-primary-800">
              Money<span className="text-primary-500">Mind</span>
            </span>
          </div>
          <button
            onClick={onClose}
            aria-label="Close menu"
            className="flex h-8 w-8 cursor-pointer items-center justify-center rounded-lg text-primary-400 hover:bg-white/70 hover:text-primary-700 md:hidden transition-all duration-200"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} strokeLinecap="round" className="h-5 w-5">
              <path d="M18 6 6 18M6 6l12 12" />
            </svg>
          </button>
        </div>

        <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-1">
          {navGroups.map((group) => (
            <div key={group.heading} className="mb-4">
              <p className="px-3 pb-2 pt-1 text-[10px] font-semibold uppercase tracking-widest text-primary-400/70">
                {group.heading}
              </p>
              <ul className="space-y-0.5">
                {group.items.map((item) => (
                  <li key={item.to}>
                    <NavLink
                      to={item.to}
                      onClick={onClose}
                      className={({ isActive }) =>
                        `group relative flex items-center gap-3 rounded-xl px-3 py-2 text-sm font-medium transition-all duration-200 ease-spring ${
                          isActive
                            ? 'bg-gradient-to-r from-primary-600 to-primary-700 text-white shadow-soft shadow-primary-900/20'
                            : 'text-primary-500 hover:bg-white/60 hover:text-primary-800'
                        }`
                      }
                    >
                      {({ isActive }) => (
                        <>
                          {isActive && (
                            <span className="absolute left-0 top-1/2 h-5 w-0.5 -translate-y-1/2 rounded-full bg-gold-400" />
                          )}
                          <span className={`transition-colors duration-200 ${isActive ? 'text-gold-300' : 'text-primary-400 group-hover:text-primary-600'}`}>
                            {item.icon}
                          </span>
                          <span className="flex-1">{item.label}</span>
                          {item.to === '/notifications' && unread > 0 && (
                            <span className="inline-flex min-w-[1.25rem] items-center justify-center rounded-full bg-negative-500 px-1.5 text-[10px] font-bold text-white animate-fade-in">
                              {unread}
                            </span>
                          )}
                          {item.to === '/smart-import' && pendingImports > 0 && (
                            <span className="inline-flex min-w-[1.25rem] items-center justify-center rounded-full bg-gold-500 px-1.5 text-[10px] font-bold text-white animate-fade-in">
                              {pendingImports}
                            </span>
                          )}
                        </>
                      )}
                    </NavLink>
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </nav>

        {/* Footer version tag */}
        <div className="border-t border-white/40 px-5 py-3">
          <p className="text-[10px] text-primary-400/60 font-medium tracking-wide">MoneyMind v1.0</p>
        </div>
      </aside>
    </>
  )
}
