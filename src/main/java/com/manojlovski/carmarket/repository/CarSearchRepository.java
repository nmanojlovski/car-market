package com.manojlovski.carmarket.repository;

import com.manojlovski.carmarket.dto.request.CarSearchRequest;
import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.model.Customer;
import com.manojlovski.carmarket.model.enums.Currency;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

// Finds cars matching the filters of GET /api/cars. Every filter is optional; they are combined with AND.
@Repository
@RequiredArgsConstructor
public class CarSearchRepository {

    private final EntityManager entityManager;

    public List<Car> search(CarSearchRequest search) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Car> query = cb.createQuery(Car.class);
        Root<Car> car = query.from(Car.class);
        // Load each car's seller in the same query. Hibernate's fetch is also a join, which lets us filter on
        // seller fields without joining the table a second time.
        Join<Car, Customer> seller = (Join<Car, Customer>) car.<Car, Customer>fetch("customer");
        Expression<BigDecimal> priceInEur = priceInEur(cb, car);

        List<Predicate> filters = new ArrayList<>();
        if (StringUtils.hasText(search.getQ())) {
            String pattern = "%" + escapeLike(search.getQ().trim().toLowerCase()) + "%";
            filters.add(cb.or(
                    cb.like(cb.lower(car.get("brand")), pattern, '\\'),
                    cb.like(cb.lower(car.get("model")), pattern, '\\'),
                    cb.like(cb.lower(car.get("description")), pattern, '\\')));
        }
        if (StringUtils.hasText(search.getBrand())) {
            filters.add(cb.equal(car.get("brand"), search.getBrand()));
        }
        Currency priceCurrency = search.getPriceCurrency() != null ? search.getPriceCurrency() : Currency.EUR;
        if (search.getMinPrice() != null) {
            filters.add(cb.greaterThanOrEqualTo(priceInEur, priceCurrency.toEur(search.getMinPrice())));
        }
        if (search.getMaxPrice() != null) {
            filters.add(cb.lessThanOrEqualTo(priceInEur, priceCurrency.toEur(search.getMaxPrice())));
        }
        if (search.getMinYear() != null) {
            filters.add(cb.greaterThanOrEqualTo(car.get("year"), search.getMinYear()));
        }
        if (search.getMaxYear() != null) {
            filters.add(cb.lessThanOrEqualTo(car.get("year"), search.getMaxYear()));
        }
        if (search.getMaxMileage() != null) {
            filters.add(cb.lessThanOrEqualTo(car.get("mileage"), search.getMaxMileage()));
        }
        if (search.getFuelType() != null) {
            filters.add(cb.equal(car.get("fuelType"), search.getFuelType()));
        }
        if (search.getTransmission() != null) {
            filters.add(cb.equal(car.get("transmission"), search.getTransmission()));
        }
        if (search.getMunicipality() != null && !search.getMunicipality().isEmpty()) {
            filters.add(car.get("municipality").in(search.getMunicipality()));
        }
        if (search.getSellerType() != null) {
            filters.add(cb.equal(seller.get("sellerType"), search.getSellerType()));
        }
        if (StringUtils.hasText(search.getSellerId())) {
            filters.add(cb.equal(seller.get("id"), search.getSellerId()));
        }

        query.select(car)
                .where(filters.toArray(Predicate[]::new))
                .orderBy(sortOrder(cb, car, priceInEur, search.getSort()));
        return entityManager.createQuery(query).getResultList();
    }

    // The car's price in euro, so prices in euro and denar can be compared and sorted together
    @SuppressWarnings("unchecked")
    private static Expression<BigDecimal> priceInEur(CriteriaBuilder cb, Root<Car> car) {
        Path<BigDecimal> price = car.get("price");
        Expression<BigDecimal> denarsInEur = (Expression<BigDecimal>) (Expression<?>) cb.quot(price, Currency.MKD.getPerEuro());
        return cb.<BigDecimal>selectCase()
                .when(cb.equal(car.get("currency"), Currency.MKD), denarsInEur)
                .otherwise(price);
    }

    private static List<Order> sortOrder(CriteriaBuilder cb, Root<Car> car, Expression<BigDecimal> priceInEur, String sort) {
        Order newestFirst = cb.desc(car.get("createdAt"));
        return switch (sort == null ? "newest" : sort) {
            case "price-asc" -> List.of(cb.asc(priceInEur), newestFirst);
            case "price-desc" -> List.of(cb.desc(priceInEur), newestFirst);
            case "year-desc" -> List.of(cb.desc(car.get("year")), newestFirst);
            // Cars without a mileage come last
            case "mileage-asc" -> List.of(cb.asc(car.get("mileage")), newestFirst);
            default -> List.of(newestFirst);
        };
    }

    // So that % and _ typed in the search box are matched literally
    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
