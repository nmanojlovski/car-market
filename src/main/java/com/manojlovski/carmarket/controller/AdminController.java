package com.manojlovski.carmarket.controller;

import com.manojlovski.carmarket.dto.request.AdminSearchRequest;
import com.manojlovski.carmarket.dto.response.AdminAccountResponse;
import com.manojlovski.carmarket.dto.response.AdminStatsResponse;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.PageResponse;
import com.manojlovski.carmarket.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

// Admins only: SecurityConfig limits /api/admin/** to ROLE_ADMIN (401 when not logged in, 403 for others).
// The lists take q, page (from 0) and size (20 unless asked, at most 50), and answer one page at a time.
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    // Every account, newest first. q matches the username, email or seller name.
    @GetMapping("/accounts")
    public PageResponse<AdminAccountResponse> listAccounts(@Valid AdminSearchRequest search) {
        return adminService.listAccounts(search);
    }

    // The account can't log in any more, and its cars and seller page are hidden. Not for admin accounts.
    @PutMapping("/accounts/{id}/block")
    public AdminAccountResponse blockAccount(@PathVariable String id) {
        return adminService.blockAccount(id);
    }

    @PutMapping("/accounts/{id}/unblock")
    public AdminAccountResponse unblockAccount(@PathVariable String id) {
        return adminService.unblockAccount(id);
    }

    // Every listing, blocked sellers' ones too, newest first. q matches the brand, model, description or seller name.
    @GetMapping("/cars")
    public PageResponse<CarResponse> listCars(@Valid AdminSearchRequest search) {
        return adminService.listCars(search);
    }

    // Removes anyone's listing with its photos
    @DeleteMapping("/cars/{id}")
    public void deleteCar(@PathVariable String id) {
        adminService.deleteCar(id);
    }

    @GetMapping("/stats")
    public AdminStatsResponse getStats() {
        return adminService.getStats();
    }
}
