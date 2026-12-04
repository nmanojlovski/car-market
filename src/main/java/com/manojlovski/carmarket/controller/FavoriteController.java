package com.manojlovski.carmarket.controller;

import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.PageResponse;
import com.manojlovski.carmarket.service.FavoriteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// The logged-in user's saved cars. Everything here needs a login (see SecurityPatterns): nobody can see
// anyone else's list.
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

    private final FavoriteService favoriteService;

    // One page of saved cars, 20 per page, the newest saved first
    @GetMapping
    public PageResponse<CarResponse> list(@RequestParam(defaultValue = "0") int page) {
        return favoriteService.list(page);
    }

    @GetMapping("/ids")
    public List<String> ids() {
        return favoriteService.ids();
    }

    // Saving a car that is saved already is fine, so a double click or a retry does no harm
    @PutMapping("/{carId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void add(@PathVariable String carId) {
        favoriteService.add(carId);
    }

    @DeleteMapping("/{carId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable String carId) {
        favoriteService.remove(carId);
    }
}
