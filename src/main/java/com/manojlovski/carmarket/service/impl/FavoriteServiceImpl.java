package com.manojlovski.carmarket.service.impl;

import com.manojlovski.carmarket.config.security.context.SecurityContext;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.PageResponse;
import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.repository.FavoriteRepository;
import com.manojlovski.carmarket.service.CarService;
import com.manojlovski.carmarket.service.FavoriteService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FavoriteServiceImpl implements FavoriteService {

    static final int PAGE_SIZE = 20;

    private final FavoriteRepository favoriteRepository;
    private final CarService carService;
    private final SecurityContext securityContext;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CarResponse> list(int page) {
        int pageNumber = Math.max(0, page);
        Page<Car> cars = favoriteRepository.findVisibleCars(accountId(), PageRequest.of(pageNumber, PAGE_SIZE));
        return PageResponse.of(carService.toResponses(cars.getContent()), pageNumber, PAGE_SIZE, cars.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> ids() {
        return favoriteRepository.findCarIdsByAccountId(accountId());
    }

    @Override
    @Transactional
    public void add(String carId) {
        // Throws 404 for a missing car, or one of a blocked seller (which only admins can see)
        carService.findById(carId);
        favoriteRepository.saveIfAbsent(UUID.randomUUID().toString(), accountId(), carId, Instant.now());
    }

    @Override
    @Transactional
    public void remove(String carId) {
        favoriteRepository.deleteByAccountAndCar(accountId(), carId);
    }

    private String accountId() {
        return securityContext.getPrincipal().getAccountId();
    }
}
