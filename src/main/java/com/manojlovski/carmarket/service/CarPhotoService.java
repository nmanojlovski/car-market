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

    // Removes one photo of the car without checking who asks, and even if it is the car's last one: for an admin
    // taking down an inappropriate photo. AdminServiceImpl is the caller, behind the admin-only /api/admin/**.
    void removePhoto(Car car, String photoId);

    CarPhoto getPhoto(String photoId);
}
