package com.manojlovski.carmarket.service.impl;

import com.manojlovski.carmarket.config.exception.ConflictException;
import com.manojlovski.carmarket.config.exception.ForbiddenException;
import com.manojlovski.carmarket.config.exception.NotFoundException;
import com.manojlovski.carmarket.config.security.context.SecurityContext;
import com.manojlovski.carmarket.dto.request.CarRequest;
import com.manojlovski.carmarket.dto.request.CarSearchRequest;
import com.manojlovski.carmarket.dto.response.CarPhotoResponse;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.images.ImageFiles;
import com.manojlovski.carmarket.dto.response.PageResponse;
import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.model.Customer;
import com.manojlovski.carmarket.repository.AccountRepository;
import com.manojlovski.carmarket.repository.CarPhotoRepository;
import com.manojlovski.carmarket.repository.CarRepository;
import com.manojlovski.carmarket.repository.CarSearchRepository;
import com.manojlovski.carmarket.repository.CustomerRepository;
import com.manojlovski.carmarket.service.CarPhotoService;
import com.manojlovski.carmarket.service.CarService;
import com.manojlovski.carmarket.web.SellerLogos;
import com.manojlovski.carmarket.web.Slugs;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CarServiceImpl implements CarService {

    private final CarRepository carRepository;
    private final CarSearchRepository carSearchRepository;
    private final CarPhotoRepository carPhotoRepository;
    private final CarPhotoService carPhotoService;
    private final SecurityContext securityContext;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final ImageFiles imageFiles;
    private final SellerLogos sellerLogos;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CarResponse> search(CarSearchRequest search) {
        return search(search, CarSearchRepository.Options.publicSearch(securityContext.isAdmin()));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CarResponse> search(CarSearchRequest search, CarSearchRepository.Options options) {
        CarSearchRepository.Result result = carSearchRepository.search(search, options);
        return PageResponse.of(mapToCarResponses(result.cars()), search.getPage(), search.pageSize(), result.total());
    }

    @Transactional
    @Override
    public CarResponse createCar(CarRequest carRequest, List<MultipartFile> photos) {
        securityContext.requireVerifiedEmail();
        String customerId = securityContext.getPrincipal().getCustomerId();
        if (customerId == null) {
            throw new ConflictException("Create a customer profile before listing a car");
        }
        Customer customer = customerRepository.findById(customerId).orElseThrow(
                () -> new NotFoundException("Customer with the id: " + customerId + " not found")
        );
        if (photos == null || photos.stream().allMatch(MultipartFile::isEmpty)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, CarPhotoServiceImpl.NEEDS_A_PHOTO);
        }

        Car car = new Car();
        applyRequest(car, carRequest);
        car.setCustomer(customer);

        carRepository.save(car);
        // In the same transaction, so a rejected photo means the car isn't listed either
        carPhotoService.changePhotos(car, List.of(), photos);

        return mapToCarResponse(car);
    }

    @Override
    @Transactional(readOnly = true)
    public CarResponse findById(String id) {
        Car car = findCar(id);
        // A blocked seller's cars are hidden, as if they didn't exist, from everyone but admins
        if (!securityContext.isAdmin() && accountRepository.existsByCustomerIdAndBlockedTrue(car.getCustomer().getId())) {
            throw notFound(id);
        }
        return mapToCarResponse(car);
    }

    @Transactional
    @Override
    public CarResponse updateCar(String id, CarRequest carRequest) {
        return updateCar(id, carRequest, List.of(), List.of());
    }

    @Transactional
    @Override
    public CarResponse updateCar(String id, CarRequest carRequest, List<String> removePhotoIds,
                                 List<MultipartFile> newPhotos) {
        // Locked like a photo upload, so this and a photo change on the same car can't both pass the photo count
        Car car = carRepository.findByIdForUpdate(id).orElseThrow(() -> notFound(id));
        requireOwnCar(car);

        applyRequest(car, carRequest);
        carRepository.save(car);
        boolean photosChange = (removePhotoIds != null && !removePhotoIds.isEmpty())
                || (newPhotos != null && !newPhotos.isEmpty());
        if (photosChange) {
            carPhotoService.changePhotos(car, removePhotoIds, newPhotos);
        }

        return mapToCarResponse(car);
    }

    @Transactional
    @Override
    public void deleteById(String id) {
        Car car = findCar(id);
        requireOwnCar(car);
        delete(car);
    }

    // The database deletes the car's photos along with it (ON DELETE CASCADE on car_photo); their files go once
    // that has committed
    @Transactional
    @Override
    public void delete(Car car) {
        carPhotoService.deleteFilesOfCars(List.of(car.getId()));
        carRepository.delete(car);
    }

    private Car findCar(String id) {
        return carRepository.findById(id).orElseThrow(() -> notFound(id));
    }

    private static NotFoundException notFound(String id) {
        return new NotFoundException("Car with the id: " + id + " not found");
    }

    private void applyRequest(Car car, CarRequest carRequest) {
        car.setBrand(carRequest.getBrand());
        car.setModel(carRequest.getModel());
        car.setYear(carRequest.getYear());
        car.setColor(carRequest.getColor());
        car.setPrice(carRequest.getPrice());
        car.setCurrency(carRequest.getCurrency());
        car.setMileage(carRequest.getMileage());
        car.setFuelType(carRequest.getFuelType());
        car.setTransmission(carRequest.getTransmission());
        car.setEngineSize(carRequest.getEngineSize());
        car.setPower(carRequest.getPower());
        car.setDescription(StringUtils.hasText(carRequest.getDescription()) ? carRequest.getDescription().trim() : null);
        car.setMunicipality(carRequest.getMunicipality());
    }

    private void requireOwnCar(Car car) {
        if (!car.getCustomer().getId().equals(securityContext.getPrincipal().getCustomerId())) {
            throw new ForbiddenException("You can only change your own cars");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<CarResponse> toResponses(List<Car> cars) {
        return mapToCarResponses(cars);
    }

    private CarResponse mapToCarResponse(Car car) {
        return mapToCarResponses(List.of(car)).getFirst();
    }

    // Looks up the photos of all the cars with one query, rather than one query per car. Only admins are
    // shown blocked sellers' cars, so only for them is it worth asking which sellers are blocked.
    private List<CarResponse> mapToCarResponses(List<Car> cars) {
        Map<String, List<CarPhotoResponse>> photos = photosByCar(cars.stream().map(Car::getId).toList());
        Set<String> blockedSellers = securityContext.isAdmin() && !cars.isEmpty()
                ? Set.copyOf(accountRepository.findBlockedCustomerIds())
                : Set.of();
        return cars.stream()
                .map(car -> {
                    CarResponse response = mapToCarResponse(car, photos.getOrDefault(car.getId(), List.of()));
                    response.setSellerBlocked(blockedSellers.contains(car.getCustomer().getId()));
                    return response;
                })
                .toList();
    }

    private Map<String, List<CarPhotoResponse>> photosByCar(Collection<String> carIds) {
        if (carIds.isEmpty()) {
            return Map.of();
        }
        Map<String, List<CarPhotoResponse>> photos = new HashMap<>();
        for (CarPhotoRepository.PhotoRef photo : carPhotoRepository.findRefsByCarIds(carIds)) {
            photos.computeIfAbsent(photo.getCarId(), carId -> new ArrayList<>()).add(CarPhotoResponse.of(photo, imageFiles));
        }
        return photos;
    }

    private CarResponse mapToCarResponse(Car car, List<CarPhotoResponse> photos) {
        CarResponse carResponse = new CarResponse();
        carResponse.setId(car.getId());
        carResponse.setSlug(Slugs.carSlug(car.getBrand(), car.getModel(), car.getYear()));
        carResponse.setBrand(car.getBrand());
        carResponse.setModel(car.getModel());
        carResponse.setYear(car.getYear());
        carResponse.setColor(car.getColor());
        carResponse.setPrice(car.getPrice());
        carResponse.setCurrency(car.getCurrency());
        carResponse.setMileage(car.getMileage());
        carResponse.setFuelType(car.getFuelType());
        carResponse.setTransmission(car.getTransmission());
        carResponse.setEngineSize(car.getEngineSize());
        carResponse.setPower(car.getPower());
        carResponse.setDescription(car.getDescription());
        carResponse.setMunicipality(car.getMunicipality());
        carResponse.setHighlighted(car.isHighlighted());
        carResponse.setSponsored(car.isSponsored());
        carResponse.setHighlightedUntil(car.getHighlightedUntil());
        carResponse.setSponsoredUntil(car.getSponsoredUntil());
        carResponse.setPhotoIds(photos.stream().map(CarPhotoResponse::id).toList());
        carResponse.setPhotos(photos);
        carResponse.setCustomerId(car.getCustomer().getId());
        carResponse.setSellerName(car.getCustomer().getName());
        carResponse.setSellerSlug(Slugs.sellerSlug(car.getCustomer().getName()));
        carResponse.setSellerType(car.getCustomer().getSellerType());
        carResponse.setSellerLogoUrl(sellerLogos.url(car.getCustomer()));
        carResponse.setCreatedAt(car.getCreatedAt());
        carResponse.setUpdatedAt(car.getUpdatedAt());

        return carResponse;
    }
}
