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

The page covers everything the API does (admins also get an admin page, see [Admin](#admin)): sign up and
log in (with your username or email; you then land on
the home page, the same one visitors see), browse all cars with their sellers, open a seller's own page
(by clicking their name) with their public details and every car they sell, list, edit
and delete your cars, and, on one "Profile settings" page, edit the seller details buyers see, change your
login and password, or delete your seller profile or account. A flag switch in the top bar changes the
language between English and Macedonian, and a moon/sun switch next to it changes between the dark theme
(black, orange and red) and a light one (white and orange); both choices are remembered by the browser. It talks to the API below, logging in
with HTTP Basic auth; your username and password are kept for the browser tab until you log out or close it.

The source is in `frontend/`:

| Path | What's in it |
|---|---|
| `src/main.jsx`, `src/App.jsx` | Start-up and the list of pages (addresses look like `/#/cars`) |
| `src/pages/` | One component per page: cars for sale (with search), a car's own page, a seller's page, my listings, profile settings, login, sign-up |
| `src/components/` | Shared pieces: top bar, car card, car and profile forms, language and theme switches |
| `src/session/`, `src/api.js` | Logging in and calling the API |
| `src/photos.js` | Shrinks photos in the browser before they are uploaded |
| `src/i18n/` | English and Macedonian texts, and price, number and date formats |

Anyone can browse and search the cars and open a car's page; listing and changing cars needs an account.
The cars page shows the search box and the municipality filter, with the other filters behind "More filters"
and the sort order above the results.
Search filters are kept in the address (for example `/#/cars?brand=Audi&maxPrice=20000`), so a search can be
bookmarked or shared.

Every Maven build (`mvnw test`, `mvnw package`, `mvnw spring-boot:test-run` and so on) runs `npm install` and
`npm run build` in `frontend/`, which writes the finished page into `src/main/resources/static` (not kept in
git). Add `-Dskip.npm -Dskip.installnodenpm` to skip that when you only change Java code.

While working on the page, run the backend as above and, in `frontend/`, run `npm run dev` (needs Node.js
installed). Then open http://localhost:5173: changes show up instantly, and API calls go to the backend on
port 8080. If you run the app from IntelliJ, run a Maven build once first so the page exists.

## Admin

Admins can remove anyone's listing and block users who misuse the site. They get an **Admin** link in the top
bar, which opens a page with the numbers of accounts, sellers, listings and blocked accounts, and two lists,
each with a search box and page numbers:

- **Listings:** every car, blocked sellers' ones too, with a button to delete it with its photos.
- **Users:** every account, with buttons to block or unblock it. Admin accounts can't be blocked, so they
  have no buttons.

A blocked account can't log in; the page tells it "This account has been blocked". Its cars and seller page
disappear for everyone except admins: they are missing from the search, and their pages answer 404. Nothing is
deleted, so unblocking brings everything back. Every admin action is logged at `info` level with the admin's
username, for example `admin nikola blocked account ab12... (marko)`.

### Making the first admin

No part of the API can make someone an admin: signing up always creates a normal user, and account updates
never change the role. The first admin is made by hand in the database, for an account that already exists:

```sql
UPDATE account SET role = 'ADMIN' WHERE username = '...';
```

The new admin then reloads the page (or logs out and in again) to see the Admin link. To take the role away
again, set `role = 'USER'`: the server refuses that account's admin requests at once, and its admin page and
link disappear on the next reload or admin request. Further admins are made the same way.

- **Locally:** `LocalCarMarketApplication` prints the database's address when it starts, for example
  `Local database: jdbc:postgresql://localhost:54321/postgres (user postgres, no password)`. The port changes
  on every run. Connect to it with any PostgreSQL tool (IntelliJ's Database window, DBeaver or `psql`) while
  the app is running, and run the `UPDATE` there.
- **In production on Neon:** open the project in the Neon console, go to **SQL Editor**, pick the app's
  database and branch, and run the `UPDATE` there.

### Admin API

All under `/api/admin/`, for admins only: 401 when not logged in, 403 for everyone else. The lists take `q`,
`page` (from 0) and `size` (20 by default, at most 50), newest first, and answer with one page in the same
shape as `GET /api/cars`.

| Method | Path | What it does |
|---|---|---|
| GET | `/api/admin/accounts` | Every account: `username`, `email`, `role`, `blocked`, `customerId`, `sellerName`, `carCount` and `createdAt`. `q` matches the username, email or seller name |
| PUT | `/api/admin/accounts/{id}/block` | Block an account (409 for an admin account, the admin's own included) |
| PUT | `/api/admin/accounts/{id}/unblock` | Unblock an account |
| GET | `/api/admin/cars` | Every listing, blocked sellers' ones too, as in `GET /api/cars`, each with `sellerBlocked` (on the admin page: "Hidden: seller blocked"). `q` matches the brand, model, description or seller name |
| DELETE | `/api/admin/cars/{id}` | Delete anyone's listing with its photos |
| GET | `/api/admin/stats` | `accounts`, `sellers`, `listings` and `blockedAccounts` |

`GET /api/accounts/me` includes the account's `role` (`USER` or `ADMIN`).

## API

Reading cars, sellers and photos is open to everyone. Everything else, except sign-up, uses HTTP Basic auth
with your username or email, and your password.

| Method | Path | Who can call it | What it does |
|---|---|---|---|
| POST | `/api/accounts` | anyone | Sign up with `username` (which can't contain `@`), `email` and `password` |
| GET | `/api/accounts/me` | logged-in users | Your own account |
| GET, PUT, DELETE | `/api/accounts/{id}` | that account only | Read, change or delete your account. Deleting it also deletes your seller profile and cars |
| GET | `/api/customers/{id}` | anyone | One seller's profile |
| GET | `/api/customers` | logged-in users | All seller profiles (not public, so nobody can collect every seller's phone number at once) |
| POST | `/api/customers` | logged-in users | Create your seller profile: `name`, `sellerType` (`INDIVIDUAL` or `COMPANY`), and optionally `phone` and `city` (roughly where the seller is: `SKOPJE` or one of the municipalities outside Skopje, listed in `City.java`) |
| PUT, DELETE | `/api/customers/{id}` | the profile's owner | Change or delete your profile. Deleting it also deletes your cars |
| GET | `/api/cars` | anyone | Cars for sale, one page at a time, newest first; filter, sort and page with the query parameters below |
| GET | `/api/cars/{id}` | anyone | One car |
| POST | `/api/cars` | users with a seller profile | List a car with its photos: multipart form data with the car's fields (below) as JSON in a part named `car`, and one part named `files` per photo (at least one) |
| PUT | `/api/cars/{id}` | the car's seller | Change your listing: either the fields as JSON (photos stay as they are), or multipart form data like `POST`, with a `removePhotoIds` part for each photo to remove and `files` for new ones |
| DELETE | `/api/cars/{id}` | the car's seller | Delete your listing and its photos |
| POST | `/api/cars/{id}/photos` | the car's seller | Add photos: multipart form data, one part named `files` per photo |
| DELETE | `/api/cars/{id}/photos/{photoId}` | the car's seller | Remove a photo (not the car's last one) |
| GET | `/api/photos/{photoId}` | anyone | The photo itself |

**Car fields:** `brand`, `model`, `color`, `year`, `price`, `currency` (`EUR` or `MKD`), `mileage` (km),
`fuelType` (`PETROL`, `DIESEL`, `HYBRID`, `ELECTRIC` or `LPG`), `transmission` (`MANUAL` or `AUTOMATIC`) and
`municipality` (where the car is sold: one of the 80 municipalities of North Macedonia, such as `CENTAR`,
`BITOLA` or `OHRID`; the full list is in `Municipality.java`) are required; `engineSize` (cm³), `power` (hp)
and `description` are optional. Responses also include
`photoIds`, in display order (the first is the cover photo), and the seller's `customerId`, `sellerName` and
`sellerType`.

**Photos:** every car has at least one and at most 10; JPEG, PNG or WebP, at most 5 MB each. They are stored
in the database. Listing or changing a car together with its photos happens all at once: if anything is
rejected, nothing is saved.

**Search parameters** for `GET /api/cars`, all optional:

| Parameter | Meaning |
|---|---|
| `q` | Text found in the brand, model or description |
| `brand`, `fuelType`, `transmission`, `sellerType` | Exact match |
| `municipality` | Cars sold in this municipality; repeat it for several (the page's "City of Skopje" sends all ten of Skopje's) |
| `minPrice`, `maxPrice`, `priceCurrency` | Price range in `EUR` (the default) or `MKD`. Cars priced in the other currency are converted at 61.5 MKD per euro |
| `minYear`, `maxYear`, `maxMileage` | Year range and highest mileage |
| `sellerId` | Only this seller's cars |
| `sort` | `newest` (the default), `price-asc`, `price-desc`, `year-desc` or `mileage-asc`. Cars that tie are ordered newest first, then by id, so the order never changes between pages |
| `page` | Which page, counting from 0 (the default) |
| `size` | Cars per page: 20 by default, at most 50 (larger values are cut to 50) |

The answer is one page, with the totals for every page:

```json
{
  "items": [ ...up to 20 cars... ],
  "page": 0,
  "size": 20,
  "totalItems": 4873,
  "totalPages": 244
}
```

A page past the end has an empty `items` list rather than being an error. The web page counts pages from 1 in
its address (`/#/cars?fuelType=DIESEL&page=3`) and leaves `page` out on the first one.

Errors come back with the matching status: 400 for invalid input (with the failing fields listed),
401 when not logged in, 403 when changing something that isn't yours, 404 when it doesn't exist,
409 for a taken username or email, too many photos or removing a car's last photo, 413 for a photo or an
upload that is too large, and 415 for a file that isn't a supported image.

### Breaking API changes

Clients written for the earlier API need these changes:

- `GET /api/cars` returns one page (`items`, `page`, `size`, `totalItems`, `totalPages`) instead of a plain
  list of every car.
- `POST /api/cars` only takes multipart form data: the car as JSON in a part named `car` and at least one
  photo in parts named `files`.
- Seller profiles have a `city` instead of an `address`.
- `GET /api/customers`, the list of all sellers, needs a login; `GET /api/customers/{id}` stays public.

Usernames can no longer contain `@`. Accounts made before that rule keep theirs, and logging in with
something that contains `@` looks for a matching email first.
