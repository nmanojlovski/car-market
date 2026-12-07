package com.manojlovski.carmarket.images;

import com.manojlovski.carmarket.config.exception.NotFoundException;
import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.model.Report;
import com.manojlovski.carmarket.model.enums.ReportReason;
import com.manojlovski.carmarket.repository.AccountRepository;
import com.manojlovski.carmarket.repository.CarRepository;
import com.manojlovski.carmarket.repository.ReportRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// The reports the photo check makes for the admins, with no reporter (see PhotoChecks)
@Slf4j
@Component
@RequiredArgsConstructor
public class PhotoCheckReports {

    private final ReportRepository reportRepository;
    private final AccountRepository accountRepository;
    private final CarRepository carRepository;

    // A picture that went on the site but should be looked at: saved with the upload
    @Transactional
    public void doubtful(String customerId, Car car, String description) {
        save(customerId, car, ReportReason.PHOTO_CHECK, description);
    }

    // A picture that was turned away. Saved on its own, because the upload itself is undone. The car is only
    // linked when it was there before this upload: a car being listed with the picture is undone too.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void refused(String customerId, String carId, String description) {
        Car car = carId == null ? null : carRepository.findById(carId).orElse(null);
        save(customerId, car, ReportReason.PHOTO_REFUSED, description);
    }

    private void save(String customerId, Car car, ReportReason reason, String description) {
        Account seller = accountRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new NotFoundException("Customer with the id: " + customerId + " not found"));
        Report report = new Report();
        report.setReportedAccount(seller);
        report.setCar(car);
        if (car != null) {
            report.setCarTitle(car.getYear() + " " + car.getBrand() + " " + car.getModel());
        }
        report.setReason(reason);
        report.setDescription(description.length() > 1000 ? description.substring(0, 999) + "…" : description);
        reportRepository.save(report);
        log.info("photo check sent account {} to the admins ({}): {}", seller.getId(), reason, description);
    }
}
