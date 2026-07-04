package com.moneymind.notice.service;

import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.notice.dto.NoticeRequest;
import com.moneymind.notice.dto.NoticeResponse;
import com.moneymind.notice.dto.NoticeSummaryResponse;
import com.moneymind.notice.entity.Notice;
import com.moneymind.notice.entity.NoticeStatus;
import com.moneymind.notice.repository.NoticeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NoticeService {

    private final NoticeRepository repository;

    @Transactional(readOnly = true)
    public NoticeSummaryResponse summary(Long userId) {
        LocalDate today = LocalDate.now();
        List<NoticeResponse> notices = repository.findByUserIdOrderByDueDateAscIdDesc(userId).stream()
                .map(n -> NoticeResponse.from(n, today))
                .toList();
        int open = (int) notices.stream().filter(n -> n.status() != NoticeStatus.CLOSED).count();
        int overdue = (int) notices.stream().filter(NoticeResponse::overdue).count();
        return new NoticeSummaryResponse(notices, open, overdue);
    }

    @Transactional
    public NoticeResponse create(Long userId, NoticeRequest request) {
        Notice n = Notice.builder()
                .userId(userId)
                .title(request.title())
                .category(request.category())
                .referenceNumber(request.referenceNumber())
                .authority(request.authority())
                .receivedDate(request.receivedDate())
                .dueDate(request.dueDate())
                .amount(request.amount())
                .notes(request.notes())
                .status(NoticeStatus.OPEN)
                .build();
        return NoticeResponse.from(repository.save(n), LocalDate.now());
    }

    @Transactional
    public NoticeResponse setStatus(Long userId, Long id, NoticeStatus status) {
        Notice n = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notice", id));
        n.setStatus(status);
        return NoticeResponse.from(repository.save(n), LocalDate.now());
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Notice n = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notice", id));
        repository.delete(n);
    }
}
