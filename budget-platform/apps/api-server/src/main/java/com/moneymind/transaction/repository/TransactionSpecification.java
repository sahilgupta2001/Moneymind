package com.moneymind.transaction.repository;

import com.moneymind.transaction.entity.Transaction;
import com.moneymind.transaction.entity.TransactionType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class TransactionSpecification {

    private TransactionSpecification() {}

    public static Specification<Transaction> filter(
            Long userId,
            Long walletId,
            Long categoryId,
            TransactionType type,
            LocalDate from,
            LocalDate to) {

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("userId"), userId));

            if (walletId != null) {
                predicates.add(cb.or(
                        cb.equal(root.get("walletId"), walletId),
                        cb.equal(root.get("toWalletId"), walletId)
                ));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("categoryId"), categoryId));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("occurredOn"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("occurredOn"), to));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
