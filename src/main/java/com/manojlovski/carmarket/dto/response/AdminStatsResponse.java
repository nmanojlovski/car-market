package com.manojlovski.carmarket.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

// The numbers at the top of the admin page. Listings counts every car, blocked sellers' ones included.
@Getter
@AllArgsConstructor
public class AdminStatsResponse {

    private long accounts;

    private long sellers;

    private long listings;

    private long blockedAccounts;
}
