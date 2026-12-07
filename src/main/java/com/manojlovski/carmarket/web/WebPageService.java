package com.manojlovski.carmarket.web;

import com.manojlovski.carmarket.images.ImageFiles;
import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.model.Customer;
import com.manojlovski.carmarket.model.enums.Currency;
import com.manojlovski.carmarket.model.enums.FuelType;
import com.manojlovski.carmarket.model.enums.SellerType;
import com.manojlovski.carmarket.model.enums.Transmission;
import com.manojlovski.carmarket.repository.AccountRepository;
import com.manojlovski.carmarket.repository.CarPhotoRepository;
import com.manojlovski.carmarket.repository.CarRepository;
import com.manojlovski.carmarket.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

// What the pages' heads and sitemap.xml show about cars and sellers. Like the API for visitors, it leaves out
// blocked sellers and their cars: these pages are what search engines see, and they never log in.
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WebPageService {

    public record CarPage(String id, String brand, String model, int year, String color, BigDecimal price,
                          Currency currency, Integer mileage, FuelType fuelType, Transmission transmission,
                          Integer engineSize, Integer power, String description, String sellerId, String sellerName,
                          SellerType sellerType, List<String> photoUrls) {

        public String key() {
            return Slugs.key(Slugs.carSlug(brand, model, year), id);
        }
    }

    public record SellerPage(String id, String name, long carCount, String coverPhotoUrl) {

        public String key() {
            return Slugs.key(Slugs.sellerSlug(name), id);
        }
    }

    private final CarRepository carRepository;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final CarPhotoRepository carPhotoRepository;
    private final ImageFiles imageFiles;

    public Optional<CarPage> findCar(String id) {
        return carRepository.findById(id)
                .filter(car -> !accountRepository.existsByCustomerIdAndBlockedTrue(car.getCustomer().getId()))
                .map(this::carPage);
    }

    // The seller, with how many cars they sell and the cover photo of the newest one, for the link preview
    public Optional<SellerPage> findSeller(String id) {
        return customerRepository.findById(id)
                .filter(customer -> !accountRepository.existsByCustomerIdAndBlockedTrue(customer.getId()))
                .map(this::sellerPage);
    }

    public List<CarRepository.PublicCar> findPublicCars() {
        return carRepository.findAllPublic();
    }

    private CarPage carPage(Car car) {
        Customer seller = car.getCustomer();
        return new CarPage(car.getId(), car.getBrand(), car.getModel(), car.getYear(), car.getColor(), car.getPrice(),
                car.getCurrency(), car.getMileage(), car.getFuelType(), car.getTransmission(), car.getEngineSize(),
                car.getPower(), car.getDescription(), seller.getId(), seller.getName(), seller.getSellerType(),
                photoUrls(car.getId()));
    }

    private SellerPage sellerPage(Customer customer) {
        List<CarRepository.CarRef> cars = carRepository.findRefsByCustomerIds(List.of(customer.getId()));
        String coverPhotoUrl = cars.isEmpty() ? null : photoUrls(cars.getFirst().getId()).stream().findFirst().orElse(null);
        return new SellerPage(customer.getId(), customer.getName(), cars.size(), coverPhotoUrl);
    }

    // Where the car's photos are loaded from, in display order
    private List<String> photoUrls(String carId) {
        return carPhotoRepository.findRefsByCarIds(List.of(carId)).stream()
                .map(photo -> imageFiles.url(photo.getStorageKey()))
                .toList();
    }
}
