package com.manojlovski.carmarket.service.impl;

import com.manojlovski.carmarket.config.exception.ConflictException;
import com.manojlovski.carmarket.config.exception.ForbiddenException;
import com.manojlovski.carmarket.config.exception.NotFoundException;
import com.manojlovski.carmarket.config.security.context.SecurityContext;
import com.manojlovski.carmarket.images.ImageFiles;
import com.manojlovski.carmarket.images.PhotoChecks;
import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.model.CarPhoto;
import com.manojlovski.carmarket.model.Customer;
import com.manojlovski.carmarket.repository.CarPhotoRepository;
import com.manojlovski.carmarket.repository.CarRepository;
import com.manojlovski.carmarket.service.CarPhotoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class CarPhotoServiceImpl implements CarPhotoService {

    public static final int MIN_PHOTOS_PER_CAR = 1;
    public static final int MAX_PHOTOS_PER_CAR = 10;
    public static final String NEEDS_A_PHOTO = "A car needs at least one photo";
    public static final int MAX_PHOTO_MEGABYTES = 5;

    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    private final CarRepository carRepository;
    private final CarPhotoRepository carPhotoRepository;
    private final SecurityContext securityContext;
    private final ImageFiles imageFiles;
    private final PhotoChecks photoChecks;

    // Adds the photos after the car's existing ones. If any file is rejected, none of them are saved.
    @Override
    @Transactional
    public void addPhotos(String carId, List<MultipartFile> files) {
        Car car = findOwnCar(carId);
        if (files == null || files.stream().allMatch(MultipartFile::isEmpty)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose at least one photo");
        }
        changePhotos(car, List.of(), files);
    }

    // Refused for a car's last photo: every listing needs at least one
    @Override
    @Transactional
    public void deletePhoto(String carId, String photoId) {
        changePhotos(findOwnCar(carId), List.of(photoId), List.of());
    }

    // All in one transaction: if any file is rejected, or the car would end up with no photos or too many,
    // nothing changes.
    @Override
    @Transactional
    public void changePhotos(Car car, List<String> removePhotoIds, List<MultipartFile> newPhotos) {
        List<String> removed = removePhotoIds == null ? List.of() : removePhotoIds.stream().distinct().toList();
        if (!removed.isEmpty()) {
            List<String> ofThisCar = carPhotoRepository.findIdsOfCar(car.getId(), removed);
            removed.stream().filter(photoId -> !ofThisCar.contains(photoId)).findFirst().ifPresent(photoId -> {
                throw new NotFoundException("Photo with the id: " + photoId + " not found");
            });
        }
        // An empty file part (a form's file field left empty) is no photo
        List<MultipartFile> added = newPhotos == null ? List.of()
                : newPhotos.stream().filter(file -> !file.isEmpty()).toList();

        long photoCount = carPhotoRepository.countByCarId(car.getId()) - removed.size() + added.size();
        if (photoCount < MIN_PHOTOS_PER_CAR) {
            throw new ConflictException(NEEDS_A_PHOTO);
        }
        if (photoCount > MAX_PHOTOS_PER_CAR) {
            throw new ConflictException("A car can have at most " + MAX_PHOTOS_PER_CAR + " photos");
        }

        // Every new file is read and checked before anything is stored
        List<NewPhoto> photos = new ArrayList<>();
        for (MultipartFile file : added) {
            byte[] data = readBytes(file);
            if (data.length > MAX_PHOTO_MEGABYTES * 1024 * 1024) {
                throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
                        "Each photo can be at most " + MAX_PHOTO_MEGABYTES + " MB");
            }
            String contentType = detectImageType(data);
            if (contentType == null) {
                throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Only JPEG, PNG or WebP images are allowed");
            }
            photos.add(new NewPhoto(data, contentType, PhotoThumbnails.create(data)));
        }
        List<String> findings = photoChecks.checkPhotos(car, photos.stream().map(NewPhoto::picture).toList());

        int sortOrder = carPhotoRepository.findLastSortOrder(car.getId());
        if (!removed.isEmpty()) {
            deleteFilesOf(carPhotoRepository.findRefsByIds(removed));
            carPhotoRepository.deleteAllByIdInBatch(removed);
        }
        for (NewPhoto newPhoto : photos) {
            CarPhoto photo = new CarPhoto();
            photo.setCar(car);
            photo.setContentType(newPhoto.contentType());
            photo.setSortOrder(++sortOrder);
            storeFiles(photo, newPhoto);
            carPhotoRepository.save(photo);
        }
        photoChecks.reportCar(car, findings);
    }

    // An uploaded photo, read and checked, with its thumbnail (empty when the photo is small enough already)
    private record NewPhoto(byte[] data, String contentType, byte[] thumbnail) {
        PhotoChecks.Picture picture() {
            return thumbnail.length > 0 ? new PhotoChecks.Picture(thumbnail, "image/jpeg")
                    : new PhotoChecks.Picture(data, contentType);
        }
    }

    // The car then shows its drawing until the seller adds a photo, which the listing form asks for
    @Override
    @Transactional
    public void removePhoto(Car car, String photoId) {
        if (carPhotoRepository.findIdsOfCar(car.getId(), List.of(photoId)).isEmpty()) {
            throw new NotFoundException("Photo with the id: " + photoId + " not found");
        }
        deleteFilesOf(carPhotoRepository.findRefsByIds(List.of(photoId)));
        carPhotoRepository.deleteAllByIdInBatch(List.of(photoId));
    }

    @Override
    @Transactional(readOnly = true)
    public CarPhoto getPhoto(String photoId) {
        return carPhotoRepository.findById(photoId)
                .orElseThrow(() -> new NotFoundException("Photo with the id: " + photoId + " not found"));
    }

    @Override
    @Transactional
    public void deleteFilesOfCars(Collection<String> carIds) {
        if (!carIds.isEmpty()) {
            deleteFilesOf(carPhotoRepository.findRefsByCarIds(carIds));
        }
    }

    @Override
    @Transactional
    public void deleteFilesOfSeller(Customer customer) {
        deleteFilesOf(carPhotoRepository.findRefsByCustomerId(customer.getId()));
        imageFiles.deleteAfterCommit(Collections.singletonList(customer.getLogoKey()));
    }

    // The photo and its thumbnail (made now: browsers load it straight from the storage, so it can't be made
    // the first time it is asked for). Deleted again if the photo isn't saved after all.
    private void storeFiles(CarPhoto photo, NewPhoto newPhoto) {
        String carId = photo.getCar().getId();
        String name = UUID.randomUUID().toString();
        photo.setStorageKey(ImageFiles.photoKey(carId, name, photo.getContentType()));
        imageFiles.store(photo.getStorageKey(), newPhoto.data(), photo.getContentType());
        if (newPhoto.thumbnail().length > 0) {
            photo.setThumbnailKey(ImageFiles.thumbnailKey(carId, name));
            imageFiles.store(photo.getThumbnailKey(), newPhoto.thumbnail(), "image/jpeg");
        }
    }

    private void deleteFilesOf(Collection<CarPhotoRepository.PhotoRef> photos) {
        imageFiles.deleteAfterCommit(photos.stream()
                .flatMap(photo -> Stream.of(photo.getStorageKey(), photo.getThumbnailKey()))
                .toList());
    }

    private Car findOwnCar(String carId) {
        Car car = carRepository.findByIdForUpdate(carId)
                .orElseThrow(() -> new NotFoundException("Car with the id: " + carId + " not found"));
        if (!car.getCustomer().getId().equals(securityContext.getPrincipal().getCustomerId())) {
            throw new ForbiddenException("You can only change your own cars");
        }
        return car;
    }

    private static byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // The image type from the file's first bytes. The type the browser claims can't be trusted, and
    // checking the content also keeps anything that isn't an image from being served back to visitors.
    static String detectImageType(byte[] data) {
        if (data.length >= 3 && (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (data.length >= PNG_SIGNATURE.length && startsWith(data, PNG_SIGNATURE, 0)) {
            return "image/png";
        }
        if (data.length >= 12 && startsWith(data, "RIFF".getBytes(), 0) && startsWith(data, "WEBP".getBytes(), 8)) {
            return "image/webp";
        }
        return null;
    }

    private static boolean startsWith(byte[] data, byte[] prefix, int offset) {
        for (int i = 0; i < prefix.length; i++) {
            if (data[offset + i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
