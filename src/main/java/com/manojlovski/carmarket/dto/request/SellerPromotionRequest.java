package com.manojlovski.carmarket.dto.request;

import lombok.Getter;
import lombok.Setter;

// What a seller turns on for their own listing with POST /api/cars/{id}/promotions, for 30 days each.
// At least one of the two.
@Getter
@Setter
public class SellerPromotionRequest {

    // The card is orange
    private boolean highlighted;

    // A priority listing: on the home page and in the first of every ten places in searches, marked on its card
    private boolean sponsored;
}
