package com.manojlovski.carmarket.dto.request;

import lombok.Getter;
import lombok.Setter;

// What an admin sets on a listing with PUT /api/admin/cars/{id}/promotion. Either may be left out to keep it.
@Getter
@Setter
public class CarPromotionRequest {

    // The card is orange
    private Boolean highlighted;

    // Moved up in the search and marked as sponsored on its card
    private Boolean sponsored;
}
