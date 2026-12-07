package com.manojlovski.carmarket.service;

import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.model.Customer;
import com.manojlovski.carmarket.model.CarPhoto;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;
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

    // The files of these cars' photos, deleted once the transaction deleting the cars has committed (the
    // database deletes the rows itself, ON DELETE CASCADE)
    void deleteFilesOfCars(Collection<String> carIds);

    // The same for a seller profile being deleted: the photos of all its cars, and its logo
    void deleteFilesOfSeller(Customer customer);
}
