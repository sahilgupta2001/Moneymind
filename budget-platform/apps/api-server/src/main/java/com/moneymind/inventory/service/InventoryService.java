package com.moneymind.inventory.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.inventory.dto.InventorySummaryResponse;
import com.moneymind.inventory.dto.StockItemRequest;
import com.moneymind.inventory.dto.StockItemResponse;
import com.moneymind.inventory.dto.StockMovementRequest;
import com.moneymind.inventory.entity.StockItem;
import com.moneymind.inventory.repository.StockItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final StockItemRepository repository;

    @Transactional(readOnly = true)
    public InventorySummaryResponse summary(Long userId) {
        List<StockItemResponse> items = repository.findByUserIdOrderByNameAsc(userId).stream()
                .map(StockItemResponse::from)
                .toList();
        BigDecimal total = items.stream().map(StockItemResponse::value).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new InventorySummaryResponse(items, items.size(), total);
    }

    @Transactional
    public StockItemResponse create(Long userId, StockItemRequest request) {
        StockItem item = StockItem.builder()
                .userId(userId)
                .name(request.name())
                .sku(request.sku())
                .unit(request.unit() != null && !request.unit().isBlank() ? request.unit() : "PCS")
                .quantity(nz(request.quantity()))
                .unitCost(nz(request.unitCost()))
                .build();
        return StockItemResponse.from(repository.save(item));
    }

    /** Apply a stock movement; IN updates the weighted-average cost, OUT reduces quantity. */
    @Transactional
    public StockItemResponse move(Long userId, Long id, StockMovementRequest request) {
        StockItem item = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Stock item", id));
        BigDecimal qty = request.quantity();

        if (request.type() == StockMovementRequest.MovementType.IN) {
            BigDecimal inCost = nz(request.unitCost());
            BigDecimal oldValue = item.getQuantity().multiply(item.getUnitCost());
            BigDecimal addValue = qty.multiply(inCost);
            BigDecimal newQty = item.getQuantity().add(qty);
            BigDecimal newCost = newQty.signum() == 0 ? inCost
                    : oldValue.add(addValue).divide(newQty, 2, RoundingMode.HALF_UP);
            item.setQuantity(newQty);
            item.setUnitCost(newCost);
        } else {
            if (qty.compareTo(item.getQuantity()) > 0) {
                throw new BusinessException("Not enough stock: only " + item.getQuantity().stripTrailingZeros().toPlainString()
                        + " available", HttpStatus.BAD_REQUEST);
            }
            item.setQuantity(item.getQuantity().subtract(qty)); // weighted-avg cost unchanged on issue
        }
        return StockItemResponse.from(repository.save(item));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        StockItem item = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Stock item", id));
        repository.delete(item);
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
