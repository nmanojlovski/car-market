# Car Market

A car marketplace: people sign up, create a seller profile and list cars for sale.
It is a Spring Boot 3.4 REST API (Java 21, PostgreSQL, Flyway) with a React 19 front end (Vite),
in English and Macedonian.

## Running it on your computer

You only need Java 21. The Maven build downloads its own Node.js to build the React page, and
`LocalCarMarketApplication` starts the app together with its own embedded PostgreSQL, so there is no
database to install either:

- **From IntelliJ:** open `src/test/java/com/manojlovski/carmarket/LocalCarMarketApplication.java` and click Run.
- **From a terminal:** `./mvnw spring-boot:test-run` (needs `JAVA_HOME` pointing at a Java 21 JDK).

Then open http://localhost:8080. Your data is kept in the `.local-db` folder between runs; delete that
folder to start over with an empty database.

Local runs also add two demo sellers with six cars, so the market isn't empty. They are only added when
their usernames are free, and never touch your own data. Their login is in
`src/test/java/com/manojlovski/carmarket/DemoData.java`. Tests don't use this data.

### Against your own PostgreSQL

Create a database named `car-market` and run `./mvnw spring-boot:run`. By default the app connects to
`localhost:5432` as `postgres` / `postgres`. To use a different database, set `POSTGRES_DB_URL`,
`POSTGRES_USERNAME` and `POSTGRES_PASSWORD`. Flyway creates and updates the tables on startup.

## Tests

The tests start their own embedded PostgreSQL, so they need no database or Docker:

```
./mvnw test
```

On Windows, use `mvnw.cmd` instead of `./mvnw`.

## Web page (React)

The page covers everything the API does: sign up and log in, browse all cars with their sellers, create and
edit your seller profile, list, edit and delete your cars, and change or delete your account. A flag switch
in the top bar changes the language between English and Macedonian. It talks to the API below, logging in
with HTTP Basic auth; your username and password are kept for the browser tab until you log out or close it.

The source is in `frontend/`:

| Path | What's in it |
|---|---|
| `src/main.jsx`, `src/App.jsx` | Start-up and the list of pages (addresses look like `/#/cars`) |
| `src/pages/` | One component per page: cars for sale, my listings, profile, account, login, sign-up |
| `src/components/` | Shared pieces: top bar, car card, car and profile forms, language switch |
| `src/session/`, `src/api.js` | Logging in and calling the API |
| `src/i18n/` | English and Macedonian texts, and price and date formats |

Every Maven build (`mvnw test`, `mvnw package`, `mvnw spring-boot:test-run` and so on) runs `npm install` and
`npm run build` in `frontend/`, which writes the finished page into `src/main/resources/static` (not kept in
git). Add `-Dskip.npm -Dskip.installnodenpm` to skip that when you only change Java code.

While working on the page, run the backend as above and, in `frontend/`, run `npm run dev` (needs Node.js
installed). Then open http://localhost:5173: changes show up instantly, and API calls go to the backend on
port 8080. If you run the app from IntelliJ, run a Maven build once first so the page exists.

## API

Every endpoint except sign-up uses HTTP Basic auth with your username and password.

| Method | Path | Who can call it | What it does |
|---|---|---|---|
| POST | `/api/accounts` | anyone | Sign up with `username`, `email` and `password` |
| GET | `/api/accounts/me` | logged-in users | Your own account |
| GET, PUT, DELETE | `/api/accounts/{id}` | that account only | Read, change or delete your account. Deleting it also deletes your seller profile and cars |
| GET | `/api/customers`, `/api/customers/{id}` | logged-in users | Seller profiles |
| POST | `/api/customers` | logged-in users | Create your seller profile: `name`, `sellerType` (`INDIVIDUAL` or `COMPANY`), and optionally `address` and `phone` |
| PUT, DELETE | `/api/customers/{id}` | the profile's owner | Change or delete your profile. Deleting it also deletes your cars |
| GET | `/api/cars`, `/api/cars/{id}` | logged-in users | Cars for sale |
| POST | `/api/cars` | users with a seller profile | List a car: `brand`, `model`, `color`, `year`, `price`, `currency` (`EUR` or `MKD`) |
| PUT, DELETE | `/api/cars/{id}` | the car's seller | Change or delete your listing |

Errors come back with the matching status: 400 for invalid input (with the failing fields listed),
401 when not logged in, 403 when changing something that isn't yours, 404 when it doesn't exist,
and 409 for a taken username or email.
