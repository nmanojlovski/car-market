package com.manojlovski.carmarket.service;

import com.manojlovski.carmarket.dto.request.CarRequest;
import com.manojlovski.carmarket.dto.request.CarSearchRequest;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.PageResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CarService {

    // One page of the cars matching the filters
    PageResponse<CarResponse> search(CarSearchRequest search);

    // A new listing with its photos, at least one
    CarResponse createCar(CarRequest carRequest, List<MultipartFile> photos);

    CarResponse findById(String id);

    // Changes the car's details; the photos stay as they are
    CarResponse updateCar(String id, CarRequest carRequest);

    // Changes the car's details and photos together
    CarResponse updateCar(String id, CarRequest carRequest, List<String> removePhotoIds, List<MultipartFile> newPhotos);

    void deleteById(String id);

}
