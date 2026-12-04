package com.manojlovski.carmarket.controller;

import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.model.CarPhoto;
import com.manojlovski.carmarket.service.CarPhotoService;
import com.manojlovski.carmarket.service.CarService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.List;

@RequiredArgsConstructor
@RestController
public class CarPhotoController {

    private final CarPhotoService carPhotoService;
    private final CarService carService;

    // Upload one or more photos as multipart form data, each in a part named "files". Returns the car.
    @PostMapping(path = "/api/cars/{carId}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CarResponse addPhotos(@PathVariable String carId, @RequestParam("files") List<MultipartFile> files) {
        carPhotoService.addPhotos(carId, files);
        return carService.findById(carId);
    }

    @DeleteMapping("/api/cars/{carId}/photos/{photoId}")
    public CarResponse deletePhoto(@PathVariable String carId, @PathVariable String photoId) {
        carPhotoService.deletePhoto(carId, photoId);
        return carService.findById(carId);
    }

    // The small version of a photo, for the car lists (see CarPhotoService.getThumbnail). Public and cached like
    // the photo itself.
    @GetMapping("/api/photos/{photoId}/thumbnail")
    public ResponseEntity<byte[]> getThumbnail(@PathVariable String photoId) {
        CarPhotoService.PhotoFile photo = carPhotoService.getThumbnail(photoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .body(photo.data());
    }

    // Public, so visitors who aren't logged in see the photos too. A photo never changes (a new upload gets
    // a new id), so browsers may keep it cached for good.
    @GetMapping("/api/photos/{photoId}")
    public ResponseEntity<byte[]> getPhoto(@PathVariable String photoId) {
        CarPhoto photo = carPhotoService.getPhoto(photoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .body(photo.getData());
    }
}
