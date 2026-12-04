package com.manojlovski.carmarket.service;

import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.PageResponse;

import java.util.List;

// The cars the logged-in user has saved to look at later
public interface FavoriteService {

    // One page (counted from 0) of the saved cars, the newest saved first
    PageResponse<CarResponse> list(int page);

    // The ids of every saved car, so the car lists can show which ones have a filled heart
    List<String> ids();

    // Saves a car; nothing happens if it is saved already. 404 for a car that doesn't exist or isn't visible.
    void add(String carId);

    // Takes a car off the list; nothing happens if it wasn't on it
    void remove(String carId);
}
