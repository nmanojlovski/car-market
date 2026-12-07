package com.manojlovski.carmarket.controller;

import com.manojlovski.carmarket.dto.response.CarPhotoResponse;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.images.ImageFiles;
import com.manojlovski.carmarket.service.CarPhotoService;
import com.manojlovski.carmarket.service.CarService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.time.Duration;
import java.util.List;

@RequiredArgsConstructor
@RestController
public class CarPhotoController {

    private final CarPhotoService carPhotoService;
    private final CarService carService;
    private final ImageFiles imageFiles;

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

    // Photos are loaded from where they are kept (CarResponse.photos), not from here. These two addresses were
    // used before that and are kept for links already shared or indexed: they send the browser on. A photo's file
    // never changes, so the redirect may be cached for good.
    @GetMapping("/api/photos/{photoId}")
    public ResponseEntity<Void> getPhoto(@PathVariable String photoId) {
        return movedTo(CarPhotoResponse.of(carPhotoService.getPhoto(photoId), imageFiles).url());
    }

    @GetMapping("/api/photos/{photoId}/thumbnail")
    public ResponseEntity<Void> getThumbnail(@PathVariable String photoId) {
        return movedTo(CarPhotoResponse.of(carPhotoService.getPhoto(photoId), imageFiles).thumbnailUrl());
    }

    private static ResponseEntity<Void> movedTo(String url) {
        return ResponseEntity.status(HttpStatus.MOVED_PERMANENTLY)
                .location(URI.create(url))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic())
                .build();
    }
}
