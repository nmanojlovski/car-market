package com.manojlovski.carmarket.dto.response;

import com.manojlovski.carmarket.model.enums.ReportReason;
import com.manojlovski.carmarket.model.enums.ReportStatus;
import com.manojlovski.carmarket.model.enums.Role;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

// One report in the admin list: who reported whom, about which listing, why, and what became of it.
// The reporter's fields are empty once they delete their account; carId is empty for a report about the seller,
// or once the car is deleted (carTitle still says which car it was).
@Getter
@Setter
public class AdminReportResponse {

    private String id;

    private ReportReason reason;

    private String description;

    private ReportStatus status;

    private Instant createdAt;

    private String reporterAccountId;

    private String reporterUsername;

    private String reporterEmail;

    private String reportedAccountId;

    private String reportedUsername;

    private String reportedEmail;

    private Role reportedRole;

    private boolean reportedBlocked;

    private String reportedCustomerId;

    private String reportedSellerName;

    private String carId;

    private String carTitle;

    // The car's photos, so an admin can remove an inappropriate one straight from the report
    private List<CarPhotoResponse> carPhotos;

    // The same photos' ids, in the same order
    private List<String> carPhotoIds;

    private String handledByUsername;

    private Instant handledAt;
}
