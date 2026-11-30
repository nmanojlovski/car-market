package com.manojlovski.carmarket;

import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.model.Customer;
import com.manojlovski.carmarket.model.enums.Currency;
import com.manojlovski.carmarket.model.enums.SellerType;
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

/**
 * Adds two demo sellers with a few cars to the local database, so the market isn't empty when you try the app.
 * <p>
 * Only runs with the "local" profile, which LocalCarMarketApplication turns on; tests never see this data.
 * A seller is only added when its username and email are not taken yet, so your own accounts are never touched.
 * If you delete a demo seller in the app, it comes back the next time you start it.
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
        addSeller("redline", "Redline Motors", SellerType.COMPANY, "02 3100 200", "Skopje", List.of(
                new DemoCar("Porsche", "911 Carrera S", 2019, "Red", "94900.00", Currency.EUR),
                new DemoCar("BMW", "M4 Competition", 2021, "Black", "72500.00", Currency.EUR),
                new DemoCar("Audi", "RS6 Avant", 2020, "Grey", "68900.00", Currency.EUR),
                new DemoCar("Ford", "Mustang GT", 2018, "Orange", "41500.00", Currency.EUR)));

        addSeller("daniel", "Daniel", SellerType.INDIVIDUAL, "070 555 123", null, List.of(
                new DemoCar("Volkswagen", "Golf GTI", 2017, "White", "1030000.00", Currency.MKD),
                new DemoCar("Mazda", "MX-5", 2016, "Silver", "855000.00", Currency.MKD)));
    }

    private void addSeller(String username, String name, SellerType sellerType, String phone, String address,
                           List<DemoCar> cars) {
        String email = username + "@example.com";
        if (accountRepository.findByUsername(username).isPresent() || accountRepository.findByEmail(email).isPresent()) {
            return;
        }

        Customer customer = new Customer();
        customer.setName(name);
        customer.setSellerType(sellerType);
        customer.setPhone(phone);
        customer.setAddress(address);
        customerRepository.save(customer);

        Account account = new Account();
        account.setUsername(username);
        account.setEmail(email);
        account.setPassword(passwordEncoder.encode(DEMO_PASSWORD));
        account.setCustomer(customer);
        accountRepository.save(account);

        for (DemoCar demoCar : cars) {
            Car car = new Car();
            car.setBrand(demoCar.brand());
            car.setModel(demoCar.model());
            car.setYear(demoCar.year());
            car.setColor(demoCar.color());
            car.setPrice(new BigDecimal(demoCar.price()));
            car.setCurrency(demoCar.currency());
            car.setCustomer(customer);
            carRepository.save(car);
        }
    }

    private record DemoCar(String brand, String model, int year, String color, String price, Currency currency) {
    }
}
