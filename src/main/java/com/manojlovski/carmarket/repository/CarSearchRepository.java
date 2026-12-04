package com.manojlovski.carmarket.repository;

import com.manojlovski.carmarket.dto.request.CarSearchRequest;
import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.model.Customer;
import com.manojlovski.carmarket.model.enums.Currency;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.AbstractQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

// Finds cars matching the filters of GET /api/cars, one page at a time. Every filter is optional; they are
// combined with AND. The public search also moves sponsored cars up (SponsoredPlacement).
@Repository
@RequiredArgsConstructor
public class CarSearchRepository {

    private final EntityManager entityManager;

    // The cars on one page, and how many cars match in all
    public record Result(List<Car> cars, long total) {
    }

    // Who the search is for. The public search leaves out the cars of blocked sellers, unless an admin is
    // looking, and moves sponsored cars up. The admin list shows every car in the chosen order, and its search
    // text also matches the seller's name.
    public record Options(boolean includeBlockedSellers, boolean matchSellerName, boolean placeSponsored) {

        public static Options publicSearch(boolean viewerIsAdmin) {
            return new Options(viewerIsAdmin, false, true);
        }

        public static Options adminList() {
            return new Options(true, true, false);
        }
    }

    // Narrows a query further: only sponsored cars, or leaving out some cars
    private record Narrowing(boolean sponsoredOnly, Collection<String> excludedIds) {

        static final Narrowing NONE = new Narrowing(false, List.of());
    }

    public Result search(CarSearchRequest search, Options options) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        int size = search.pageSize();
        long offset = (long) search.getPage() * size;

        // First count the matches, with the same filters. A page past the end then needs no second query.
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<Car> counted = countQuery.from(Car.class);
        countQuery.select(cb.count(counted))
                .where(filters(cb, countQuery, counted, counted.join("customer"), priceInEur(cb, counted), search, options));
        long total = entityManager.createQuery(countQuery).getSingleResult();
        if (offset >= total) {
            return new Result(List.of(), total);
        }
        // Not on one seller's own page, where all the cars are theirs anyway
        if (!options.placeSponsored() || StringUtils.hasText(search.getSellerId())) {
            return new Result(fetch(search, options, Narrowing.NONE, offset, size), total);
        }

        List<Car> sponsored = fetch(search, options, new Narrowing(true, List.of()), 0, SponsoredPlacement.HEAD);
        if (sponsored.isEmpty()) {
            return new Result(fetch(search, options, Narrowing.NONE, offset, size), total);
        }
        List<Car> inOrder = fetch(search, options, Narrowing.NONE, 0,
                SponsoredPlacement.HEAD + SponsoredPlacement.PLACES.size());
        SponsoredPlacement.Head<Car> head = SponsoredPlacement.head(inOrder, sponsored, Car::getId, Car::isSponsored);

        // The part of this page within the first places, then the rest from the order without the moved-up cars
        List<Car> cars = new ArrayList<>();
        long end = offset + size;
        for (long place = offset; place < Math.min(end, head.cars().size()); place++) {
            cars.add(head.cars().get((int) place));
        }
        if (end > SponsoredPlacement.HEAD && head.cars().size() == SponsoredPlacement.HEAD) {
            long from = Math.max(offset, SponsoredPlacement.HEAD);
            cars.addAll(fetch(search, options, new Narrowing(false, head.movedUp()),
                    head.fromOrder() + from - SponsoredPlacement.HEAD, (int) (end - from)));
        }
        return new Result(cars, total);
    }

    // The matching cars from this many into the chosen order, at most limit of them
    private List<Car> fetch(CarSearchRequest search, Options options, Narrowing narrowing, long offset, int limit) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Car> query = cb.createQuery(Car.class);
        Root<Car> car = query.from(Car.class);
        // Load each car's seller in the same query. Hibernate's fetch is also a join, which lets us filter on
        // seller fields without joining the table a second time.
        Join<Car, Customer> seller = (Join<Car, Customer>) car.<Car, Customer>fetch("customer");
        Expression<BigDecimal> priceInEur = priceInEur(cb, car);
        List<Predicate> where = new ArrayList<>(List.of(filters(cb, query, car, seller, priceInEur, search, options)));
        if (narrowing.sponsoredOnly()) {
            where.add(cb.isTrue(car.get("sponsored")));
        }
        if (!narrowing.excludedIds().isEmpty()) {
            where.add(cb.not(car.get("id").in(narrowing.excludedIds())));
        }
        query.select(car)
                .where(where.toArray(Predicate[]::new))
                .orderBy(sortOrder(cb, car, priceInEur, search.getSort()));
        return entityManager.createQuery(query)
                .setFirstResult((int) offset)
                .setMaxResults(limit)
                .getResultList();
    }

    private static Predicate[] filters(CriteriaBuilder cb, AbstractQuery<?> query, Root<Car> car,
                                       From<Car, Customer> seller, Expression<BigDecimal> priceInEur,
                                       CarSearchRequest search, Options options) {
        List<Predicate> filters = new ArrayList<>();
        if (!options.includeBlockedSellers()) {
            // No account owning this seller profile is blocked
            Subquery<Integer> blockedOwner = query.subquery(Integer.class);
            Root<Account> account = blockedOwner.from(Account.class);
            blockedOwner.select(cb.literal(1))
                    .where(cb.equal(account.get("customer"), seller), cb.isTrue(account.get("blocked")));
            filters.add(cb.not(cb.exists(blockedOwner)));
        }
        if (StringUtils.hasText(search.getQ())) {
            String pattern = "%" + escapeLike(search.getQ().trim().toLowerCase(Locale.ROOT)) + "%";
            List<Predicate> matches = new ArrayList<>(List.of(
                    cb.like(cb.lower(car.get("brand")), pattern, '\\'),
                    cb.like(cb.lower(car.get("model")), pattern, '\\'),
                    cb.like(cb.lower(car.get("description")), pattern, '\\')));
            if (options.matchSellerName()) {
                matches.add(cb.like(cb.lower(seller.get("name")), pattern, '\\'));
            }
            filters.add(cb.or(matches.toArray(Predicate[]::new)));
        }
        if (StringUtils.hasText(search.getBrand())) {
            filters.add(cb.equal(car.get("brand"), search.getBrand()));
        }
        if (StringUtils.hasText(search.getColor())) {
            filters.add(cb.equal(cb.lower(car.get("color")), search.getColor().trim().toLowerCase(Locale.ROOT)));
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
        return filters.toArray(Predicate[]::new);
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

    // The chosen order, then newest first, then the id. The id makes the order complete: without it, cars
    // with the same price or year could swap places between requests and show up on two pages, or on none.
    private static List<Order> sortOrder(CriteriaBuilder cb, Root<Car> car, Expression<BigDecimal> priceInEur, String sort) {
        Order newestFirst = cb.desc(car.get("createdAt"));
        Order byId = cb.asc(car.get("id"));
        return switch (sort == null ? "newest" : sort) {
            case "price-asc" -> List.of(cb.asc(priceInEur), newestFirst, byId);
            case "price-desc" -> List.of(cb.desc(priceInEur), newestFirst, byId);
            case "year-desc" -> List.of(cb.desc(car.get("year")), newestFirst, byId);
            // Cars without a mileage come last
            case "mileage-asc" -> List.of(cb.asc(car.get("mileage")), newestFirst, byId);
            default -> List.of(newestFirst, byId);
        };
    }

    // So that % and _ typed in the search box are matched literally
    public static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
