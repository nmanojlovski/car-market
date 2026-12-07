package com.manojlovski.carmarket.repository;

import com.manojlovski.carmarket.model.Car;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CarRepository extends JpaRepository<Car, String> {

    long countByCustomerId(String customerId);

    // The car, locked until the transaction ends, so two requests changing its photos at once take turns.
    // Otherwise both could pass the "1 to 10 photos" check on the same count.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Car c where c.id = :id")
    Optional<Car> findByIdForUpdate(@Param("id") String id);

    // Turns off the orange cards and sponsored placings whose 30 days are up (see PromotionServiceImpl)
    @Modifying
    @Query("update Car c set c.highlighted = false, c.highlightedUntil = null where c.highlightedUntil <= :now")
    int endHighlights(@Param("now") Instant now);

    @Modifying
    @Query("update Car c set c.sponsored = false, c.sponsoredUntil = null where c.sponsoredUntil <= :now")
    int endSponsorships(@Param("now") Instant now);

    // Which cars each seller has, with one query rather than loading every seller's cars
    @Query("select c.customer.id as customerId, c.id as id from Car c where c.customer.id in :customerIds order by c.createdAt desc")
    List<CarRef> findRefsByCustomerIds(@Param("customerIds") Collection<String> customerIds);

    interface CarRef {
        String getCustomerId();

        String getId();
    }

    // Every car anyone may see (none of a blocked seller's), newest first, with what the addresses of its page
    // and its seller's page need: for sitemap.xml
    @Query("""
            select c.id as id, c.brand as brand, c.model as model, c.year as year, c.updatedAt as updatedAt,
                   s.id as sellerId, s.name as sellerName, s.updatedAt as sellerUpdatedAt
            from Car c join c.customer s
            where not exists (select a.id from Account a where a.customer = s and a.blocked = true)
            order by c.createdAt desc, c.id""")
    List<PublicCar> findAllPublic();

    interface PublicCar {
        String getId();

        String getBrand();

        String getModel();

        Integer getYear();

        Instant getUpdatedAt();

        String getSellerId();

        String getSellerName();

        Instant getSellerUpdatedAt();
    }
}
