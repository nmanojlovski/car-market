# Car Market

A car marketplace: people sign up, create a seller profile and list cars for sale.
It is a Spring Boot 3.4 REST API (Java 21, PostgreSQL, Flyway) with a React 19 front end (Vite),
in Macedonian, English and Albanian.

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

### On GitHub

Every pull request and every push to `master` builds the web page and the API and runs all the tests
(`.github/workflows/tests.yml`, the same as `./mvnw verify`). The result shows on the pull request as ✅ or ❌,
with the details under the **Actions** tab; when tests fail, their reports are kept there as `test-reports`.

To make GitHub refuse to merge a pull request whose tests fail: **Settings → Branches → Add branch ruleset**
(or **Add rule**) for `master`, turn on **Require status checks to pass**, and pick the **test** check.

## Web page (React)

The page covers everything the API does (admins also get an admin page, see [Admin](#admin)): sign up and
log in (with your username or email; you then land on
the home page, the same one visitors see), browse all cars with their sellers, open a seller's own page
(by clicking their name) with their public details and every car they sell, list, edit
and delete your cars, and, on one "Profile settings" page, edit the seller details buyers see (a company can
also add its logo, see [Company logos](#company-logos)), change your username and password, or delete your
seller profile or account. New accounts confirm their email first, and a
forgotten password can be replaced by email (see [Email](#email)). Wherever a new password is chosen (signing
up, the settings and the new-password page), it is typed twice, and its rules are listed under it: while typing,
each turns into what is still missing ("3 more characters needed", "Missing a digit") or gets a tick (see
[Passwords](#passwords)). Changing the username or password in the settings asks for the current password. The
page starts in Macedonian with the light theme (white and orange). A flag switch in the top bar changes the
language to English or Albanian (Albanian writes prices like Macedonian, "9.000 €" and "553.500 den.", and names
municipalities in Albanian: Shkup, Tetovë, Manastir), and a moon/sun switch next to it changes to the dark theme
(black, orange and red); both choices are remembered by the browser. It talks to the API below, and stays logged
in with a cookie, for 30 days with "Remember me" (see [Staying logged in](#staying-logged-in)).

The source is in `frontend/`:

| Path | What's in it |
|---|---|
| `src/main.jsx`, `src/App.jsx` | Start-up and the list of pages (see [Addresses and search engines](#addresses-and-search-engines)) |
| `src/paths.js` | The addresses of car and seller pages |
| `src/pages/` | One component per page: cars for sale (with search), a car's own page, a seller's page, my listings, profile settings, login, sign-up |
| `src/components/` | Shared pieces: top bar, car card, car and profile forms, language and theme switches |
| `src/session/`, `src/api.js` | Logging in and calling the API |
| `src/photos.js` | Shrinks photos and company logos in the browser before they are uploaded |
| `src/i18n/` | Macedonian, English and Albanian texts, and price, number and date formats |

Anyone can browse and search the cars and open a car's page; listing and changing cars needs an account.
The cars page shows the search box and the municipality filter, with the other filters behind "More filters"
and the sort order above the results.
Every price (on the cards, a car's page, the listing form's preview and the admin page) shows, under it in
smaller grey type, about the same amount in the other currency: "9.000 €" over "≈ 553.500 ден.", and the
other way round. It uses the same 61.5 denars per euro as the price filter (`MKD_PER_EUR` in
`src/constants.js`, `Currency.java` on the backend) and rounds to whole euros or denars.
Search filters are kept in the address (for example `/cars?brand=Audi&maxPrice=20000`), so a search can be
bookmarked or shared.

Every Maven build (`mvnw test`, `mvnw package`, `mvnw spring-boot:test-run` and so on) runs `npm install` and
`npm run build` in `frontend/`, which writes the finished page into `src/main/resources/static` (not kept in
git). Add `-Dskip.npm -Dskip.installnodenpm` to skip that when you only change Java code.

While working on the page, run the backend as above and, in `frontend/`, run `npm run dev` (needs Node.js
installed). Then open http://localhost:5173: changes show up instantly, and API calls go to the backend on
port 8080. If you run the app from IntelliJ, run a Maven build once first so the page exists.

## Addresses and search engines

Every page has an address of its own, without a `#`, so search engines can find and show each car:

| Address | Page |
|---|---|
| `/` | Home |
| `/cars?brand=Audi&page=2` | Cars for sale, with the search in the address |
| `/cars/volkswagen-golf-7-2018-<id>` | One car |
| `/sellers/auto-plus-<id>` | One seller |
| `/login`, `/signup`, `/my-cars`, `/settings`, `/admin` | Pages for your own account |

The words in a car's address come from its brand, model and year, and in a seller's from their name
(Cyrillic is written in Latin letters: "Ауто Плус" becomes `auto-plus`). Only the id at the end finds the car,
so an address with old words (the seller changed the model) or none at all still works: the server sends it on
to the current address with 301, and the page does the same for links followed inside it. Links from before,
with `/#/` (like `/#/cars/<id>`), also still work: the page moves to the same address without the `#`.

Spring Boot answers each of these addresses with the web page (`WebPageController`), with a head written for
that page: its title and description, the canonical address, and link preview tags (Open Graph) with the
car's first photo for Facebook, Viber and the like. A car's page also describes the car in
[schema.org](https://schema.org/Car) terms, so search engines can show its price and details in their results.
The texts are in Macedonian, the main language, unless the browser asks for English or Albanian first. The page itself is in Macedonian until someone picks another language with the flag switch (the choice is remembered).

- Pages for your own account are marked `noindex`, so search engines leave them out.
- A car or seller that doesn't exist, or whose seller is blocked, answers 404 with `noindex`, so search
  engines drop it. So does any other address the site doesn't have; the page then shows "not found".
- `/sitemap.xml` lists the home page, the cars page, and every car and seller visitors can see, with the date
  each last changed. `/robots.txt` points search engines to it and keeps them out of the account pages.
- Everything under `/` that is only read (`GET`) is open to everyone; `/api` and `/actuator` keep their own rules.

Set `PUBLIC_URL` to the site's address as visitors see it, for example `https://carmarket.mk`. The canonical
addresses, the sitemap and the link previews use it. Without it, each request's own address is used, which
is right when you run the app on your computer, but not behind a proxy or load balancer.

Once the site is online, add it to [Google Search Console](https://search.google.com/search-console) and
[Bing Webmaster Tools](https://www.bing.com/webmasters) and submit `https://<your site>/sitemap.xml` there.
That needs proving you own the domain, so it is a step for the site's owner.

While working on the page with `npm run dev`, the addresses work the same, but the head is the plain one from
`frontend/index.html`: the server writes the page's own head only when it serves the page itself.

## Photo sizes

Photos are made smaller twice, so the market loads fast:

- **When uploading on the web page,** the browser redraws each photo at most 1600 pixels on its longest side and
  saves it as a JPEG (`frontend/src/photos.js`), usually 150-400 KB.
- **For the lists,** the server keeps a second, small JPEG of each photo (at most 640 pixels on the longest side,
  usually 30-60 KB), each photo's `thumbnailUrl` (see [Photos and logos](#photos-and-logos)). The car cards, the
  little pictures under a car's big photo, the photo tiles in the listing form and the admin lists use it; the big
  photo on a car's page, and the preview that Viber and Facebook show, use the full one (`url`). The thumbnail is
  made when a photo is uploaded.
- For a photo that is small already (or one Java can't read, such as WebP), `thumbnailUrl` is the photo itself.
  A picture with more than 40 million pixels is not opened at all, since a small file can hold a huge picture
  and opening it could use all the server's memory.

Photos sent straight to the API (not through the web page) are not shrunk, only limited to 5 MB each; their
thumbnails are made as above. A photo whose orientation is only in its EXIF tag, not in its pixels, may have a
thumbnail that is turned differently from the photo.

## Photos and logos

Car photos, their thumbnails and company logos are files, not database rows: the database only keeps where each
one is (its key, such as `cars/{carId}/{name}.jpg`), and browsers load them from there, not through the API.

- **In production: Cloudflare R2.** Set all five: `R2_ENDPOINT` (`https://<account id>.r2.cloudflarestorage.com`),
  `R2_ACCESS_KEY_ID`, `R2_SECRET_ACCESS_KEY` (an API token allowed to read and write only this bucket),
  `R2_BUCKET` and `R2_PUBLIC_URL`, the bucket's public address (its custom domain, e.g. `https://photos.mycars.mk`;
  R2's `r2.dev` address is rate-limited and only for trying things). Setting some but not all stops the app from
  starting.
- **Otherwise: a folder,** `.local-images` (or `IMAGES_FOLDER`), served by the app at `/images/...`. That is how
  it runs locally and in the tests, with nothing to set up. Not for Render, whose disk is wiped with every deploy.

How it works (`com.manojlovski.carmarket.images`):

- Uploads still go through the API, which checks each file is a real JPEG, PNG or WebP, makes the thumbnail and
  stores both. Every file gets a new key and never changes, so it is served with `Cache-Control: public,
  max-age=31536000, s-maxage=86400, immutable`: browsers keep it a year, Cloudflare's own cache a day, so a deleted
  photo stops being served within a day.
- The storage isn't part of a database transaction, so `ImageFiles` keeps the two in step: a file is stored right
  away and deleted again if the change is then refused; a file is deleted only once the delete has been saved.
  Deleting a photo, a car, a seller profile or an account deletes their files too.
- `ImageCleanup` deletes, once a day, any file no photo or logo points to that is older than a day (left behind if
  the app stopped halfway, or the storage couldn't be reached to delete it).
- Each car comes with `photos`: `id`, `url` and `thumbnailUrl` for each, in display order. Logos are `logoUrl` on a
  seller profile and `sellerLogoUrl` on a car.
- The addresses used before, `/api/photos/{id}`, `/api/photos/{id}/thumbnail` and `/api/customers/{id}/logo`,
  still work for links already shared: they send the browser on to the file.

Migrations: `V17__add_image_keys.sql` adds the key columns, `CopyImagesToStorage.java` (V18, a Java migration,
since it needs the storage) copies every image that was in the database into the storage, making the thumbnails
photos from before thumbnails existed didn't have, and `V19__drop_images_from_database.sql` drops the old columns
and the `customer_logo` table. Copying them is a one-way move: keep a backup of the database from before.

## Sharing

A car's page and a seller's page have a **Copy link** button, to paste into Viber, Facebook, a message or anywhere
else. It uses no Facebook or Viber script, so nothing is sent to anyone and the privacy texts need no change.

The preview that chat apps and Facebook show for the pasted link (title, description, photo) is read by them from
the page's own tags (see "Addresses and search engines"). That only works on a real, public address: not on
`localhost`, and with `PUBLIC_URL` set so the photo's address is complete. After changing a car's photo or price,
Facebook keeps showing the old preview until it is refreshed in its Sharing Debugger.

## Favorites

A logged-in user can save cars to look at later: the heart on a car card, or "Save" on the car's own page. The
saved cars are on the **Favorites** page (`/favorites`, in the top bar and the footer), newest saved first, 20 a
page. A visitor who isn't logged in who clicks a heart is asked to log in. Your own cars have no heart. A saved
car doesn't need a confirmed email.

- API, all of it needing a login (nobody can see anyone else's list): `GET /api/favorites?page=0` (the cars, like
  the car list), `GET /api/favorites/ids` (just the ids, for the hearts), `PUT /api/favorites/{carId}` (save;
  saving a saved car again is fine, and 404 for a car that doesn't exist or whose seller is blocked) and
  `DELETE /api/favorites/{carId}` (remove; also fine if it wasn't saved). Migration `V13__add_favorites.sql`.
- A saved car goes away with the car, and all saved cars with the account. The cars of a blocked seller are left
  out of the list (they come back if the seller is unblocked).
- The page `/favorites` is `noindex` and in `robots.txt`'s `Disallow` list, like the other pages for your own account.

## Seller location

A seller can optionally put a pin on a map ("Location on the map" in the profile settings). Search for a street,
place or business by name, or click the map, and drag the marker to adjust it; "Remove location" takes it off. With no pin, the seller's public page shows no map. With
one, it shows a small read-only map with a marker in the seller's contact box that visitors can zoom and drag
(no street view or routes). A button on the map enlarges it over the page, and closes it again (button or Escape).

- The location is two optional numbers on the seller profile, `latitude` (-90 to 90) and `longitude` (-180 to 180),
  in `POST /api/customers`, `PUT /api/customers/{id}` and every seller response. Both or neither: one without the
  other is a 400. Sending `null`s (or leaving them out) removes the pin. They are rounded to 5 decimals (about a
  metre). Migration `V11__add_customer_location.sql`.
- The pin is **public**, like the rest of the seller page, so the form asks sellers to mark their business
  premises rather than a home address. The profile otherwise only ever holds a city.
- The map is [Leaflet](https://leafletjs.com) with [OpenStreetMap](https://www.openstreetmap.org/copyright) tiles.
  Both are free, and the "© OpenStreetMap contributors" credit on the map must stay. OpenStreetMap's own tile
  server is for light use (see its [tile usage policy](https://operations.osmfoundation.org/policies/tiles/));
  once the site has real traffic, change the tile address in `frontend/src/components/LocationMap.jsx` to a tile
  provider you have an account with.
- The search box uses OpenStreetMap's free [Nominatim](https://nominatim.org/release-docs/latest/api/Search/)
  search, called from the browser and limited to Macedonia. Its
  [usage policy](https://operations.osmfoundation.org/policies/nominatim/) allows about one request a second and
  no search-as-you-type, so a search runs only when "Search" or Enter is pressed, one at a time. A busy site should
  use its own geocoder or a paid one instead.
- Leaflet is only downloaded by pages that show a map (it is a separate file in the build). The mouse wheel zooms
  the map only after it has been clicked, so scrolling the page never gets stuck on it.

## Terms of Use and Privacy Policy

**************************************************************************************************
****** THE TEXTS ARE DRAFTS. NO LAWYER HAS CHECKED THEM. DON'T GO LIVE BEFORE THEY ARE FINAL. ******
**************************************************************************************************

The pages `/terms` and `/privacy` (in Macedonian, English and Albanian), linked from the footer and from the sign-up form,
are written in `frontend/src/legalTexts.js`. Everything between six asterisks (`******`) in that file is missing or
must be checked: the owner's real name, address and email, the legal basis for each use of data, how long data and
logs are kept, the hosting company, the court, whether a cookie banner or a data protection officer is needed. The
pages show those parts in yellow, under a warning banner. To find them all: `grep -rn '\*\*\*\*\*\*' frontend/src`.

- Signing up needs the "I agree" box (`termsAccepted: true` in `POST /api/accounts`, otherwise 400). The account
  keeps when that happened and which version (`account.terms_accepted_at`, `account.terms_version`, migration
  `V12__add_terms_acceptance.sql`). Accounts made before this have neither.
- While the texts are drafts the two pages are `noindex` and in `robots.txt`'s `Disallow` list.
- When the final texts are approved: put them in `legalTexts.js`, remove the warning banner in
  `pages/LegalPage.jsx`, change `AccountServiceImpl.TERMS_VERSION`, and take `/terms` and `/privacy` out of the
  `noindex` list (`WebPageController`) and out of `robots.txt` (`SitemapController`).

## Admin

Admins can remove anyone's listing or photo, block users who misuse the site, and handle what users report
(see [Reports](#reports)). They get an **Admin** link in the top bar, which opens a page with the numbers of
accounts, sellers, listings, blocked accounts and open reports, and three lists with page numbers:

- **Listings:** every car, blocked sellers' ones too, with a button to delete it with its photos,
  **Photos (N)**, which shows its photos with an × on each to delete one an admin finds inappropriate, and the
  switches **Orange card** and **Priority** (see [Highlighted and sponsored listings](#highlighted-and-sponsored-listings)).
- **Users:** every account, with buttons to block or unblock it. Admin accounts can't be blocked, so they
  have no buttons.
- **Reports:** see [Reports](#reports) below.

A blocked account can't log in; the page tells it "This account has been blocked". Its cars and seller page
disappear for everyone except admins: they are missing from the search, and their pages answer 404. Nothing is
deleted, so unblocking brings everything back. Every admin action is logged at `info` level with the admin's
username, for example `admin nikola blocked account ab12... (marko)`.

### Highlighted and sponsored listings

Sellers can turn these on for their own listings, 30 days at a time (see [Promoting a listing](#promoting-a-listing)),
and admins can give any listing either or both of them for good, and take them away again; the seller's own changes
keep them:

- **Orange card** (`highlighted`): the listing's card is tinted a strong orange, with a thick orange border
  and an orange glow, wherever cards are shown, so it stands out from the rest. Pointing at any other card only
  makes it a little bigger.
- **Priority** (`sponsored` in the API): the card says **Priority** at the photo's bottom left (the heart for
  favorites has the top right), and the listing is shown:
  - **On the home page**, which shows only priority listings (up to 6; the section is left out while there are
    none), from `GET /api/cars?priority=true`.
  - **In searches, in the first of every ten places** (1st, 11th, 21st...), whatever the sort order. Those that
    match the search come first; once they run out, priority listings that **don't** match take those places,
    and each adds one result at the end. A search with no results shows none. Every other place holds the
    matching listings in the chosen order, without the priority ones already placed; priority listings that
    match but find no place keep their normal place in the order.
  - **In a random order** among themselves, so none is always ahead of the others. The order comes from a seed:
    the web page sends one of its own per browser tab (`seed`), so it stays the same while a visitor pages
    through; without a seed it changes every 10 minutes.

  A seller's own page and the admin list are not reordered. The placing is in `PriorityPlacement.java`.

### Promoting a listing

When listing a car, and later from **My listings** (**Promote** on the card) or the car's own page (**Promote this
listing**), the seller can turn on either or both of the services above: the **orange card** and the **priority
listing**. The listing form shows each with a small drawing of what it does, what the
seller gets, and, once it is on, until when.

- Each lasts 30 days (`PromotionServiceImpl.LASTS`). Turning it on again while it is on adds 30 days to its end.
  Every 10 minutes the ones whose end has passed are turned off.
- `POST /api/cars/{id}/promotions` with `{"highlighted": true, "sponsored": false}` (at least one true), for the
  seller's own car only; it answers the car, with `highlightedUntil` and `sponsoredUntil`.
- **Free for now**, and marked so in the form. Paying comes later, in `PromotionServiceImpl.promote`: the services
  are to be turned on once the payment has gone through.
- What an admin turns on is on for good (no end), and a seller turning it on again doesn't change that; an admin
  turning it off also ends what the seller turned on.

### Making the first admin

No part of the API can make someone an admin: signing up always creates a normal user, and account updates
never change the role. The first admin is made by hand in the database, for an account that already exists:

```sql
UPDATE account SET role = 'ADMIN' WHERE username = '...';
```

Confirm the account's email first: unconfirmed accounts can't sell or report (admins are never deleted for
it, though). The new admin then reloads the page (or logs out and in again) to see the Admin link. To take the role away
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
| PUT | `/api/admin/cars/{id}/promotion` | `{"highlighted": true, "sponsored": false}`: give a listing an orange card, sponsor it, or stop either. Leave one out to keep it. Answers the car |
| DELETE | `/api/admin/cars/{id}` | Delete anyone's listing with its photos |
| GET | `/api/admin/stats` | `accounts`, `sellers`, `listings`, `blockedAccounts` and `openReports` |

`GET /api/accounts/me` includes the account's `role` (`USER` or `ADMIN`).

## Reports

Logged-in users can report a listing (**Report this listing** on the car's page) or a seller (**Report this
seller** on the seller's page) for one of these reasons: abuse or offensive behaviour (`ABUSE`), wrong or false
information (`WRONG_INFO`), wrong or inappropriate photos (`WRONG_PHOTOS`), a suspected scam (`FRAUD`), spam or a
duplicate listing (`SPAM`), already sold or not available (`SOLD`), or something else (`OTHER`, which needs a
description). The [photo check](#photo-check) makes reports of its own, with the reasons `PHOTO_CHECK` and `PHOTO_REFUSED`. A description of up to 1000 characters is optional for the others. Visitors are asked to log in
first. Users can't report themselves, and can't report the same listing or seller again while their first
report is still open.

Admins are told inside the app: while reports wait, the **Admin** link in the top bar shows how many (checked
when the page changes and every minute) and opens the **Reports** tab. Each report shows who reported whom
(username, email and seller page of both), which listing, the reason and the description. From there an admin
can open the listing, look through its photos and delete one, block the reported user, and mark the report
**Resolved** (something was done) or **Dismissed** (nothing was wrong). The tab shows open reports first; the
buttons above the list show resolved, dismissed or all reports, with who handled each and when.

The reported seller is never told who reported them. A report stays when the reporter deletes their account
(it then says "Deleted account") or when the listing is deleted (it keeps the car's name); it is deleted with
the reported account. New reports and every admin action on them are logged at `info` level with account ids,
for example `account ab12... reported account cd34... (WRONG_PHOTOS) about car ef56...`.

Admins aren't emailed about reports: the app only emails people about their own account (see [Email](#email)).

| Method | Path | Who can call it | What it does |
|---|---|---|---|
| POST | `/api/reports` | logged-in users | Report `carId` or `sellerId` (one of them) with a `reason` and an optional `description` (required for `OTHER`). Answers 201; 400 for yourself, 404 for a car or seller that doesn't exist, 409 when you already have an open report about it |
| GET | `/api/admin/reports` | admins | Reports, newest first, one page at a time like the other admin lists. `status` is `OPEN` (the default), `RESOLVED`, `DISMISSED` or `ALL`. Each has the reporter's and reported account's `…AccountId`, `…Username` and `…Email`, the reported account's `reportedRole`, `reportedBlocked`, `reportedCustomerId` and `reportedSellerName`, the car's `carId`, `carTitle`, `carPhotos` (like a car's `photos`) and `carPhotoIds`, and `reason`, `description`, `status`, `createdAt`, `handledByUsername` and `handledAt` |
| PUT | `/api/admin/reports/{id}/resolve` | admins | Mark it resolved |
| PUT | `/api/admin/reports/{id}/dismiss` | admins | Mark it dismissed |
| DELETE | `/api/admin/cars/{carId}/photos/{photoId}` | admins | Delete one photo of anyone's listing, even its last one: the listing then shows a drawing until the seller adds a photo |

## Email

The app sends three emails, in Macedonian, English or Albanian (whichever the page was set to when the email was
asked for), as plain text and simple HTML:

- **Confirm your email**, when signing up. New accounts are logged in straight away and can look around and see
  their settings, but can't make a seller profile, list a car or report anyone until they open the link
  (the API answers 403 `Confirm your email first`). A bar at the top of every page says where the link went,
  how long is left, and has **Send again**. Accounts that aren't confirmed within **2 hours** of signing up
  are deleted (every 10 minutes, `UnverifiedAccountCleanup`; never admins or accounts with a seller profile),
  so nobody can hold on to someone else's email. The link works until then, even one sent again later, and
  **Send again** stops once the time is up. Opening the link again after confirming just says the email is
  confirmed. The bar notices when you confirm in another tab (the link opens one) as soon as you come back.
- **Choose a new password**, from **Forgot your password?** on the login page. The link works for **1 hour**.
  The page answers the same whether or not the email has an account, so it can't be used to find out who has
  signed up; blocked accounts get no email. Choosing a new password also confirms the email, since the link
  reached it.
- **Your password was changed**, after that, with a link to ask for a new one in case it wasn't you.

Each link works once, and a new link replaces the earlier unused ones (which then answer like used ones). Each account gets at most one email a
minute and 5 a day of each kind (429 otherwise). The links carry a random 256-bit token; the database only
keeps its SHA-256 hash (table `email_token`, migration V10), and rows are deleted after 7 days. The pages
the links open (`/verify-email`, `/reset-password`) only act when a button is pressed, because mail apps and
virus scanners open links in emails by themselves.

The email can't be changed after signing up (otherwise someone could confirm a real address and swap it for
any other); the settings page shows it read-only. Emails are kept in lower case, so `Ana@Gmail.com` and
`ana@gmail.com` are one account, and may be up to 254 characters long. Accounts from before all this count as
confirmed.

Emails are sent after the change behind them is saved, in the background, so a slow or broken mail server
never holds up or fails a sign-up; a failed email is logged and the user can ask for another one.

| Method | Path | Who can call it | What it does |
|---|---|---|---|
| POST | `/api/accounts/verify-email` | anyone | `{"token": "…"}` from the link. 200 with `alreadyVerified` (true if the email was already confirmed, whatever the state of the link); 400 `This link is not valid`, `This link has already been used, or a newer one was sent` or `This link has expired` |
| POST | `/api/accounts/me/resend-verification` | logged-in users | A new link. 204; 409 if the email is already confirmed or the 2 hours are up; 429 within a minute of the last one or after 5 today |
| POST | `/api/accounts/forgot-password` | anyone | `{"email": "…"}`. Always 204, except 429 after 10 an hour from one address and 400 without the [human check](#are-you-human-check-cloudflare-turnstile) when it is on |
| POST | `/api/accounts/reset-password` | anyone | `{"token": "…", "password": "…"}` (the same [password rules](#passwords) as signing up). 204; 400 like `verify-email` |

Accounts (`GET /api/accounts/me` and the others) include `emailVerified`. Signing up with an email that an
unconfirmed account holds answers 409, telling the owner to check their inbox or use forgot password.
`PUT /api/accounts/{id}` with a different email answers 400.

### Settings

| Environment variable | What it is |
|---|---|
| `MAIL_PASSWORD` | The Resend API key. Without it, emails are only written to the log (`Email to … (not sent, no MAIL_PASSWORD)`), which is how it works locally and in the tests: open the link from there |
| `MAIL_FROM` | The sender, `Car Market <no-reply@mail.mycars.mk>` by default |
| `PUBLIC_URL` | The site's address, which every link in the emails starts with. Required when `MAIL_PASSWORD` is set: the app doesn't start without it. Links never use the address a request names, so a forged `Host` header can't point a real email at another site |

Emails go through [Resend](https://resend.com) over SMTP (`smtp.resend.com`, port 465, user `resend`), with
Spring's own mail support and no Resend library, so another provider is only a matter of changing the
`spring.mail.*` settings. To set Resend up:

1. In Resend, add the domain `mail.mycars.mk` in the **EU** region.
2. Resend shows the DNS records to add, exactly as they must be typed: SPF (usually an `MX` and a `TXT` record
   on `send.mail`) and DKIM (a `TXT` record on `resend._domainkey.mail`). Add them in Cloudflare with the proxy
   off (**DNS only**, grey cloud), then press **Verify** in Resend.
3. Add a DMARC record in Cloudflare: `TXT` named `_dmarc.mail.mycars.mk` with `v=DMARC1; p=none;`.
4. Create an API key with **Sending access** only, for that domain. Set it as `MAIL_PASSWORD` where the app
   runs, never in a file in git.

## Photo check

Every new car photo and company logo is checked for sexual or violent content before it is stored, with
OpenAI's moderation (`omni-moderation-latest`, free; `OpenAiImageCheck.java`, `PhotoChecks.java`). It is on when
`OPENAI_API_KEY` is set (an API key from platform.openai.com) and off without it, as in the tests.

- The photo's thumbnail is sent (the photo itself when it is small), as a data URL; all of an upload's photos at
  once, as each takes about a second. OpenAI gets the picture and nothing about the seller.
- The worst score of the categories it scores for pictures (`sexual`, `violence`, `violence/graphic` and the
  `self-harm` ones) decides:

  | Worst score | What happens |
  |---|---|
  | 0.8 or more (`app.photo-check.refuse-score`) | Turned away: 400 `New photo 2 isn't allowed: it may show sexual or violent content` (or `This logo isn't allowed: …`), and nothing of that upload is saved. The admins still get a report of the try |
  | 0.4 or more (`app.photo-check.review-score`) | Goes on the site, and the admins get a report |
  | less | Goes on the site |

- When the check doesn't answer (down, or 15 seconds without an answer), the photo goes on the site and the
  admins get a report, so sellers are never stuck because of it.
- The reports have no reporter; the admin page shows them as coming from the photo check, with the score in the
  description. `PHOTO_CHECK` is for a picture that went on the site (`Photo check, new photos: photo 2: violence
  0.55`), `PHOTO_REFUSED` for one that was turned away (`Photo check refused new photos for the 2019 Audi A4:
  photo 2: sexual 0.97. Nothing of that upload was saved.`). Every try makes its own report about the seller, so
  someone who keeps trying shows up there, and the admins can block them. A refused picture isn't kept, so the
  admins see only its score. Users can't pick these reasons themselves.
- No check is perfect: the **Report** buttons stay for what it misses. Suspected child sexual abuse material must
  not be sent to OpenAI; for that, turn on Cloudflare's free CSAM Scanning Tool once the domain is on Cloudflare.
- The Privacy Policy names OpenAI among the services that get data.

Locally, set `OPENAI_API_KEY` in the environment the app is started with; without it nothing is checked.

## Company logos

A seller whose profile is a **company** can add its logo under **Profile settings → Public profile**. It shows
right beside the company's name: on its cards in the search, on each car's page and, larger, in place of the
initial at the top of the company's own page. It is on a white square, so dark and see-through logos show in
both themes. Choosing a picture saves it at once; it can be changed or removed there too.

Before uploading, the page redraws the picture at most 400 pixels on its longest side as WebP (PNG in a browser
that can't write WebP), keeping see-through backgrounds; SVG logos work too. The server takes JPEG, PNG or WebP
of at most 2 MB, checked by their first bytes like car photos, and keeps it with the photos (see
[Photos and logos](#photos-and-logos)). Only the company itself can change its logo. A profile
that stops being a company loses its logo, and a blocked seller's logo is hidden with the rest of its page,
except from admins.

Responses give the logo's address, `logoUrl` on a seller profile and `sellerLogoUrl` on a car, or `null`
without one. Every new logo gets a new address, so browsers may keep each one for good.

## Staying logged in

The login screen has a **Remember me** box, ticked by default:

| | Ticked | Not ticked |
|---|---|---|
| Lasts | 30 days from the last visit | 12 hours from the last visit, and the cookie goes when the browser closes |
| New tabs, the next visit | logged in | logged in while the browser stays open |

How it works (`LoginTokens.java`, `LoginTokenFilter.java`, `AuthController.java`):

- `POST /api/auth/login` checks the password once and answers with a cookie, `car_market_login`, holding a
  random token. The browser sends it with every API call; the page never sees the password again, and keeps
  only the account it shows (in `localStorage` when remembered, otherwise in `sessionStorage`).
- The cookie is `HttpOnly` (the page's JavaScript can't read it, so a script slipped into the page can't carry it
  off), `Secure` (HTTPS only; browsers make an exception for `http://localhost`), `SameSite=Lax` and only for
  `/api`. A call that changes something only counts the cookie when it carries the page's `X-Requested-With`
  header, which other sites can't add, so they can't act in a visitor's name.
- The database keeps only a SHA-256 hash of each token, in `login_token`, so a copy of it can't be used to
  log in. A login that is used moves its end on (at most once an hour); expired ones are deleted every 6 hours.
- What ends logins:

  | What | Which logins end |
  |---|---|
  | Logging out | this browser's |
  | **Log out everywhere** (in the settings, under "Login and password") | all of them, this one too |
  | A new password in the settings | all but the browser that changed it |
  | A new password from a "forgot password" link | all of them |
  | An admin blocking the account | all of them, at once |
  | Deleting the account | all of them |

- Wrong passwords at `/api/auth/login` count towards the same [limits](#limits-on-logins-and-sign-ups) as HTTP
  Basic logins, and a blocked account is told so only when the password is right.
- Changing the account (`PUT /api/accounts/{id}`) asks for the current password every time, so someone at a
  computer left logged in can't take the account over.
- Other clients can keep using HTTP Basic, which works as before.
- The page and the API have to be on the same site for the cookie to be sent, as they are when Spring Boot
  serves the page. If the page is ever hosted apart (on Vercel, say), its host should pass `/api` on to the
  backend.

## Passwords

A new password needs **at least 10 characters, an uppercase letter, a lowercase letter and a digit**. Letters
of any alphabet count, so `Л` is an uppercase letter, and characters are counted as Unicode code points. It can
be at most 72 bytes (BCrypt's limit), so 72 Latin or 36 Cyrillic letters.

The server checks this (`PasswordRules.java`) when signing up, when choosing a new password by email, and when
`PUT /api/accounts/{id}` sets a different password; anything else answers 400 `The password needs at least 10
characters, an uppercase letter, a lowercase letter and a digit`. Sending the current password keeps it, even
one from before these rules, and logging in never checks them, so older accounts keep working. The page checks
the same while the password is typed (`frontend/src/password.js`), so keep the two alike.

## Limits on logins and sign-ups

With HTTP Basic every request is a login, so without limits anyone could try thousands of passwords. The
numbers are `app.limits.*` in `application.properties`:

| What | Limit | Then |
|---|---|---|
| Wrong passwords for one username or email, from one address | 10 in 15 minutes | that address and username wait 15 minutes |
| Wrong passwords from one address, for any accounts | 50 in 15 minutes | that address waits 15 minutes |
| New accounts from one address | 5 an hour | that address waits until the hour is up |
| "Forgot password" requests from one address | 10 an hour | that address waits until the hour is up |

- While waiting, the answer is 429 with a `Retry-After` header (in seconds) and a message like
  `Too many failed logins. Try again in 15 minutes.`; the page shows it in the visitor's language. A login is
  refused even with the right password, which isn't checked at all, so a guesser can't tell when they got it.
- A whole account is never locked for everyone, or anyone could lock someone else out (the admin, say) by typing
  their username with wrong passwords. From another address the right password still works.
- The right password starts the count for that address and username over. Upper and lower case count together.
- Only accounts actually made count towards the sign-up limit, so a few tries at a free username don't use it up.
  The limits on each account's emails (see [Email](#email)) still apply on top of the "forgot password" one.
- The counts are kept in memory (`LoginThrottle.java`, `RequestLimits.java`): a restart forgets them, and with
  more than one server each would count on its own; they'd then belong in the database or in Redis.
- Many people on mobile data can share one address (carrier NAT). If they ever get in each other's way, raise
  `app.limits.login-failures-per-ip`.

### The visitor's address behind a proxy

On Render (and behind Cloudflare) the connection comes from the proxy, which puts the visitor's address in a
header. Set `CLIENT_IP_HEADER` to that header, or every visitor looks like the proxy and all share one limit:

- **Cloudflare in front (proxied, orange cloud):** `CF-Connecting-IP`.
- **Render alone:** `X-Forwarded-For`; the last address in it is used, the one Render's proxy saw (the ones
  before it are whatever the visitor sent).

Only name a header your proxy always sets: anyone can send any header, and trusting a fake one would let a
guesser pick a new address for every try. Behind Cloudflare, the `onrender.com` address can still be reached
directly, with a made-up `CF-Connecting-IP`; to close that, only let Cloudflare's addresses in.

### "Are you human" check (Cloudflare Turnstile)

The sign-up and "forgot password" forms can show Cloudflare Turnstile, which is free. It is off while its two keys
aren't set (locally and in the tests), and then the forms work as before. To turn it on:

1. Cloudflare → **Turnstile** → **Add widget**: a name, the hostnames `mycars.mk` and `localhost`, mode **Managed**.
2. Set `TURNSTILE_SITE_KEY` and `TURNSTILE_SECRET_KEY` on Render to the two keys it shows. Both or neither: one
   without the other stops the app from starting. The secret key never goes into git.

The server puts the site key in each page (`<meta name="turnstile-site-key">`); the page then shows the widget
and sends its answer in the `X-Turnstile-Token` header. `HumanCheck.java` asks Cloudflare whether it is real
before doing anything else: without a real one the answer is 400 `Confirm that you're not a robot`, and 503 `The
check that you're not a robot isn't working right now` when Cloudflare can't be reached.

## API

Reading cars, sellers and photos is open to everyone. Everything else, except sign-up, needs a login: HTTP
Basic auth with your username or email and your password, or the web page's login cookie (see
[Staying logged in](#staying-logged-in)).

| Method | Path | Who can call it | What it does |
|---|---|---|---|
| POST | `/api/accounts` | anyone | Sign up with `username` (which can't contain `@`), `email` (kept in lower case) and `password` (see [Passwords](#passwords)). Sends a link to confirm the email (see [Email](#email)). 429 after 5 new accounts an hour from one address, 400 without the [human check](#are-you-human-check-cloudflare-turnstile) when it is on |
| POST | `/api/auth/login` | anyone | `{"login": "…", "password": "…", "remember": true}`, with the username or email. Answers your account and a login cookie (see [Staying logged in](#staying-logged-in)). 401 `Wrong username or password`, or `This account has been blocked`; 429 after too many wrong passwords |
| POST | `/api/auth/logout` | anyone | Ends this browser's login and clears the cookie. 204 |
| POST | `/api/auth/logout-everywhere` | logged-in users | Ends the account's logins on every browser. 204 |
| GET | `/api/accounts/me` | logged-in users | Your own account |
| GET, PUT, DELETE | `/api/accounts/{id}` | that account only | Read, change or delete your account. Changing it needs `currentPassword` (400 `Your current password is wrong` otherwise). The email can't change, and a different `password` follows the [password rules](#passwords) (sending the current one keeps it); it logs out your other browsers. Deleting it also deletes your seller profile and cars |
| GET | `/api/customers/{id}` | anyone | One seller's profile |
| GET | `/api/customers` | logged-in users | All seller profiles (not public, so nobody can collect every seller's phone number at once) |
| POST | `/api/customers` | logged-in users | Create your seller profile: `name`, `sellerType` (`INDIVIDUAL` or `COMPANY`), and optionally `phone` and `city` (roughly where the seller is: `SKOPJE` or one of the municipalities outside Skopje, listed in `City.java`) |
| PUT, DELETE | `/api/customers/{id}` | the profile's owner | Change or delete your profile. Deleting it also deletes your cars |
| PUT | `/api/customers/{id}/logo` | the profile's owner, a company | Add or replace the company's logo: multipart form data with the picture in a part named `file` (JPEG, PNG or WebP, at most 2 MB). Answers the profile, with its new `logoUrl`. Not a company: 409 |
| DELETE | `/api/customers/{id}/logo` | the profile's owner | Remove the logo. Answers the profile |
| GET | `/api/customers/{id}/logo` | anyone | Sends the browser on (302) to the current logo's file; 404 without one (see [Photos and logos](#photos-and-logos)) |
| GET | `/api/cars` | anyone | Cars for sale, one page at a time, newest first; filter, sort and page with the query parameters below |
| GET | `/api/cars/{id}` | anyone | One car |
| POST | `/api/cars` | users with a seller profile | List a car with its photos: multipart form data with the car's fields (below) as JSON in a part named `car`, and one part named `files` per photo (at least one) |
| PUT | `/api/cars/{id}` | the car's seller | Change your listing: either the fields as JSON (photos stay as they are), or multipart form data like `POST`, with a `removePhotoIds` part for each photo to remove and `files` for new ones |
| DELETE | `/api/cars/{id}` | the car's seller | Delete your listing and its photos |
| POST | `/api/cars/{id}/promotions` | the car's seller | Turn on the orange card and/or the priority listing for 30 days: `{"highlighted": true, "sponsored": true}` (see [Promoting a listing](#promoting-a-listing)). Answers the car |
| POST | `/api/cars/{id}/photos` | the car's seller | Add photos: multipart form data, one part named `files` per photo |
| DELETE | `/api/cars/{id}/photos/{photoId}` | the car's seller | Remove a photo (not the car's last one) |
| GET | `/api/photos/{photoId}` | anyone | Sends the browser on (301) to the photo's file; `/api/photos/{photoId}/thumbnail` to its thumbnail's (see [Photos and logos](#photos-and-logos)) |

**Car fields:** `brand`, `model`, `color`, `year`, `price`, `currency` (`EUR` or `MKD`), `mileage` (km),
`fuelType` (`PETROL`, `DIESEL`, `HYBRID`, `ELECTRIC` or `LPG`), `transmission` (`MANUAL` or `AUTOMATIC`) and
`municipality` (where the car is sold: one of the 80 municipalities of Macedonia, such as `CENTAR`,
`BITOLA` or `OHRID`; the full list is in `Municipality.java`) are required; `engineSize` (cm³), `power` (hp)
and `description` are optional. Responses also include
`photos` (`id`, `url` and `thumbnailUrl` of each, see [Photos and logos](#photos-and-logos)) and their `photoIds`,
in display order (the first is the cover photo), the seller's `customerId`, `sellerName`,
`sellerType`, `sellerSlug` and `sellerLogoUrl` (see [Company logos](#company-logos)), `highlighted` and `sponsored` with
`highlightedUntil` and `sponsoredUntil` (when each ends; empty while off or on for good, see
[Highlighted and sponsored listings](#highlighted-and-sponsored-listings)), and `slug`: the words in the car page's address (see
[Addresses and search engines](#addresses-and-search-engines)). A seller profile comes with its `slug` and
`logoUrl` too.

**Photos:** every car has at least one and at most 10; JPEG, PNG or WebP, at most 5 MB each. They are stored
in the database. Listing or changing a car together with its photos happens all at once: if anything is
rejected, nothing is saved.

**Search parameters** for `GET /api/cars`, all optional:

| Parameter | Meaning |
|---|---|
| `q` | Text found in the brand, model or description |
| `brand`, `fuelType`, `transmission`, `sellerType` | Exact match |
| `color` | The color in English, as listings store it (`Grey`), in any letter case |
| `municipality` | Cars sold in this municipality; repeat it for several (the page's "City of Skopje" sends all ten of Skopje's) |
| `minPrice`, `maxPrice`, `priceCurrency` | Price range in `EUR` (the default) or `MKD`. Cars priced in the other currency are converted at 61.5 MKD per euro |
| `minYear`, `maxYear`, `maxMileage` | Year range and highest mileage |
| `sellerId` | Only this seller's cars |
| `sort` | `newest` (the default), `price-asc`, `price-desc`, `year-desc` or `mileage-asc`. Cars that tie are ordered newest first, then by id, so the order never changes between pages. Priority cars take the first of every ten places whatever the order (see [Highlighted and sponsored listings](#highlighted-and-sponsored-listings)) |
| `priority` | `true`: only the priority cars matching the other filters, in a random order (the home page) |
| `seed` | A number that sets the random order of the priority cars, so it stays the same from page to page; without it the order changes every 10 minutes |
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
its address (`/cars?fuelType=DIESEL&page=3`) and leaves `page` out on the first one.

Errors come back with the matching status: 400 for invalid input (with the failing fields listed),
401 when not logged in, 403 when changing something that isn't yours or selling before confirming your
email, 404 when it doesn't exist, 409 for a taken username or email, too many photos or removing a car's last
photo, 413 for a photo or an upload that is too large, 415 for a file that isn't a supported image, and 429
for asking for too many emails.

### Breaking API changes

Clients written for the earlier API need these changes:

- `GET /api/cars` returns one page (`items`, `page`, `size`, `totalItems`, `totalPages`) instead of a plain
  list of every car.
- `POST /api/cars` only takes multipart form data: the car as JSON in a part named `car` and at least one
  photo in parts named `files`.
- Seller profiles have a `city` instead of an `address`.
- `GET /api/customers`, the list of all sellers, needs a login; `GET /api/customers/{id}` stays public.
- New accounts must confirm their email before `POST /api/customers`, `POST /api/cars` and `POST /api/reports`
  (403 until then), and `PUT /api/accounts/{id}` no longer changes the email.
- Signing up (`POST /api/accounts`) needs `termsAccepted: true`, agreeing to the Terms of Use and the Privacy
  Policy (400 otherwise).
- `PUT /api/accounts/{id}` needs `currentPassword`, the account's password as it is now (400 otherwise).
- New passwords must follow the [password rules](#passwords) (400 otherwise) when signing up, resetting one, or
  changing it with `PUT /api/accounts/{id}`.
- Photos and logos are loaded from the addresses in `photos` (`url`, `thumbnailUrl`), `logoUrl` and
  `sellerLogoUrl`. `/api/photos/{id}`, `/api/photos/{id}/thumbnail` and `/api/customers/{id}/logo` answer with a
  redirect to the file rather than the image itself.

Usernames can no longer contain `@`. Accounts made before that rule keep theirs, and logging in with
something that contains `@` looks for a matching email first.
