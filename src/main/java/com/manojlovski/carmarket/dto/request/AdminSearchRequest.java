package com.manojlovski.carmarket.dto.request;

import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

// Search text and paging for the admin lists, given as query parameters, e.g. /api/admin/accounts?q=marko&page=1
@Getter
@Setter
public class AdminSearchRequest {

    // Text to find; what it is matched against depends on the list (see AdminController)
    private String q;

    // Which page, counting from 0
    @Min(0)
    private int page = 0;

    // Rows per page: 20 unless asked, never more than 50 (the same limits as the car search)
    @Min(1)
    private int size = CarSearchRequest.DEFAULT_PAGE_SIZE;

    public int pageSize() {
        return Math.min(size, CarSearchRequest.MAX_PAGE_SIZE);
    }
}
