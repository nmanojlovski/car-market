package com.manojlovski.carmarket.controller;

import com.manojlovski.carmarket.dto.request.CarRequest;
import com.manojlovski.carmarket.dto.request.CarSearchRequest;
import com.manojlovski.carmarket.dto.request.SellerPromotionRequest;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.PageResponse;
import com.manojlovski.carmarket.service.CarService;
import com.manojlovski.carmarket.service.PromotionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;


@RequiredArgsConstructor
@RestController
@RequestMapping("/api/cars")
public class CarController {

    private final CarService carService;
    private final PromotionService promotionService;

    // One page of the cars matching the filters given as query parameters, 20 per page unless asked for
    // (see CarSearchRequest). A page past the end has no cars rather than being an error.
    @GetMapping
    public PageResponse<CarResponse> searchCars(@Valid CarSearchRequest search) {
        return carService.search(search);
    }

    @GetMapping("/{id}")
    public CarResponse getCar(@PathVariable String id) {
        return carService.findById(id);
    }

    @DeleteMapping("/{id}")
    public void deleteCar(@PathVariable String id) {
        carService.deleteById(id);
    }

    // Listing a car takes multipart form data: the car's details as JSON in a part named "car", and its photos
    // (at least one) in parts named "files". The car and its photos are saved together or not at all.
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CarResponse createCar(@RequestPart("car") @Valid CarRequest carRequest,
                                 @RequestPart(value = "files", required = false) List<MultipartFile> files) {
        return carService.createCar(carRequest, files);
    }

    // Changes only the car's details, sent as JSON; its photos stay as they are
    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public CarResponse updateCar(@PathVariable String id, @RequestBody @Valid CarRequest carRequest) {
        return carService.updateCar(id, carRequest);
    }

    // Changes the details and the photos together, as multipart form data: "car" as when listing,
    // "removePhotoIds" for each photo to remove, and "files" for new photos. The car keeps at least one photo.
    @PutMapping(path = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CarResponse updateCarAndPhotos(@PathVariable String id, @RequestPart("car") @Valid CarRequest carRequest,
                                          @RequestParam(value = "removePhotoIds", required = false) List<String> removePhotoIds,
                                          @RequestPart(value = "files", required = false) List<MultipartFile> files) {
        return carService.updateCar(id, carRequest, removePhotoIds, files);
    }

    // The seller turns on the orange card and/or the sponsored placing for 30 days (see the README's "Promoting a
    // listing"). Free for now. Returns the car.
    @PostMapping(path = "/{id}/promotions", consumes = MediaType.APPLICATION_JSON_VALUE)
    public CarResponse promoteCar(@PathVariable String id, @RequestBody SellerPromotionRequest request) {
        return promotionService.promote(id, request);
    }
}
