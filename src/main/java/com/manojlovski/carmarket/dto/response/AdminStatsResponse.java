package com.manojlovski.carmarket.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

// The numbers at the top of the admin page. Listings counts every car, blocked sellers' ones included;
// openReports is what still waits for an admin, also shown next to the Admin link.
@Getter
@AllArgsConstructor
public class AdminStatsResponse {

    private long accounts;

    private long sellers;

    private long listings;

    private long blockedAccounts;

    private long openReports;
}
