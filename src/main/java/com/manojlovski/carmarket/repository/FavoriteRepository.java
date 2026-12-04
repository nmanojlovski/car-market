package com.manojlovski.carmarket.repository;

import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.model.Favorite;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface FavoriteRepository extends JpaRepository<Favorite, String> {

    // Saves the car for the account unless it is saved already, so asking twice, or twice at once, is fine
    @Modifying
    @Query(value = """
            insert into favorite (id, account_id, car_id, created_at)
            values (:id, :accountId, :carId, :now)
            on conflict (account_id, car_id) do nothing""", nativeQuery = true)
    int saveIfAbsent(@Param("id") String id, @Param("accountId") String accountId, @Param("carId") String carId,
                     @Param("now") Instant now);

    @Modifying
    @Query("delete from Favorite f where f.account.id = :accountId and f.car.id = :carId")
    int deleteByAccountAndCar(@Param("accountId") String accountId, @Param("carId") String carId);

    // Which cars the account has saved, for the hearts on the car lists
    @Query("select f.car.id from Favorite f where f.account.id = :accountId")
    List<String> findCarIdsByAccountId(@Param("accountId") String accountId);

    // The saved cars to show, the newest saved first. Cars of a blocked seller are left out, as everywhere
    // else; they come back if the seller is unblocked.
    @Query(value = """
            select f.car from Favorite f
            where f.account.id = :accountId
              and not exists (select a.id from Account a where a.customer = f.car.customer and a.blocked = true)
            order by f.createdAt desc, f.id""",
            countQuery = """
                    select count(f) from Favorite f
                    where f.account.id = :accountId
                      and not exists (select a.id from Account a where a.customer = f.car.customer and a.blocked = true)""")
    Page<Car> findVisibleCars(@Param("accountId") String accountId, Pageable pageable);
}
