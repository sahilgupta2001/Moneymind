package com.moneymind.asset.service;

import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.asset.dto.FixedAssetRequest;
import com.moneymind.asset.dto.FixedAssetResponse;
import com.moneymind.asset.entity.FixedAsset;
import com.moneymind.asset.repository.FixedAssetRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FixedAssetService {

    private final FixedAssetRepository repository;

    @Transactional(readOnly = true)
    public List<FixedAssetResponse> list(Long userId) {
        LocalDate today = LocalDate.now();
        return repository.findByUserIdOrderByPurchaseDateDescIdDesc(userId).stream()
                .map(a -> toResponse(a, today))
                .toList();
    }

    @Transactional
    public FixedAssetResponse create(Long userId, FixedAssetRequest request) {
        FixedAsset asset = FixedAsset.builder()
                .userId(userId)
                .name(request.name())
                .cost(request.cost())
                .purchaseDate(request.purchaseDate())
                .usefulLifeYears(request.usefulLifeYears())
                .salvageValue(request.salvageValue() != null ? request.salvageValue() : BigDecimal.ZERO)
                .build();
        return toResponse(repository.save(asset), LocalDate.now());
    }

    @Transactional
    public void delete(Long userId, Long id) {
        FixedAsset asset = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Fixed asset", id));
        repository.delete(asset);
    }

    /** Straight-line depreciation: annual = (cost − salvage) / life; accumulated prorated by elapsed time, capped. */
    private FixedAssetResponse toResponse(FixedAsset a, LocalDate asOf) {
        BigDecimal depreciableBase = a.getCost().subtract(a.getSalvageValue()).max(BigDecimal.ZERO);
        BigDecimal annual = a.getUsefulLifeYears() > 0
                ? depreciableBase.divide(BigDecimal.valueOf(a.getUsefulLifeYears()), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        double yearsElapsed = 0;
        if (!asOf.isBefore(a.getPurchaseDate())) {
            yearsElapsed = ChronoUnit.DAYS.between(a.getPurchaseDate(), asOf) / 365.25;
        }
        double cappedYears = Math.min(yearsElapsed, a.getUsefulLifeYears());
        BigDecimal accumulated = annual.multiply(BigDecimal.valueOf(cappedYears)).setScale(2, RoundingMode.HALF_UP);
        if (accumulated.compareTo(depreciableBase) > 0) {
            accumulated = depreciableBase;
        }
        BigDecimal bookValue = a.getCost().subtract(accumulated);

        return new FixedAssetResponse(
                a.getId(), a.getName(), a.getCost(), a.getPurchaseDate(), a.getUsefulLifeYears(),
                a.getSalvageValue(), annual, accumulated, bookValue);
    }
}
