package com.manojlovski.carmarket.service.impl;

import com.manojlovski.carmarket.config.exception.ForbiddenException;
import com.manojlovski.carmarket.config.exception.NotFoundException;
import com.manojlovski.carmarket.config.security.context.SecurityContext;
import com.manojlovski.carmarket.dto.request.SellerPromotionRequest;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.repository.CarRepository;
import com.manojlovski.carmarket.service.CarService;
import com.manojlovski.carmarket.service.PromotionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

// The orange card and the sponsored placing, which sellers turn on for their own listings (see the README's
// "Promoting a listing"). Each lasts 30 days, and is turned off again within 10 minutes of its end.
@Slf4j
@Service
@RequiredArgsConstructor
public class PromotionServiceImpl implements PromotionService {

    public static final Duration LASTS = Duration.ofDays(30);
    public static final String CHOOSE_ONE = "Choose at least one service";

    private final CarRepository carRepository;
    private final CarService carService;
    private final SecurityContext securityContext;
    private final Clock clock;

    @Override
    @Transactional
    public CarResponse promote(String carId, SellerPromotionRequest request) {
        if (!request.isHighlighted() && !request.isSponsored()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, CHOOSE_ONE);
        }
        // Locked like a seller's edit: saving writes every column
        Car car = carRepository.findByIdForUpdate(carId)
                .orElseThrow(() -> new NotFoundException("Car with the id: " + carId + " not found"));
        if (!car.getCustomer().getId().equals(securityContext.getPrincipal().getCustomerId())) {
            throw new ForbiddenException("You can only change your own cars");
        }

        // Paying comes here later: the services are only turned on once the payment has gone through.
        // Whole seconds, as the database keeps them.
        Instant now = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        if (request.isHighlighted()) {
            car.setHighlightedUntil(nextEnd(car.isHighlighted(), car.getHighlightedUntil(), now));
            car.setHighlighted(true);
        }
        if (request.isSponsored()) {
            car.setSponsoredUntil(nextEnd(car.isSponsored(), car.getSponsoredUntil(), now));
            car.setSponsored(true);
        }
        carRepository.save(car);
        log.info("account {} promoted car {}: highlighted until {}, sponsored until {}",
                securityContext.getPrincipal().getAccountId(), carId, car.getHighlightedUntil(), car.getSponsoredUntil());
        return carService.findById(carId);
    }

    // 30 days from now, or from the current end when it is on already. One an admin turned on for good stays so.
    private static Instant nextEnd(boolean on, Instant until, Instant now) {
        if (on && until == null) {
            return null;
        }
        Instant from = on && until.isAfter(now) ? until : now;
        return from.plus(LASTS);
    }

    @Scheduled(fixedDelayString = "PT10M", initialDelayString = "PT1M")
    @Transactional
    public void endExpired() {
        Instant now = clock.instant();
        int highlights = carRepository.endHighlights(now);
        int sponsorships = carRepository.endSponsorships(now);
        if (highlights > 0 || sponsorships > 0) {
            log.info("ended {} orange cards and {} sponsored placings whose 30 days were up", highlights, sponsorships);
        }
    }
}
