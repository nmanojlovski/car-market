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
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// Finds cars matching the filters of GET /api/cars, one page at a time. Every filter is optional; they are
// combined with AND. The public search also gives priority (sponsored) cars every tenth place (PriorityPlacement).
@Repository
@RequiredArgsConstructor
public class CarSearchRepository {

    // Without a seed from the visitor, the priority cars' order changes every 10 minutes
    private static final long SEED_MINUTES = 10;

    private final EntityManager entityManager;
    private final Clock clock;

    // The cars on one page, and how many cars there are in all
    public record Result(List<Car> cars, long total) {
    }

    // Who the search is for. The public search leaves out the cars of blocked sellers, unless an admin is
    // looking, and places priority cars. The admin list shows every car in the chosen order, and its search
    // text also matches the seller's name.
    public record Options(boolean includeBlockedSellers, boolean matchSellerName, boolean placePriority) {

        public static Options publicSearch(boolean viewerIsAdmin) {
            return new Options(viewerIsAdmin, false, true);
        }

        public static Options adminList() {
            return new Options(true, true, false);
        }
    }

    public Result search(CarSearchRequest search, Options options) {
        int size = search.pageSize();
        long offset = (long) search.getPage() * size;
        if (search.isPriority()) {
            return priorityOnly(search, options, offset, size);
        }

        long total = count(search, options);
        // Not on one seller's own page, where all the cars are theirs anyway
        if (!options.placePriority() || StringUtils.hasText(search.getSellerId())) {
            return new Result(offset >= total ? List.of() : fetch(search, options, List.of(), offset, size), total);
        }

        // The priority cars that match, then the others, each in the seed's order
        long seed = seed(search);
        List<String> matching = PriorityPlacement.shuffled(priorityIds(search, options), seed);
        List<String> others = new ArrayList<>(priorityIds(new CarSearchRequest(), options));
        others.removeAll(matching);
        List<String> queue = new ArrayList<>(matching);
        queue.addAll(PriorityPlacement.shuffled(others, seed));

        int placed = PriorityPlacement.placed(total, matching.size(), others.size());
        long length = PriorityPlacement.length(total, matching.size(), placed);
        if (offset >= length) {
            return new Result(List.of(), length);
        }
        List<String> placedMatching = matching.subList(0, Math.min(placed, matching.size()));

        // This page's places: priority cars by id, and one run of the other matching cars in the chosen order
        long end = Math.min(offset + size, length);
        List<PriorityPlacement.Spot> spots = new ArrayList<>();
        long firstRegular = -1;
        int regularCount = 0;
        for (long place = offset; place < end; place++) {
            PriorityPlacement.Spot spot = PriorityPlacement.at(place, placed);
            spots.add(spot);
            if (!spot.priority()) {
                firstRegular = firstRegular < 0 ? spot.index() : firstRegular;
                regularCount++;
            }
        }
        List<String> priorityOnPage = spots.stream().filter(PriorityPlacement.Spot::priority)
                .map(spot -> queue.get((int) spot.index())).toList();
        Map<String, Car> priorityCars = byIds(priorityOnPage);
        Iterator<Car> regular = (regularCount == 0 ? List.<Car>of()
                : fetch(search, options, placedMatching, firstRegular, regularCount)).iterator();
        List<Car> cars = new ArrayList<>();
        for (PriorityPlacement.Spot spot : spots) {
            if (spot.priority()) {
                cars.add(priorityCars.get(queue.get((int) spot.index())));
            } else if (regular.hasNext()) {
                cars.add(regular.next());
            }
        }
        return new Result(cars, length);
    }

    // Only the priority cars that match, in the seed's order (the home page)
    private Result priorityOnly(CarSearchRequest search, Options options, long offset, int size) {
        List<String> ids = PriorityPlacement.shuffled(priorityIds(search, options), seed(search));
        if (offset >= ids.size()) {
            return new Result(List.of(), ids.size());
        }
        List<String> page = ids.subList((int) offset, (int) Math.min(offset + size, ids.size()));
        Map<String, Car> cars = byIds(page);
        return new Result(page.stream().map(cars::get).toList(), ids.size());
    }

    private long seed(CarSearchRequest search) {
        return search.getSeed() != null ? search.getSeed()
                : clock.instant().getEpochSecond() / (SEED_MINUTES * 60);
    }

    private long count(CarSearchRequest search, Options options) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<Car> counted = countQuery.from(Car.class);
        countQuery.select(cb.count(counted))
                .where(filters(cb, countQuery, counted, counted.join("customer"), priceInEur(cb, counted), search, options));
        return entityManager.createQuery(countQuery).getSingleResult();
    }

    // The ids of every priority car matching the filters (a few per hundred cars, so all of them)
    private List<String> priorityIds(CarSearchRequest search, Options options) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<String> query = cb.createQuery(String.class);
        Root<Car> car = query.from(Car.class);
        List<Predicate> where = new ArrayList<>(List.of(
                filters(cb, query, car, car.join("customer"), priceInEur(cb, car), search, options)));
        where.add(cb.isTrue(car.get("sponsored")));
        query.select(car.get("id")).where(where.toArray(Predicate[]::new));
        return entityManager.createQuery(query).getResultList();
    }

    // These cars with their sellers, by id
    private Map<String, Car> byIds(List<String> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Car> query = cb.createQuery(Car.class);
        Root<Car> car = query.from(Car.class);
        car.fetch("customer");
        query.select(car).where(car.get("id").in(ids));
        return entityManager.createQuery(query).getResultList().stream()
                .collect(Collectors.toMap(Car::getId, Function.identity()));
    }

    // The matching cars from this many into the chosen order, leaving out some, at most limit of them
    private List<Car> fetch(CarSearchRequest search, Options options, Collection<String> excluded, long offset, int limit) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Car> query = cb.createQuery(Car.class);
        Root<Car> car = query.from(Car.class);
        // Load each car's seller in the same query. Hibernate's fetch is also a join, which lets us filter on
        // seller fields without joining the table a second time.
        Join<Car, Customer> seller = (Join<Car, Customer>) car.<Car, Customer>fetch("customer");
        Expression<BigDecimal> priceInEur = priceInEur(cb, car);
        List<Predicate> where = new ArrayList<>(List.of(filters(cb, query, car, seller, priceInEur, search, options)));
        if (!excluded.isEmpty()) {
            where.add(cb.not(car.get("id").in(excluded)));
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
