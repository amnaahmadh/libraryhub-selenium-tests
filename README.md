# LibraryHub Selenium Tests

DevOps for Cloud Computing (CSC418), Assignment 3, Part I. Amna Ahmad, SP23-BAI-004.

End-to-end browser tests for **LibraryHub**, a Library Management System (Node.js + Express + MySQL),
whose code is at https://github.com/amnaahmadh/libraryhub-devops. The tests drive **headless Google
Chrome** with **Selenium WebDriver 4** and **JUnit 6**, and run in the Jenkins pipeline on AWS EC2
inside the Docker image `markhobson/maven-chrome:jdk-21`.

## Run

```bash
mvn test                                     # against http://localhost:8081
mvn test -DBASE_URL=http://<EC2-IP>:8081     # against the EC2 deployment
HEADLESS=false mvn test                      # watch the browser locally

# exactly as the pipeline does: in Docker, on the application's network
docker run --rm --network libraryhub-ci_default --shm-size=1g -v "$PWD:/ws" -w /ws \
  -e BASE_URL=http://web:3000 markhobson/maven-chrome:jdk-21 mvn -B test
```

| Setting | Default | Purpose |
|---|---|---|
| `BASE_URL` | `http://localhost:8081` | Deployment under test (system property or environment variable) |
| `HEADLESS` | `true` | Headless Chrome; required on EC2 / in Docker |
| `TIMEOUT_SECONDS` | `15` | Longest explicit wait |

Outputs in `target/`: `surefire-reports/` (JUnit XML, read by Jenkins), `test-summary.html` (results
table e-mailed by the pipeline) and `screenshots/` (PNG of the browser for every failed test).

## Design

* **Page Object Model**: `pages/` has one class per screen; tests contain no locators.
* **Independent tests**: a new Chrome session per test; any test can run alone or in any order.
* **Repeatable against a persistent database**: the pipeline's MySQL volume survives between builds,
  so records are created with unique names, e-mails and ISBNs (`TestData`) and deleted again
  (`@AfterEach`). Borrowing tests register a fresh member each time.
* **Explicit waits only** (no `Thread.sleep`, no implicit wait); form submissions wait for the old page
  to go stale and the new one to finish loading.
* **Container-ready Chrome**: `--headless=new --no-sandbox --disable-dev-shm-usage`.
* **Evidence on failure**: a JUnit extension saves a screenshot before the browser closes; a JUnit
  Platform listener writes the HTML summary.

## Test cases (30)

| ID | Suite | Test case | What it verifies |
|---|---|---|---|
| TC01 | Public pages | Home page loads | Title, hero heading, guest navigation |
| TC02 | Public pages | Statistics from MySQL | Home page counters equal the catalogue's row count |
| TC03 | Public pages | Health endpoint | `/health` reports status ok and database connected |
| TC04 | Public pages | 404 page | Unknown URL shows the custom error page |
| TC05 | Public pages | Book detail (guest) | Seeded book's data; "Log in to borrow"; no admin buttons |
| TC06 | Catalogue | Search by title | One match; query kept in the search box |
| TC07 | Catalogue | Search by author | Only that author's books |
| TC08 | Catalogue | Search by ISBN | Exactly one book |
| TC09 | Catalogue | Search without match | Empty state, 0 titles |
| TC10 | Catalogue | Category filter | Every result has the selected category |
| TC11 | Catalogue | "Available only" filter | No book with 0 copies |
| TC12 | Catalogue | Home page search bar | Opens the catalogue with the results |
| TC13 | Authentication | Admin login | Redirect to the admin dashboard, welcome message |
| TC14 | Authentication | Member login | Member's name shown, no Admin menu |
| TC15 | Authentication | Wrong password | Error shown, e-mail kept, not logged in |
| TC16 | Authentication | Logout | Session ended; protected page redirects to login |
| TC17 | Authentication | Register | New member is created, logged in, sent to the catalogue |
| TC18 | Authentication | Register, passwords differ | Server-side validation error |
| TC19 | Authentication | Register, e-mail taken | Unique e-mail rule enforced |
| TC20 | Access control | Guest opens My Loans | Redirect to login, then back to My Loans after login |
| TC21 | Access control | Member opens /admin | HTTP 403 page |
| TC22 | Access control | Guest opens Add Book | Redirect to login |
| TC23 | Book management | Admin adds a book | Saved in MySQL and found by search |
| TC24 | Book management | Admin edits a book | Changes persist after reload |
| TC25 | Book management | Admin deletes a book | Cancel keeps it; confirm deletes it |
| TC26 | Book management | Invalid ISBN | Rejected, nothing stored |
| TC27 | Book management | Duplicate ISBN | Unique ISBN rule enforced |
| TC28 | Book management | Category create / delete | Appears in list and filter; deleted again |
| TC29 | Loans | Borrow a book | Copies -1, "On loan" in My Loans, 1 of 3 slots used |
| TC30 | Loans | Return a book | No fine, copy available again, "Returned" status |
