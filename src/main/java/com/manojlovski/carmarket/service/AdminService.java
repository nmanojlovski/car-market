package com.manojlovski.carmarket.service;

import com.manojlovski.carmarket.dto.request.AdminSearchRequest;
import com.manojlovski.carmarket.dto.request.CarPromotionRequest;
import com.manojlovski.carmarket.dto.response.AdminAccountResponse;
import com.manojlovski.carmarket.dto.response.AdminReportResponse;
import com.manojlovski.carmarket.dto.response.AdminStatsResponse;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.PageResponse;

// What only admins can do. Only reachable under /api/admin/**, which SecurityConfig limits to ROLE_ADMIN.
public interface AdminService {

    PageResponse<AdminAccountResponse> listAccounts(AdminSearchRequest search);

    AdminAccountResponse blockAccount(String id);

    AdminAccountResponse unblockAccount(String id);

    PageResponse<CarResponse> listCars(AdminSearchRequest search);

    CarResponse promoteCar(String id, CarPromotionRequest request);

    void deleteCar(String id);

    // Removes one photo of anyone's listing, even its last one
    void deleteCarPhoto(String carId, String photoId);

    // Reports, newest first, with a given status (OPEN, RESOLVED or DISMISSED) or ALL of them
    PageResponse<AdminReportResponse> listReports(String status, AdminSearchRequest search);

    AdminReportResponse resolveReport(String id);

    AdminReportResponse dismissReport(String id);

    AdminStatsResponse getStats();
}
