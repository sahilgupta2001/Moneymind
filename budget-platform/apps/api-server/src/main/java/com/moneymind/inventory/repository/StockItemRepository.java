package com.moneymind.inventory.repository;

import com.moneymind.inventory.entity.StockItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StockItemRepository extends JpaRepository<StockItem, Long> {
    List<StockItem> findByUserIdOrderByNameAsc(Long userId);
    Optional<StockItem> findByIdAndUserId(Long id, Long userId);
}
