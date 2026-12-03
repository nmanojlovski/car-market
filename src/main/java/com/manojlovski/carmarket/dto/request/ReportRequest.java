package com.manojlovski.carmarket.dto.request;

import com.manojlovski.carmarket.model.enums.ReportReason;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

// Reporting a listing (carId) or a seller (sellerId, the seller's customer id): exactly one of the two
@Getter
@Setter
public class ReportRequest {

    private String carId;

    private String sellerId;

    @NotNull
    private ReportReason reason;

    // What is wrong, in the reporter's words. Optional, except for OTHER.
    @Size(max = 1000)
    private String description;
}
