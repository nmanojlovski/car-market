package com.manojlovski.carmarket.service;

import com.manojlovski.carmarket.dto.request.AdminSearchRequest;
import com.manojlovski.carmarket.dto.response.AdminAccountResponse;
import com.manojlovski.carmarket.dto.response.AdminStatsResponse;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.PageResponse;

// What only admins can do. Only reachable under /api/admin/**, which SecurityConfig limits to ROLE_ADMIN.
public interface AdminService {

    PageResponse<AdminAccountResponse> listAccounts(AdminSearchRequest search);

    AdminAccountResponse blockAccount(String id);

    AdminAccountResponse unblockAccount(String id);

    PageResponse<CarResponse> listCars(AdminSearchRequest search);

    void deleteCar(String id);

    AdminStatsResponse getStats();
}
