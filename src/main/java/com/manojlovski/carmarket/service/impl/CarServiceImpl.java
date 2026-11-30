package com.manojlovski.carmarket.service.impl;

import com.manojlovski.carmarket.config.exception.ConflictException;
import com.manojlovski.carmarket.config.exception.ForbiddenException;
import com.manojlovski.carmarket.config.exception.NotFoundException;
import com.manojlovski.carmarket.config.security.context.SecurityContext;
import com.manojlovski.carmarket.dto.request.CarRequest;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.model.Customer;
import com.manojlovski.carmarket.repository.CarRepository;
import com.manojlovski.carmarket.repository.CustomerRepository;
import com.manojlovski.carmarket.service.CarService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CarServiceImpl implements CarService {

    private final CarRepository carRepository;
    private final SecurityContext securityContext;
    private final CustomerRepository customerRepository;

    @Override
    public List<CarResponse> listCars() {
        return carRepository.findAll().stream().map(this::mapToCarResponse).toList();
    }

    @Transactional
    @Override
    public CarResponse createCar(CarRequest carRequest) {
        String customerId = securityContext.getPrincipal().getCustomerId();
        if (customerId == null) {
            throw new ConflictException("Create a customer profile before listing a car");
        }
        Customer customer = customerRepository.findById(customerId).orElseThrow(
                () -> new NotFoundException("Customer with the id: " + customerId + " not found")
        );

        Car car = new Car();
        applyRequest(car, carRequest);
        car.setCustomer(customer);

        carRepository.save(car);

        return mapToCarResponse(car);
    }

    @Override
    public CarResponse findById(String id) {
        return mapToCarResponse(findCar(id));
    }

    @Transactional
    @Override
    public CarResponse updateCar(String id, CarRequest carRequest) {
        Car car = findCar(id);
        requireOwnCar(car);

        applyRequest(car, carRequest);
        carRepository.save(car);

        return mapToCarResponse(car);
    }

    @Transactional
    @Override
    public void deleteById(String id) {
        Car car = findCar(id);
        requireOwnCar(car);
        carRepository.delete(car);
    }

    private Car findCar(String id) {
        return carRepository.findById(id).orElseThrow(
                () -> new NotFoundException("Car with the id: " + id + " not found")
        );
    }

    private void applyRequest(Car car, CarRequest carRequest) {
        car.setBrand(carRequest.getBrand());
        car.setModel(carRequest.getModel());
        car.setYear(carRequest.getYear());
        car.setColor(carRequest.getColor());
        car.setPrice(carRequest.getPrice());
        car.setCurrency(carRequest.getCurrency());
    }

    private void requireOwnCar(Car car) {
        if (!car.getCustomer().getId().equals(securityContext.getPrincipal().getCustomerId())) {
            throw new ForbiddenException("You can only change your own cars");
        }
    }

    private CarResponse mapToCarResponse(Car car) {
        CarResponse carResponse = new CarResponse();
        carResponse.setId(car.getId());
        carResponse.setBrand(car.getBrand());
        carResponse.setModel(car.getModel());
        carResponse.setYear(car.getYear());
        carResponse.setColor(car.getColor());
        carResponse.setPrice(car.getPrice());
        carResponse.setCurrency(car.getCurrency());
        carResponse.setCustomerId(car.getCustomer().getId());
        carResponse.setCreatedAt(car.getCreatedAt());
        carResponse.setUpdatedAt(car.getUpdatedAt());

        return carResponse;
    }
}
