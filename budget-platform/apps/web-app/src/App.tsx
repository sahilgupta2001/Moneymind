import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import { AuthProvider } from '@/context/AuthContext'
import { ProtectedRoute } from '@/components/auth/ProtectedRoute'
import { RootLayout } from '@/layouts/RootLayout'
import { AuthLayout } from '@/layouts/AuthLayout'
import { HomePage } from '@/pages/home/HomePage'
import { LoginPage } from '@/pages/auth/LoginPage'
import { RegisterPage } from '@/pages/auth/RegisterPage'
import { ForgotPasswordPage } from '@/pages/auth/ForgotPasswordPage'
import { ResetPasswordPage } from '@/pages/auth/ResetPasswordPage'
import { DashboardPage } from '@/pages/dashboard/DashboardPage'
import { WalletsPage } from '@/pages/wallets/WalletsPage'
import { CategoriesPage } from '@/pages/categories/CategoriesPage'
import { TransactionsPage } from '@/pages/transactions/TransactionsPage'
import { BudgetsPage } from '@/pages/budgets/BudgetsPage'
import { GoalsPage } from '@/pages/goals/GoalsPage'
import { AnalyticsPage } from '@/pages/analytics/AnalyticsPage'
import { NotificationsPage } from '@/pages/notifications/NotificationsPage'
import { ReportsPage } from '@/pages/reports/ReportsPage'
import { LoansPage } from '@/pages/loans/LoansPage'
import { RecurringPage } from '@/pages/recurring/RecurringPage'
import { SmartImportPage } from '@/pages/imports/SmartImportPage'
import { ExchangeRatesPage } from '@/pages/currency/ExchangeRatesPage'
import { KnowledgeBasePage } from '@/pages/knowledge/KnowledgeBasePage'
import { AssistantPage } from '@/pages/assistant/AssistantPage'
import { AgentsPage } from '@/pages/agents/AgentsPage'
import { ProfilePage } from '@/pages/profile/ProfilePage'
import { InsightsPage } from '@/pages/insights/InsightsPage'
import { CompliancePage } from '@/pages/compliance/CompliancePage'
import { VaultPage } from '@/pages/vault/VaultPage'
import { AuditTrailPage } from '@/pages/audit/AuditTrailPage'
import { TrialBalancePage } from '@/pages/ledger/TrialBalancePage'
import { ChartOfAccountsPage } from '@/pages/ledger/ChartOfAccountsPage'
import { JournalPage } from '@/pages/ledger/JournalPage'
import { FinancialStatementsPage } from '@/pages/ledger/FinancialStatementsPage'
import { FixedAssetsPage } from '@/pages/assets/FixedAssetsPage'
import { BankReconciliationPage } from '@/pages/reconciliation/BankReconciliationPage'
import { InvoicesPage } from '@/pages/invoices/InvoicesPage'
import { PayrollPage } from '@/pages/payroll/PayrollPage'
import { Gst2bPage } from '@/pages/gst2b/Gst2bPage'
import { NoticesPage } from '@/pages/notices/NoticesPage'
import { InventoryPage } from '@/pages/inventory/InventoryPage'

function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route element={<AuthLayout />}>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/forgot-password" element={<ForgotPasswordPage />} />
            <Route path="/reset-password" element={<ResetPasswordPage />} />
          </Route>

          <Route path="/" element={<HomePage />} />

          <Route element={<ProtectedRoute />}>
            <Route element={<RootLayout />}>
              <Route path="/dashboard" element={<DashboardPage />} />
              <Route path="/wallets" element={<WalletsPage />} />
              <Route path="/categories" element={<CategoriesPage />} />
              <Route path="/transactions" element={<TransactionsPage />} />
              <Route path="/budgets" element={<BudgetsPage />} />
              <Route path="/goals" element={<GoalsPage />} />
              <Route path="/analytics" element={<AnalyticsPage />} />
              <Route path="/insights" element={<InsightsPage />} />
              <Route path="/notifications" element={<NotificationsPage />} />
              <Route path="/reports" element={<ReportsPage />} />
              <Route path="/compliance" element={<CompliancePage />} />
              <Route path="/vault" element={<VaultPage />} />
              <Route path="/audit" element={<AuditTrailPage />} />
              <Route path="/ledger/accounts" element={<ChartOfAccountsPage />} />
              <Route path="/ledger/journal" element={<JournalPage />} />
              <Route path="/ledger/trial-balance" element={<TrialBalancePage />} />
              <Route path="/ledger/statements" element={<FinancialStatementsPage />} />
              <Route path="/assets" element={<FixedAssetsPage />} />
              <Route path="/reconciliation" element={<BankReconciliationPage />} />
              <Route path="/invoices" element={<InvoicesPage />} />
              <Route path="/payroll" element={<PayrollPage />} />
              <Route path="/gst2b" element={<Gst2bPage />} />
              <Route path="/notices" element={<NoticesPage />} />
              <Route path="/inventory" element={<InventoryPage />} />
              <Route path="/loans" element={<LoansPage />} />
              <Route path="/recurring" element={<RecurringPage />} />
              <Route path="/smart-import" element={<SmartImportPage />} />
              <Route path="/exchange-rates" element={<ExchangeRatesPage />} />
              <Route path="/knowledge" element={<KnowledgeBasePage />} />
              <Route path="/assistant" element={<AssistantPage />} />
              <Route path="/agents" element={<AgentsPage />} />
              <Route path="/settings" element={<ProfilePage />} />
            </Route>
          </Route>

          <Route path="*" element={<Navigate to="/login" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}

export default App
