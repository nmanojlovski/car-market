package com.manojlovski.carmarket.service;

import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.model.CarPhoto;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CarPhotoService {

    void addPhotos(String carId, List<MultipartFile> files);

    void deletePhoto(String carId, String photoId);

    // Removes some of a car's photos and adds new ones, leaving it with at least one. The caller has
    // already checked that the car belongs to the logged-in user.
    void changePhotos(Car car, List<String> removePhotoIds, List<MultipartFile> newPhotos);

    CarPhoto getPhoto(String photoId);
}
