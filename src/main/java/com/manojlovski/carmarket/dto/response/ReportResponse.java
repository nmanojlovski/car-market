package com.manojlovski.carmarket.dto.response;

import com.manojlovski.carmarket.model.enums.ReportStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

// What the reporter gets back: the report is in, and waiting for an admin
@Getter
@AllArgsConstructor
public class ReportResponse {

    private String id;

    private ReportStatus status;

    private Instant createdAt;
}
