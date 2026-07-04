package com.moneymind.notice.repository;

import com.moneymind.notice.entity.Notice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NoticeRepository extends JpaRepository<Notice, Long> {
    List<Notice> findByUserIdOrderByDueDateAscIdDesc(Long userId);
    Optional<Notice> findByIdAndUserId(Long id, Long userId);
}
