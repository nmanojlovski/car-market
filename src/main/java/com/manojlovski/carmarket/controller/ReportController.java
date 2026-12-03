package com.manojlovski.carmarket.controller;

import com.manojlovski.carmarket.dto.request.ReportRequest;
import com.manojlovski.carmarket.dto.response.ReportResponse;
import com.manojlovski.carmarket.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// Logged-in users report a listing or a seller to the admins, who see the reports at /api/admin/reports
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReportResponse createReport(@RequestBody @Valid ReportRequest reportRequest) {
        return reportService.createReport(reportRequest);
    }
}
