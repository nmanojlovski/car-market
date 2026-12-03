package com.manojlovski.carmarket.service;

import com.manojlovski.carmarket.dto.request.ReportRequest;
import com.manojlovski.carmarket.dto.response.ReportResponse;

// Users reporting another user or a listing. Admins handle the reports in AdminService.
public interface ReportService {

    ReportResponse createReport(ReportRequest reportRequest);
}
