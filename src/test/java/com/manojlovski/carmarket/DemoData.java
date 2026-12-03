package com.manojlovski.carmarket;

import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.model.Customer;
import com.manojlovski.carmarket.model.enums.City;
import com.manojlovski.carmarket.model.enums.Currency;
import com.manojlovski.carmarket.model.enums.FuelType;
import com.manojlovski.carmarket.model.enums.Municipality;
import com.manojlovski.carmarket.model.enums.SellerType;
import com.manojlovski.carmarket.model.enums.Transmission;
import com.manojlovski.carmarket.repository.AccountRepository;
import com.manojlovski.carmarket.repository.CarRepository;
import com.manojlovski.carmarket.repository.CustomerRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static com.manojlovski.carmarket.model.enums.Currency.EUR;
import static com.manojlovski.carmarket.model.enums.Currency.MKD;
import static com.manojlovski.carmarket.model.enums.FuelType.DIESEL;
import static com.manojlovski.carmarket.model.enums.FuelType.HYBRID;
import static com.manojlovski.carmarket.model.enums.FuelType.PETROL;
import static com.manojlovski.carmarket.model.enums.Transmission.AUTOMATIC;
import static com.manojlovski.carmarket.model.enums.Transmission.MANUAL;

/**
 * Adds two demo sellers with a few cars to the local database, so the market isn't empty when you try the app.
 * <p>
 * Only runs with the "local" profile, which LocalCarMarketApplication turns on; tests never see this data.
 * A demo seller is only added when its username and email are free, so your own accounts are never touched.
 * On later runs, demo cars that still exist get any missing details filled in; ones you deleted stay deleted.
 * <p>
 * You can log in as either demo seller ("redline" or "daniel") with {@link #DEMO_PASSWORD}.
 */
@Component
@Profile("local")
public class DemoData implements ApplicationRunner {

    public static final String DEMO_PASSWORD = "demo-cars-2026";

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final CarRepository carRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoData(AccountRepository accountRepository, CustomerRepository customerRepository,
                    CarRepository carRepository, PasswordEncoder passwordEncoder) {
        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
        this.carRepository = carRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        addSeller("redline", "Redline Motors", SellerType.COMPANY, "02 3100 200", City.SKOPJE, Municipality.CENTAR, List.of(
                new DemoCar("Porsche", "911 Carrera S", 2019, "Red", "94900.00", EUR, 38_000, PETROL, AUTOMATIC, 2981, 450,
                        "Sport Chrono package, ceramic brakes and a full Porsche service history. Always garage kept."),
                new DemoCar("BMW", "M4 Competition", 2021, "Black", "72500.00", EUR, 24_000, PETROL, AUTOMATIC, 2993, 510,
                        "Carbon roof, M sport seats and head-up display. One owner, serviced at BMW."),
                new DemoCar("Audi", "RS6 Avant", 2020, "Grey", "68900.00", EUR, 61_000, PETROL, AUTOMATIC, 3996, 600,
                        "Quattro, panoramic roof and Bang & Olufsen sound. Room for the whole family."),
                new DemoCar("Ford", "Mustang GT", 2018, "Orange", "41500.00", EUR, 52_000, PETROL, MANUAL, 4951, 450,
                        "5.0 V8 with a six-speed manual. Imported from Germany, all papers in order."),
                new DemoCar("Toyota", "RAV4 Hybrid", 2022, "White", "36900.00", EUR, 41_000, HYBRID, AUTOMATIC, 2487, 222,
                        "All-wheel drive hybrid with adaptive cruise control. Still under factory warranty.")));

        addSeller("daniel", "Daniel", SellerType.INDIVIDUAL, "070 555 123", City.BITOLA, Municipality.BITOLA, List.of(
                new DemoCar("Volkswagen", "Golf GTI", 2017, "White", "1030000.00", MKD, 98_000, PETROL, MANUAL, 1984, 230,
                        "Перформанс пакет, нов сервис (ремен, масло, кочници). Втор сопственик."),
                new DemoCar("Mazda", "MX-5", 2016, "Silver", "855000.00", MKD, 74_000, PETROL, MANUAL, 1998, 160,
                        "Кабриолет, одржуван и секогаш во гаража. Летни и зимски гуми."),
                new DemoCar("Škoda", "Octavia Combi", 2019, "Grey", "1200000.00", MKD, 145_000, DIESEL, MANUAL, 1968, 150,
                        "2.0 TDI, редовно сервисирана, со сервисна книшка. Многу штедлива.")));
    }

    // All of a seller's demo cars are sold in the same municipality
    private void addSeller(String username, String name, SellerType sellerType, String phone, City city,
                           Municipality municipality, List<DemoCar> demoCars) {
        String email = username + "@example.com";
        Optional<Account> existing = accountRepository.findByUsername(username);
        Customer customer;
        boolean newSeller = existing.isEmpty();
        if (existing.isPresent()) {
            // Added on an earlier run. Only touch it if it really is our demo seller.
            customer = existing.get().getCustomer();
            if (customer == null || !name.equals(customer.getName())) {
                return;
            }
            if (customer.getCity() == null) {
                customer.setCity(city);
            }
        } else {
            if (accountRepository.findByEmail(email).isPresent()) {
                return;
            }
            customer = createSeller(username, email, name, sellerType, phone, city);
        }

        List<Car> currentCars = customer.getCars() != null ? customer.getCars() : List.of();
        for (DemoCar demoCar : demoCars) {
            Optional<Car> listed = currentCars.stream()
                    .filter(car -> car.getBrand().equals(demoCar.brand()) && car.getModel().equals(demoCar.model()))
                    .findFirst();
            if (listed.isEmpty() && !newSeller) {
                // Deleted by its seller or an admin: don't bring it back (it would come back without photos)
                continue;
            }
            if (listed.isEmpty()) {
                Car car = new Car();
                car.setCustomer(customer);
                demoCar.applyTo(car);
                car.setMunicipality(municipality);
                carRepository.save(car);
                continue;
            }
            Car car = listed.get();
            if (car.getMileage() == null) {
                demoCar.applyDetailsTo(car);
            }
            if (car.getMunicipality() == null) {
                car.setMunicipality(municipality);
            }
        }
    }

    private Customer createSeller(String username, String email, String name, SellerType sellerType, String phone,
                                  City city) {
        Customer customer = new Customer();
        customer.setName(name);
        customer.setSellerType(sellerType);
        customer.setPhone(phone);
        customer.setCity(city);
        customerRepository.save(customer);

        Account account = new Account();
        account.setUsername(username);
        account.setEmail(email);
        account.setPassword(passwordEncoder.encode(DEMO_PASSWORD));
        // Demo sellers can list cars straight away, without an email to confirm
        account.setEmailVerified(true);
        account.setCustomer(customer);
        accountRepository.save(account);
        return customer;
    }

    private record DemoCar(String brand, String model, int year, String color, String price, Currency currency,
                           int mileage, FuelType fuelType, Transmission transmission, int engineSize, int power,
                           String description) {

        void applyTo(Car car) {
            car.setBrand(brand);
            car.setModel(model);
            car.setYear(year);
            car.setColor(color);
            car.setPrice(new BigDecimal(price));
            car.setCurrency(currency);
            applyDetailsTo(car);
        }

        void applyDetailsTo(Car car) {
            car.setMileage(mileage);
            car.setFuelType(fuelType);
            car.setTransmission(transmission);
            car.setEngineSize(engineSize);
            car.setPower(power);
            car.setDescription(description);
        }
    }
}
