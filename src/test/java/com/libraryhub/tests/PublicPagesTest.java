package com.libraryhub.tests;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.libraryhub.base.BaseTest;
import com.libraryhub.pages.BookDetailPage;
import com.libraryhub.pages.CataloguePage;
import com.libraryhub.pages.HomePage;
import com.libraryhub.support.TestConfig;

@DisplayName("1. Public pages and database connectivity")
class PublicPagesTest extends BaseTest {

    @Test
    @DisplayName("TC01 Home page loads with title, hero heading and guest navigation")
    void homePageLoads() {
        HomePage home = new HomePage(driver()).open();

        assertAll(
                () -> assertEquals("Home | LibraryHub", home.pageTitle()),
                () -> assertEquals("Your campus library, in the cloud.", home.heading()),
                () -> assertTrue(home.navigationLinks().containsAll(java.util.List.of("Catalogue", "Login", "Register")),
                        "guest navigation: " + home.navigationLinks()),
                () -> assertFalse(home.isLoggedIn(), "nobody should be logged in"));
    }

    @Test
    @DisplayName("TC02 Home page statistics are read from MySQL and match the catalogue")
    void homeStatisticsComeFromDatabase() {
        HomePage home = new HomePage(driver()).open();
        int titles = home.statistic("Titles");
        int categories = home.statistic("Categories");
        int recent = home.recentlyAddedTitles().size();

        int catalogueTotal = new CataloguePage(driver()).open().totalTitles();

        assertAll(
                () -> assertTrue(titles >= 12, "seed data has 12 titles, home page shows " + titles),
                () -> assertTrue(categories >= 5, "seed data has 5 categories, home page shows " + categories),
                () -> assertTrue(recent > 0 && recent <= 6, "'Recently added' shows 1-6 books, found " + recent),
                () -> assertEquals(titles, catalogueTotal, "home page and catalogue must count the same rows"));
    }

    @Test
    @DisplayName("TC03 Health endpoint reports the MySQL database as connected")
    void healthEndpointReportsDatabaseConnected() {
        driver().get(TestConfig.BASE_URL + "/health");
        String json = driver().findElement(org.openqa.selenium.By.tagName("body")).getText();

        assertAll(
                () -> assertTrue(Pattern.compile("\"status\"\\s*:\\s*\"ok\"").matcher(json).find(), "status ok in: " + json),
                () -> assertTrue(Pattern.compile("\"status\"\\s*:\\s*\"connected\"").matcher(json).find(), "database connected in: " + json),
                () -> assertTrue(json.contains("library_db"), "database name in: " + json));
    }

    @Test
    @DisplayName("TC04 Unknown URL shows the custom 404 error page")
    void unknownUrlShows404() {
        HomePage page = new HomePage(driver());
        driver().get(TestConfig.BASE_URL + "/this-page-does-not-exist-" + System.currentTimeMillis());

        assertAll(
                () -> assertEquals("Not Found | LibraryHub", page.pageTitle()),
                () -> assertEquals("404", page.errorCode()),
                () -> assertEquals("The page you are looking for does not exist.", page.leadText()));
    }

    @Test
    @DisplayName("TC05 Book detail page shows a seeded book's data to a guest with 'Log in to borrow'")
    void bookDetailShowsSeededData() {
        BookDetailPage book = new CataloguePage(driver()).open().search("Clean Code").openBook("Clean Code");

        assertAll(
                () -> assertEquals("Clean Code", book.title()),
                () -> assertEquals("Robert C. Martin", book.author()),
                () -> assertEquals("9780132350884", book.detail("ISBN")),
                () -> assertEquals("Prentice Hall", book.detail("Publisher")),
                () -> assertEquals("2008", book.detail("Published")),
                () -> assertTrue(book.offersLoginToBorrow(), "a guest is asked to log in"),
                () -> assertFalse(book.offersAdminActions(), "a guest must not see Edit / Delete"));
    }
}
