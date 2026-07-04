import { get, post, del } from './client'

export interface Payslip {
  employeeId: number
  name: string
  basic: number
  hra: number
  allowances: number
  gross: number
  pf: number
  esi: number
  professionalTax: number
  tds: number
  totalDeductions: number
  netPay: number
  employerPf: number
  employerEsi: number
  ctc: number
}

export interface PayrollRegister {
  payslips: Payslip[]
  totalGross: number
  totalDeductions: number
  totalNet: number
  totalCtc: number
}

export interface EmployeePayload {
  name: string
  basicSalary: number
  hra: number
  allowances: number
  monthlyTds: number
}

export const payrollService = {
  register: () => get<PayrollRegister>('/payroll/register'),
  create: (payload: EmployeePayload) => post<Payslip>('/payroll/employees', payload),
  remove: (id: number) => del<void>(`/payroll/employees/${id}`),
}
