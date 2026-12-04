package com.manojlovski.carmarket.service;

import com.manojlovski.carmarket.dto.request.CarRequest;
import com.manojlovski.carmarket.dto.request.CarSearchRequest;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.PageResponse;
import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.repository.CarSearchRepository;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CarService {

    // One page of the cars matching the filters, as the public sees them
    PageResponse<CarResponse> search(CarSearchRequest search);

    // The same search for a particular audience, such as the admin list (see CarSearchRepository.Options)
    PageResponse<CarResponse> search(CarSearchRequest search, CarSearchRepository.Options options);

    // A new listing with its photos, at least one
    CarResponse createCar(CarRequest carRequest, List<MultipartFile> photos);

    CarResponse findById(String id);

    // Changes the car's details; the photos stay as they are
    CarResponse updateCar(String id, CarRequest carRequest);

    // Changes the car's details and photos together
    CarResponse updateCar(String id, CarRequest carRequest, List<String> removePhotoIds, List<MultipartFile> newPhotos);

    void deleteById(String id);

    // Removes a car and its photos without asking who wants it gone: callers check that first.
    // Shared by the seller's own delete and the admin's, so both remove exactly the same things.
    void delete(Car car);

    // The cars as the API shows them (with their photos), for lists made elsewhere, such as saved cars
    List<CarResponse> toResponses(List<Car> cars);

}
