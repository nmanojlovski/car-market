package com.manojlovski.carmarket.dto.request;

import lombok.Getter;
import lombok.Setter;

// What an admin sets on a listing with PUT /api/admin/cars/{id}/promotion. Either may be left out to keep it.
@Getter
@Setter
public class CarPromotionRequest {

    // The card is orange
    private Boolean highlighted;

    // A priority listing: on the home page and in the first of every ten places in searches, marked on its card
    private Boolean sponsored;
}
