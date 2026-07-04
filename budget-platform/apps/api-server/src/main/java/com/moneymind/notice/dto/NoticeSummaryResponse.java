package com.moneymind.notice.dto;

import java.util.List;

public record NoticeSummaryResponse(
        List<NoticeResponse> notices,
        int openCount,
        int overdueCount
) {}
