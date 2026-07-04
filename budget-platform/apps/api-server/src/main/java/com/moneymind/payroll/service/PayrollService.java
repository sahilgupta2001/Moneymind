package com.moneymind.payroll.service;

import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.payroll.dto.EmployeeRequest;
import com.moneymind.payroll.dto.PayrollRegisterResponse;
import com.moneymind.payroll.dto.PayslipResponse;
import com.moneymind.payroll.entity.Employee;
import com.moneymind.payroll.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Monthly payroll with Indian statutory deductions (simplified):
 * PF 12% of basic capped at ₹15,000 wage; ESI 0.75% employee / 3.25% employer when gross ≤ ₹21,000;
 * professional tax ₹200 flat; TDS taken from the employee's manual monthly figure.
 */
@Service
@RequiredArgsConstructor
public class PayrollService {

    private static final BigDecimal PF_RATE = new BigDecimal("0.12");
    private static final BigDecimal PF_WAGE_CEILING = new BigDecimal("15000");
    private static final BigDecimal ESI_EMP_RATE = new BigDecimal("0.0075");
    private static final BigDecimal ESI_EMPLOYER_RATE = new BigDecimal("0.0325");
    private static final BigDecimal ESI_WAGE_LIMIT = new BigDecimal("21000");
    private static final BigDecimal PROFESSIONAL_TAX = new BigDecimal("200.00");

    private final EmployeeRepository repository;

    @Transactional(readOnly = true)
    public PayrollRegisterResponse register(Long userId) {
        List<PayslipResponse> payslips = repository.findByUserIdOrderByNameAsc(userId).stream()
                .filter(Employee::isActive)
                .map(this::payslip)
                .toList();
        BigDecimal gross = sum(payslips, PayslipResponse::gross);
        BigDecimal ded = sum(payslips, PayslipResponse::totalDeductions);
        BigDecimal net = sum(payslips, PayslipResponse::netPay);
        BigDecimal ctc = sum(payslips, PayslipResponse::ctc);
        return new PayrollRegisterResponse(payslips, gross, ded, net, ctc);
    }

    @Transactional
    public PayslipResponse create(Long userId, EmployeeRequest request) {
        Employee e = Employee.builder()
                .userId(userId)
                .name(request.name())
                .basicSalary(nz(request.basicSalary()))
                .hra(nz(request.hra()))
                .allowances(nz(request.allowances()))
                .monthlyTds(nz(request.monthlyTds()))
                .build();
        return payslip(repository.save(e));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Employee e = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", id));
        repository.delete(e);
    }

    private PayslipResponse payslip(Employee e) {
        BigDecimal gross = e.getBasicSalary().add(e.getHra()).add(e.getAllowances());
        BigDecimal pfBase = e.getBasicSalary().min(PF_WAGE_CEILING);
        BigDecimal pf = round(pfBase.multiply(PF_RATE));
        BigDecimal employerPf = pf;

        boolean esiApplies = gross.compareTo(ESI_WAGE_LIMIT) <= 0;
        BigDecimal esi = esiApplies ? round(gross.multiply(ESI_EMP_RATE)) : BigDecimal.ZERO;
        BigDecimal employerEsi = esiApplies ? round(gross.multiply(ESI_EMPLOYER_RATE)) : BigDecimal.ZERO;

        BigDecimal pt = gross.signum() > 0 ? PROFESSIONAL_TAX : BigDecimal.ZERO;
        BigDecimal tds = e.getMonthlyTds();

        BigDecimal totalDeductions = pf.add(esi).add(pt).add(tds);
        BigDecimal net = gross.subtract(totalDeductions);
        BigDecimal ctc = gross.add(employerPf).add(employerEsi);

        return new PayslipResponse(e.getId(), e.getName(), e.getBasicSalary(), e.getHra(), e.getAllowances(),
                gross, pf, esi, pt, tds, totalDeductions, net, employerPf, employerEsi, ctc);
    }

    private static BigDecimal round(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private static BigDecimal sum(List<PayslipResponse> list, java.util.function.Function<PayslipResponse, BigDecimal> f) {
        return list.stream().map(f).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
