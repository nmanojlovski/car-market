package com.manojlovski.carmarket.dto.response;

import com.manojlovski.carmarket.images.ImageFiles;
import com.manojlovski.carmarket.model.CarPhoto;
import com.manojlovski.carmarket.repository.CarPhotoRepository;

// One of a car's photos and where browsers load it from (R2, or the local folder). thumbnailUrl is the small
// version for car lists and strips of little pictures: its thumbnail, or the photo itself when it is small already.
public record CarPhotoResponse(String id, String url, String thumbnailUrl) {

    public static CarPhotoResponse of(CarPhotoRepository.PhotoRef photo, ImageFiles imageFiles) {
        return of(photo.getId(), photo.getStorageKey(), photo.getThumbnailKey(), imageFiles);
    }

    public static CarPhotoResponse of(CarPhoto photo, ImageFiles imageFiles) {
        return of(photo.getId(), photo.getStorageKey(), photo.getThumbnailKey(), imageFiles);
    }

    private static CarPhotoResponse of(String id, String storageKey, String thumbnailKey, ImageFiles imageFiles) {
        return new CarPhotoResponse(id, imageFiles.url(storageKey),
                imageFiles.url(thumbnailKey != null ? thumbnailKey : storageKey));
    }
}
