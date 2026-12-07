package com.manojlovski.carmarket.service;

import com.manojlovski.carmarket.dto.request.SellerPromotionRequest;
import com.manojlovski.carmarket.dto.response.CarResponse;

public interface PromotionService {

    // Turns on the chosen services for the seller's own listing, for 30 days each (from when the current ones end,
    // when they are on already). Free for now: paying comes here later.
    CarResponse promote(String carId, SellerPromotionRequest request);
}
