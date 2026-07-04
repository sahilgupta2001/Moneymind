package com.moneymind.asset.repository;

import com.moneymind.asset.entity.FixedAsset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FixedAssetRepository extends JpaRepository<FixedAsset, Long> {
    List<FixedAsset> findByUserIdOrderByPurchaseDateDescIdDesc(Long userId);
    Optional<FixedAsset> findByIdAndUserId(Long id, Long userId);
}
