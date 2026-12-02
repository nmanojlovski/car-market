package com.manojlovski.carmarket;

import com.manojlovski.carmarket.dto.response.AccountResponse;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.CustomerResponse;
import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.model.enums.City;
import com.manojlovski.carmarket.model.enums.Currency;
import com.manojlovski.carmarket.model.enums.FuelType;
import com.manojlovski.carmarket.model.enums.Municipality;
import com.manojlovski.carmarket.model.enums.SellerType;
import com.manojlovski.carmarket.model.enums.Transmission;
import com.manojlovski.carmarket.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;
import static org.springframework.http.HttpStatus.UNSUPPORTED_MEDIA_TYPE;

class CarMarketApiTest extends IntegrationTest {

    private static final String PASSWORD = "correct-horse";

    private record User(String username, String accountId) {
    }

    // One page of GET /api/cars
    private record CarPage(List<CarResponse> items, int page, int size, long totalItems, int totalPages) {
    }

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // The first bytes of a JPEG and a PNG file, which is all the server checks
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F'};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 13};
    private static final byte[] WEBP = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'};

    @Test
    void visitorsCanBrowseButNotChangeAnything() {
        User alice = signUp();
        String customerId = createCustomer(alice);
        String carId = createCar(alice, new BigDecimal("15000.00"));

        assertThat(rest.getForEntity("/api/cars", String.class).getStatusCode()).isEqualTo(OK);
        assertThat(rest.getForEntity("/api/cars/" + carId, String.class).getStatusCode()).isEqualTo(OK);
        assertThat(rest.getForEntity("/api/customers/" + customerId, String.class).getStatusCode()).isEqualTo(OK);
        assertThat(rest.getForEntity("/api/customers", String.class).getStatusCode())
                .as("the list of every seller and their phone").isEqualTo(UNAUTHORIZED);
        CarResponse car = rest.getForObject("/api/cars/" + carId, CarResponse.class);
        assertThat(car.getSellerName()).isEqualTo("Seller " + alice.username());
        assertThat(car.getSellerType()).isEqualTo(SellerType.INDIVIDUAL);

        assertThat(rest.postForEntity("/api/cars", carForm(carBody("Audi", new BigDecimal("1.00")), JPEG), String.class)
                .getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(rest.exchange("/api/cars/" + carId, DELETE, null, String.class).getStatusCode())
                .isEqualTo(UNAUTHORIZED);
        assertThat(postPhotos(rest, carId, JPEG).getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(rest.getForEntity("/api/accounts/me", String.class).getStatusCode()).isEqualTo(UNAUTHORIZED);
    }

    @Test
    void theWebPageLoadsWithoutLoggingIn() {
        ResponseEntity<String> page = rest.getForEntity("/", String.class);

        assertThat(page.getStatusCode()).isEqualTo(OK);
        assertThat(page.getBody()).contains("<title>Car Market</title>", "<div id=\"root\">");

        // The React build gives its script and stylesheet hashed names, so read them from the page
        Matcher assets = Pattern.compile("(?:src|href)=\"(/assets/[^\"]+)\"").matcher(page.getBody());
        int assetCount = 0;
        while (assets.find()) {
            assertThat(rest.getForEntity(assets.group(1), String.class).getStatusCode()).isEqualTo(OK);
            assetCount++;
        }
        assertThat(assetCount).as("script and stylesheet linked from the page").isGreaterThanOrEqualTo(2);
        assertThat(rest.getForEntity("/favicon.svg", String.class).getStatusCode()).isEqualTo(OK);
    }

    @Test
    void failedLoginFromThePageDoesNotTriggerTheBrowserLoginPopup() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Requested-With", "XMLHttpRequest");
        headers.setBasicAuth("nobody", "wrong-password");

        ResponseEntity<String> response = rest.exchange("/api/accounts/me", HttpMethod.GET,
                new HttpEntity<>(headers), String.class);

        assertThat(response.getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(response.getHeaders().containsKey(HttpHeaders.WWW_AUTHENTICATE)).isFalse();
    }

    @Test
    void usersCanLogInWithTheirUsernameOrEmail() {
        User alice = signUp();
        String email = alice.username() + "@example.com";

        for (String login : List.of(alice.username(), email, email.toUpperCase())) {
            ResponseEntity<AccountResponse> me = rest.withBasicAuth(login, PASSWORD)
                    .getForEntity("/api/accounts/me", AccountResponse.class);
            assertThat(me.getStatusCode()).as("logging in as " + login).isEqualTo(OK);
            assertThat(me.getBody().getUsername()).isEqualTo(alice.username());
        }
        assertThat(rest.withBasicAuth(email, "wrong-password").getForEntity("/api/accounts/me", String.class)
                .getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(rest.postForEntity("/api/accounts", accountBody("someone@example.com", "someone@example.com"),
                String.class).getStatusCode()).as("a username that looks like an email").isEqualTo(BAD_REQUEST);
    }

    @Test
    void invalidSignUpReturns400NotUnauthorized() {
        ResponseEntity<String> response = rest.postForEntity("/api/accounts",
                accountBody("", "not-an-email"), String.class);

        assertThat(response.getStatusCode()).isEqualTo(BAD_REQUEST);
    }

    @Test
    void duplicateUsernameOrEmailReturns409() {
        User alice = signUp();

        assertThat(rest.postForEntity("/api/accounts",
                accountBody(alice.username(), "new-" + alice.username() + "@example.com"), String.class)
                .getStatusCode()).isEqualTo(CONFLICT);
        assertThat(rest.postForEntity("/api/accounts",
                accountBody("new-" + alice.username(), alice.username() + "@example.com"), String.class)
                .getStatusCode()).isEqualTo(CONFLICT);
    }

    @Test
    void usersCanOnlySeeAndChangeTheirOwnAccount() {
        User alice = signUp();
        User bob = signUp();
        String aliceUrl = "/api/accounts/" + alice.accountId();

        assertThat(as(bob).getForEntity(aliceUrl, String.class).getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(send(bob, PUT, aliceUrl, accountBody(bob.username(), bob.username() + "@example.com")))
                .isEqualTo(FORBIDDEN);
        assertThat(send(bob, DELETE, aliceUrl, null)).isEqualTo(FORBIDDEN);

        AccountResponse me = as(alice).getForObject("/api/accounts/me", AccountResponse.class);
        assertThat(me.getId()).isEqualTo(alice.accountId());
        assertThat(me.getUsername()).isEqualTo(alice.username());
    }

    @Test
    void onlyTheSellerCanChangeOrDeleteACar() {
        User alice = signUp();
        createCustomer(alice);
        User bob = signUp();
        createCustomer(bob);
        String carUrl = "/api/cars/" + createCar(alice, new BigDecimal("15000.00"));

        assertThat(send(bob, PUT, carUrl, carBody("Hacked", new BigDecimal("1.00")))).isEqualTo(FORBIDDEN);
        assertThat(send(bob, DELETE, carUrl, null)).isEqualTo(FORBIDDEN);

        assertThat(send(alice, PUT, carUrl, carBody("BMW", new BigDecimal("14500.00")))).isEqualTo(OK);
        assertThat(as(bob).getForObject(carUrl, CarResponse.class).getBrand()).isEqualTo("BMW");
        assertThat(send(alice, DELETE, carUrl, null)).isEqualTo(OK);
        assertThat(as(alice).getForEntity(carUrl, String.class).getStatusCode()).isEqualTo(NOT_FOUND);
    }

    @Test
    void onlyTheOwnerCanChangeOrDeleteACustomerProfile() {
        User alice = signUp();
        String customerUrl = "/api/customers/" + createCustomer(alice);
        User bob = signUp();
        createCustomer(bob);

        assertThat(send(bob, PUT, customerUrl, customerBody("Taken over"))).isEqualTo(FORBIDDEN);
        assertThat(send(bob, DELETE, customerUrl, null)).isEqualTo(FORBIDDEN);

        assertThat(send(alice, PUT, customerUrl, customerBody("Alice Cars"))).isEqualTo(OK);
        assertThat(as(bob).getForObject(customerUrl, CustomerResponse.class).getName()).isEqualTo("Alice Cars");
    }

    @Test
    void listingACarNeedsACustomerProfileFirst() {
        User alice = signUp();

        assertThat(postCar(alice, carBody("Audi", new BigDecimal("9000.00")), JPEG)).isEqualTo(CONFLICT);
    }

    @Test
    void customerProfileWithoutCityOrPhoneIsAccepted() {
        User alice = signUp();

        assertThat(send(alice, POST, "/api/customers", Map.of("name", "Alice", "sellerType", "COMPANY")))
                .isEqualTo(CREATED);
    }

    @Test
    void sellersGiveTheirCityNotAnAddress() {
        User alice = signUp();
        String customerUrl = "/api/customers/" + createCustomer(alice);

        assertThat(send(alice, PUT, customerUrl, Map.of("name", "Alice", "sellerType", "INDIVIDUAL", "city", "BITOLA")))
                .isEqualTo(OK);
        assertThat(rest.getForObject(customerUrl, CustomerResponse.class).getCity()).isEqualTo(City.BITOLA);
        assertThat(send(alice, PUT, customerUrl, Map.of("name", "Alice", "sellerType", "INDIVIDUAL", "city", "SKOPJE")))
                .isEqualTo(OK);
        assertThat(rest.getForObject(customerUrl, CustomerResponse.class).getCity()).isEqualTo(City.SKOPJE);

        for (String notACity : List.of("KARPOS", "ATLANTIS", "Partizanska 12, Skopje")) {
            assertThat(send(alice, PUT, customerUrl, Map.of("name", "Alice", "sellerType", "INDIVIDUAL", "city", notACity)))
                    .as(notACity).isEqualTo(BAD_REQUEST);
        }
    }

    @Test
    void carsWithMissingOrInvalidFieldsAreRejected() {
        User alice = signUp();
        createCustomer(alice);

        assertThat(postCar(alice, Map.of("brand", "Audi", "model", "A4", "color", "Black"), JPEG))
                .isEqualTo(BAD_REQUEST);
        assertThat(postCar(alice, carBody("A".repeat(21), new BigDecimal("9000.00")), JPEG))
                .isEqualTo(BAD_REQUEST);
        assertThat(postCar(alice, carBody("Audi", new BigDecimal("-5.00")), JPEG))
                .isEqualTo(BAD_REQUEST);

        Map<String, Object> noCurrency = new HashMap<>(carBody("Audi", new BigDecimal("9000.00")));
        noCurrency.remove("currency");
        assertThat(postCar(alice, noCurrency, JPEG)).isEqualTo(BAD_REQUEST);

        Map<String, Object> unknownCurrency = new HashMap<>(carBody("Audi", new BigDecimal("9000.00")));
        unknownCurrency.put("currency", "USD");
        assertThat(postCar(alice, unknownCurrency, JPEG)).isEqualTo(BAD_REQUEST);
    }

    @Test
    void priceKeepsItsCents() {
        User alice = signUp();
        createCustomer(alice);
        String carId = createCar(alice, new BigDecimal("1234567.89"));

        CarResponse car = as(alice).getForObject("/api/cars/" + carId, CarResponse.class);

        assertThat(car.getPrice()).isEqualByComparingTo("1234567.89");
        assertThat(car.getCurrency()).isEqualTo(Currency.EUR);
    }

    @Test
    void carsCanBePricedInDenars() {
        User alice = signUp();
        createCustomer(alice);
        Map<String, Object> body = new HashMap<>(carBody("Opel", new BigDecimal("615000")));
        body.put("currency", "MKD");

        String carUrl = "/api/cars/" + createCar(alice, body);

        CarResponse car = as(alice).getForObject(carUrl, CarResponse.class);
        assertThat(car.getCurrency()).isEqualTo(Currency.MKD);
        assertThat(car.getPrice()).isEqualByComparingTo("615000");

        assertThat(send(alice, PUT, carUrl, carBody("Opel", new BigDecimal("10000")))).isEqualTo(OK);
        assertThat(as(alice).getForObject(carUrl, CarResponse.class).getCurrency()).isEqualTo(Currency.EUR);
    }

    @Test
    void carDetailsAreSavedAndTheMainOnesRequired() {
        User alice = signUp();
        createCustomer(alice);
        Map<String, Object> body = new HashMap<>(carBody("Toyota", new BigDecimal("14000")));
        body.putAll(Map.of("engineSize", 1490, "power", 116, "description", "  First owner, full service history  "));

        CarResponse car = as(alice).getForObject("/api/cars/" + createCar(alice, body), CarResponse.class);

        assertThat(car.getMileage()).isEqualTo(120_000);
        assertThat(car.getFuelType()).isEqualTo(FuelType.DIESEL);
        assertThat(car.getTransmission()).isEqualTo(Transmission.MANUAL);
        assertThat(car.getEngineSize()).isEqualTo(1490);
        assertThat(car.getPower()).isEqualTo(116);
        assertThat(car.getDescription()).isEqualTo("First owner, full service history");
        assertThat(car.getMunicipality()).isEqualTo(Municipality.CENTAR);
        assertThat(car.getPhotoIds()).hasSize(1);

        for (String required : List.of("mileage", "fuelType", "transmission", "municipality")) {
            Map<String, Object> missing = new HashMap<>(carBody("Toyota", new BigDecimal("14000")));
            missing.remove(required);
            assertThat(postCar(alice, missing, JPEG)).as("without " + required).isEqualTo(BAD_REQUEST);
        }
        Map<String, Object> negativeMileage = new HashMap<>(carBody("Toyota", new BigDecimal("14000")));
        negativeMileage.put("mileage", -1);
        assertThat(postCar(alice, negativeMileage, JPEG)).isEqualTo(BAD_REQUEST);
        Map<String, Object> unknownMunicipality = new HashMap<>(carBody("Toyota", new BigDecimal("14000")));
        unknownMunicipality.put("municipality", "ATLANTIS");
        assertThat(postCar(alice, unknownMunicipality, JPEG)).isEqualTo(BAD_REQUEST);
    }

    @Test
    void carsCanBeSearchedFilteredAndSorted() {
        User seller = signUp();
        String sellerId = createCustomer(seller);
        String audi = createCar(seller,
                searchCar("Audi", "A4", 2015, "15000", "EUR", 180_000, "DIESEL", "MANUAL", null, "BITOLA"));
        // 1,500,000 denars is about 24,390 euro
        String bmw = createCar(seller,
                searchCar("BMW", "320d", 2019, "1500000", "MKD", 90_000, "DIESEL", "AUTOMATIC", null, "KARPOS"));
        String toyota = createCar(seller,
                searchCar("Toyota", "Yaris", 2020, "14000", "EUR", 30_000, "HYBRID", "AUTOMATIC", "First owner", "CENTAR"));

        // Other tests add cars too, so only look at this seller's
        String mine = "/api/cars?sellerId=" + sellerId;
        assertThat(searchIds(mine)).as("newest first by default").containsExactly(toyota, bmw, audi);
        assertThat(searchIds(mine + "&brand=BMW")).containsExactly(bmw);
        assertThat(searchIds(mine + "&minPrice=20000&priceCurrency=EUR")).containsExactly(bmw);
        assertThat(searchIds(mine + "&maxPrice=1000000&priceCurrency=MKD")).containsExactlyInAnyOrder(audi, toyota);
        assertThat(searchIds(mine + "&minYear=2019&maxYear=2019")).containsExactly(bmw);
        assertThat(searchIds(mine + "&maxMileage=100000")).containsExactlyInAnyOrder(bmw, toyota);
        assertThat(searchIds(mine + "&fuelType=DIESEL&transmission=AUTOMATIC")).containsExactly(bmw);
        assertThat(searchIds(mine + "&q=owner")).as("matches the description").containsExactly(toyota);
        assertThat(searchIds(mine + "&q=YAR")).as("matches the model, ignoring case").containsExactly(toyota);
        assertThat(searchIds(mine + "&sellerType=COMPANY")).isEmpty();
        assertThat(searchIds(mine + "&municipality=BITOLA")).containsExactly(audi);
        assertThat(searchIds(mine + "&municipality=KARPOS&municipality=CENTAR"))
                .as("several municipalities, like all of Skopje").containsExactlyInAnyOrder(bmw, toyota);
        assertThat(searchIds(mine + "&municipality=OHRID")).isEmpty();
        assertThat(searchIds(mine + "&sort=price-asc")).containsExactly(toyota, audi, bmw);
        assertThat(searchIds(mine + "&sort=price-desc")).containsExactly(bmw, audi, toyota);
        assertThat(searchIds(mine + "&sort=mileage-asc")).containsExactly(toyota, bmw, audi);
        assertThat(searchIds(mine + "&sort=year-desc")).containsExactly(toyota, bmw, audi);
    }

    @Test
    void searchResultsComeInPages() {
        User seller = signUp();
        String sellerId = createCustomer(seller);
        // 23 cars of the same year at only three prices, so most of them tie when sorted
        List<String> prices = List.of("9000", "12000", "15000");
        for (int i = 0; i < 23; i++) {
            Map<String, Object> body = new HashMap<>(carBody("Audi", new BigDecimal(prices.get(i % 3))));
            body.put("fuelType", i < 8 ? "PETROL" : "DIESEL");
            createCar(seller, body);
        }
        String mine = "/api/cars?sellerId=" + sellerId;

        CarPage first = rest.getForObject(mine, CarPage.class);
        assertThat(first.items()).as("20 per page by default").hasSize(20);
        assertThat(first.page()).isZero();
        assertThat(first.size()).isEqualTo(20);
        assertThat(first.totalItems()).isEqualTo(23);
        assertThat(first.totalPages()).isEqualTo(2);
        CarPage second = rest.getForObject(mine + "&page=1", CarPage.class);
        assertThat(second.page()).isEqualTo(1);
        assertThat(second.items()).hasSize(3);

        // Going through the pages finds every car exactly once, in order, even where cars tie
        for (String sort : List.of("newest", "price-asc", "price-desc", "year-desc")) {
            List<CarResponse> all = new ArrayList<>();
            for (int page = 0; page < 5; page++) {
                all.addAll(rest.getForObject(mine + "&sort=" + sort + "&size=5&page=" + page, CarPage.class).items());
            }
            assertThat(all.stream().map(CarResponse::getId)).as(sort).hasSize(23).doesNotHaveDuplicates();
            if (sort.equals("price-asc")) {
                assertThat(all.stream().map(CarResponse::getPrice).toList()).isSortedAccordingTo(Comparator.naturalOrder());
            }
        }

        CarPage diesel = rest.getForObject(mine + "&fuelType=DIESEL&size=10&page=1", CarPage.class);
        assertThat(diesel.totalItems()).as("counts only the matching cars").isEqualTo(15);
        assertThat(diesel.totalPages()).isEqualTo(2);
        assertThat(diesel.items()).hasSize(5).allMatch(car -> car.getFuelType() == FuelType.DIESEL);

        CarPage pastTheEnd = rest.getForObject(mine + "&page=7", CarPage.class);
        assertThat(pastTheEnd.items()).isEmpty();
        assertThat(pastTheEnd.totalItems()).isEqualTo(23);

        CarPage tooMany = rest.getForObject("/api/cars?size=500", CarPage.class);
        assertThat(tooMany.size()).as("size is capped").isEqualTo(50);
        assertThat(tooMany.items()).hasSizeLessThanOrEqualTo(50);

        assertThat(rest.getForEntity(mine + "&page=-1", String.class).getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(rest.getForEntity(mine + "&size=0", String.class).getStatusCode()).isEqualTo(BAD_REQUEST);
    }

    @Test
    void accountsFromBeforeTheAtSignRuleKeepWorking() {
        User bob = signUp();
        String bobsEmail = bob.username() + "@example.com";
        String id = UUID.randomUUID().toString().substring(0, 8);
        // Usernames could contain "@" before; one of these old usernames is even Bob's email
        Account old = saveOldAccount("legacy-" + id + "@example.org", "legacy-" + id + "@example.com");
        saveOldAccount(bobsEmail, "clash-" + id + "@example.com");

        AccountResponse loggedIn = rest.withBasicAuth(bobsEmail, PASSWORD).getForObject("/api/accounts/me", AccountResponse.class);
        assertThat(loggedIn.getUsername()).as("an email is looked up as an email first").isEqualTo(bob.username());

        TestRestTemplate asOld = rest.withBasicAuth(old.getUsername(), PASSWORD);
        assertThat(asOld.getForEntity("/api/accounts/me", String.class).getStatusCode())
                .as("an old username still logs in").isEqualTo(OK);
        String oldUrl = "/api/accounts/" + old.getId();
        assertThat(asOld.exchange(oldUrl, PUT, new HttpEntity<>(accountBody(old.getUsername(), old.getEmail())), String.class)
                .getStatusCode()).as("keeping the old username").isEqualTo(OK);
        assertThat(asOld.exchange(oldUrl, PUT, new HttpEntity<>(accountBody("new-" + id + "@example.org", old.getEmail())),
                String.class).getStatusCode()).as("picking a new one with @").isEqualTo(BAD_REQUEST);
        assertThat(asOld.exchange(oldUrl, PUT, new HttpEntity<>(accountBody("renamed-" + id, old.getEmail())), String.class)
                .getStatusCode()).isEqualTo(OK);
    }

    @Test
    void sellersCanAddAndRemovePhotosThatAnyoneCanSee() {
        User alice = signUp();
        createCustomer(alice);
        String carId = createCar(alice, new BigDecimal("9000.00"));

        ResponseEntity<CarResponse> uploaded = uploadPhotos(alice, carId, PNG, WEBP);
        assertThat(uploaded.getStatusCode()).isEqualTo(OK);
        List<String> photoIds = uploaded.getBody().getPhotoIds();
        assertThat(photoIds).as("the one it was listed with, then the two new ones").hasSize(3);

        ResponseEntity<byte[]> photo = rest.getForEntity("/api/photos/" + photoIds.get(0), byte[].class);
        assertThat(photo.getStatusCode()).isEqualTo(OK);
        assertThat(photo.getHeaders().getContentType()).isEqualTo(MediaType.IMAGE_JPEG);
        assertThat(photo.getBody()).isEqualTo(JPEG);
        assertThat(rest.getForObject("/api/photos/" + photoIds.get(1), byte[].class)).isEqualTo(PNG);
        assertThat(rest.getForObject("/api/cars/" + carId, CarResponse.class).getPhotoIds())
                .containsExactlyElementsOf(photoIds);

        assertThat(send(alice, DELETE, "/api/cars/" + carId + "/photos/" + photoIds.get(0), null)).isEqualTo(OK);
        assertThat(rest.getForObject("/api/cars/" + carId, CarResponse.class).getPhotoIds())
                .containsExactly(photoIds.get(1), photoIds.get(2));
        assertThat(rest.getForEntity("/api/photos/" + photoIds.get(0), String.class).getStatusCode())
                .isEqualTo(NOT_FOUND);

        assertThat(send(alice, DELETE, "/api/cars/" + carId, null)).isEqualTo(OK);
        assertThat(rest.getForEntity("/api/photos/" + photoIds.get(1), String.class).getStatusCode())
                .as("deleted along with the car").isEqualTo(NOT_FOUND);
    }

    @Test
    void aCarCannotBeListedOrLeftWithoutAPhoto() {
        User alice = signUp();
        createCustomer(alice);

        assertThat(postCar(alice, carBody("Audi", new BigDecimal("9000.00")))).as("no photo").isEqualTo(BAD_REQUEST);
        assertThat(send(alice, POST, "/api/cars", carBody("Audi", new BigDecimal("9000.00"))))
                .as("details only, as JSON").isEqualTo(UNSUPPORTED_MEDIA_TYPE);

        String carUrl = "/api/cars/" + createCar(alice, new BigDecimal("9000.00"));
        String onlyPhoto = as(alice).getForObject(carUrl, CarResponse.class).getPhotoIds().getFirst();
        assertThat(send(alice, DELETE, carUrl + "/photos/" + onlyPhoto, null)).as("its last photo").isEqualTo(CONFLICT);
        assertThat(putCar(alice, carUrl, carBody("Audi", new BigDecimal("8500.00")), List.of(onlyPhoto)))
                .as("removing the last photo while editing").isEqualTo(CONFLICT);
        assertThat(as(alice).getForObject(carUrl, CarResponse.class).getPrice())
                .as("nothing saved when the edit is refused").isEqualByComparingTo("9000.00");

        // Swapping the only photo for another works, since the car is never left without one
        assertThat(putCar(alice, carUrl, carBody("Audi", new BigDecimal("8500.00")), List.of(onlyPhoto), PNG))
                .isEqualTo(OK);
        CarResponse car = as(alice).getForObject(carUrl, CarResponse.class);
        assertThat(car.getPrice()).isEqualByComparingTo("8500.00");
        assertThat(car.getPhotoIds()).hasSize(1).doesNotContain(onlyPhoto);
        assertThat(rest.getForObject("/api/photos/" + car.getPhotoIds().getFirst(), byte[].class)).isEqualTo(PNG);
    }

    @Test
    void photoUploadsAreChecked() {
        User alice = signUp();
        createCustomer(alice);
        String carId = createCar(alice, new BigDecimal("9000.00"));
        User bob = signUp();
        createCustomer(bob);

        assertThat(uploadPhotos(bob, carId, JPEG).getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(uploadPhotos(alice, carId, "not an image".getBytes()).getStatusCode())
                .isEqualTo(UNSUPPORTED_MEDIA_TYPE);
        assertThat(postCar(alice, carBody("Audi", new BigDecimal("9000.00")), "not an image".getBytes()))
                .as("listing a car with a file that isn't an image").isEqualTo(UNSUPPORTED_MEDIA_TYPE);

        byte[][] ninePhotos = new byte[9][];
        Arrays.fill(ninePhotos, JPEG);
        assertThat(uploadPhotos(alice, carId, ninePhotos).getStatusCode()).as("10 with the first").isEqualTo(OK);
        assertThat(uploadPhotos(alice, carId, JPEG).getStatusCode()).as("an 11th photo").isEqualTo(CONFLICT);
    }

    @Test
    void deletingACustomerProfileDeletesItsCarsButKeepsTheAccount() {
        User alice = signUp();
        String customerId = createCustomer(alice);
        String carId = createCar(alice, new BigDecimal("9999.99"));

        assertThat(send(alice, DELETE, "/api/customers/" + customerId, null)).isEqualTo(OK);

        assertThat(as(alice).getForEntity("/api/cars/" + carId, String.class).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(as(alice).getForEntity("/api/cars", String.class).getStatusCode()).isEqualTo(OK);
        assertThat(as(alice).getForObject("/api/accounts/me", AccountResponse.class).getCustomerId()).isNull();
        createCustomer(alice);
    }

    @Test
    void deletingAnAccountDeletesItsProfileAndCars() {
        User alice = signUp();
        String customerId = createCustomer(alice);
        String carId = createCar(alice, new BigDecimal("9999.99"));
        User bob = signUp();

        assertThat(send(alice, DELETE, "/api/accounts/" + alice.accountId(), null)).isEqualTo(OK);

        assertThat(as(bob).getForEntity("/api/customers/" + customerId, String.class).getStatusCode())
                .isEqualTo(NOT_FOUND);
        assertThat(as(bob).getForEntity("/api/cars/" + carId, String.class).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(as(alice).getForEntity("/api/accounts/me", String.class).getStatusCode()).isEqualTo(UNAUTHORIZED);
    }

    private User signUp() {
        String username = "user-" + UUID.randomUUID().toString().substring(0, 8);
        ResponseEntity<AccountResponse> response = rest.postForEntity("/api/accounts",
                accountBody(username, username + "@example.com"), AccountResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(CREATED);
        return new User(username, response.getBody().getId());
    }

    private String createCustomer(User user) {
        ResponseEntity<CustomerResponse> response = as(user).postForEntity("/api/customers",
                customerBody("Seller " + user.username()), CustomerResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(CREATED);
        return response.getBody().getId();
    }

    private String createCar(User user, BigDecimal price) {
        return createCar(user, carBody("Audi", price));
    }

    // Lists a car with one photo and returns its id
    private String createCar(User user, Map<String, Object> body) {
        ResponseEntity<CarResponse> response = as(user).postForEntity("/api/cars", carForm(body, JPEG), CarResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(CREATED);
        return response.getBody().getId();
    }

    private HttpStatusCode postCar(User user, Map<String, Object> body, byte[]... images) {
        return as(user).postForEntity("/api/cars", carForm(body, images), String.class).getStatusCode();
    }

    private HttpStatusCode putCar(User user, String carUrl, Map<String, Object> body, List<String> removePhotoIds,
                                  byte[]... images) {
        HttpEntity<MultiValueMap<String, Object>> form = carForm(body, images);
        removePhotoIds.forEach(photoId -> form.getBody().add("removePhotoIds", photoId));
        return as(user).exchange(carUrl, PUT, form, String.class).getStatusCode();
    }

    // The car's details as JSON in the part "car" and its photos in parts named "files", as the web page sends them
    private static HttpEntity<MultiValueMap<String, Object>> carForm(Map<String, Object> car, byte[]... images) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        HttpHeaders jsonPart = new HttpHeaders();
        jsonPart.setContentType(MediaType.APPLICATION_JSON);
        body.add("car", new HttpEntity<>(car, jsonPart));
        addFiles(body, images);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        return new HttpEntity<>(body, headers);
    }

    private HttpStatusCode send(User user, HttpMethod method, String url, Object body) {
        return as(user).exchange(url, method, new HttpEntity<>(body), String.class).getStatusCode();
    }

    private TestRestTemplate as(User user) {
        return rest.withBasicAuth(user.username(), PASSWORD);
    }

    private static Map<String, Object> accountBody(String username, String email) {
        return Map.of("username", username, "email", email, "password", PASSWORD);
    }

    private static Map<String, Object> customerBody(String name) {
        return Map.of("name", name, "sellerType", "INDIVIDUAL");
    }

    private static Map<String, Object> carBody(String brand, BigDecimal price) {
        return Map.of("brand", brand, "model", "A4", "color", "Black", "year", 2019, "price", price, "currency", "EUR",
                "mileage", 120_000, "fuelType", "DIESEL", "transmission", "MANUAL", "municipality", "CENTAR");
    }

    private static Map<String, Object> searchCar(String brand, String model, int year, String price, String currency,
                                                 int mileage, String fuelType, String transmission, String description,
                                                 String municipality) {
        Map<String, Object> body = new HashMap<>(Map.of("brand", brand, "model", model, "color", "Blue", "year", year,
                "price", new BigDecimal(price), "currency", currency, "mileage", mileage, "fuelType", fuelType,
                "transmission", transmission, "municipality", municipality));
        body.put("description", description);
        return body;
    }

    // The ids of the cars a visitor (not logged in) finds at this address, in the order returned
    private List<String> searchIds(String url) {
        return rest.getForObject(url, CarPage.class).items().stream().map(CarResponse::getId).toList();
    }

    // An account as it could be made before usernames had to be free of "@", straight in the database
    private Account saveOldAccount(String username, String email) {
        Account account = new Account();
        account.setUsername(username);
        account.setEmail(email);
        account.setPassword(passwordEncoder.encode(PASSWORD));
        return accountRepository.save(account);
    }

    private ResponseEntity<CarResponse> uploadPhotos(User user, String carId, byte[]... images) {
        return postPhotos(as(user), carId, images);
    }

    private static ResponseEntity<CarResponse> postPhotos(TestRestTemplate template, String carId, byte[]... images) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        addFiles(body, images);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        return template.postForEntity("/api/cars/" + carId + "/photos", new HttpEntity<>(body, headers), CarResponse.class);
    }

    private static void addFiles(MultiValueMap<String, Object> body, byte[]... images) {
        for (int i = 0; i < images.length; i++) {
            String filename = "photo-" + i;
            body.add("files", new ByteArrayResource(images[i]) {
                @Override
                public String getFilename() {
                    return filename;
                }
            });
        }
    }
}
