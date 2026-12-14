package com.libraryhub.tests;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.libraryhub.base.BaseTest;
import com.libraryhub.pages.CataloguePage;
import com.libraryhub.pages.HomePage;

@DisplayName("2. Catalogue search and filters")
class CatalogueSearchTest extends BaseTest {

    @Test
    @DisplayName("TC06 Search by title finds the matching book and keeps the query in the search box")
    void searchByTitle() {
        CataloguePage catalogue = new CataloguePage(driver()).open().search("Pragmatic");

        assertAll(
                () -> assertEquals(List.of("The Pragmatic Programmer"), catalogue.bookTitles()),
                () -> assertEquals(1, catalogue.totalTitles()),
                () -> assertEquals("Pragmatic", catalogue.searchBoxValue()));
    }

    @Test
    @DisplayName("TC07 Search by author returns only that author's books")
    void searchByAuthor() {
        CataloguePage catalogue = new CataloguePage(driver()).open().search("Gene Kim");
        List<String> titles = catalogue.bookTitles();

        assertAll(
                () -> assertTrue(titles.containsAll(List.of("The DevOps Handbook", "The Phoenix Project")), "results: " + titles),
                () -> assertTrue(catalogue.bookAuthors().stream().allMatch(a -> a.startsWith("Gene Kim")),
                        "authors: " + catalogue.bookAuthors()));
    }

    @Test
    @DisplayName("TC08 Search by ISBN finds exactly one book")
    void searchByIsbn() {
        CataloguePage catalogue = new CataloguePage(driver()).open().search("9780201633610");

        assertEquals(List.of("Design Patterns"), catalogue.bookTitles());
    }

    @Test
    @DisplayName("TC09 Search with no match shows the empty state and zero titles")
    void searchWithoutMatch() {
        CataloguePage catalogue = new CataloguePage(driver()).open().search("zz-no-such-book-" + System.currentTimeMillis());

        assertAll(
                () -> assertTrue(catalogue.showsEmptyState(), "empty state expected"),
                () -> assertEquals("No books match your search.", catalogue.emptyStateText()),
                () -> assertEquals(0, catalogue.totalTitles()),
                () -> assertTrue(catalogue.bookTitles().isEmpty()));
    }

    @Test
    @DisplayName("TC10 Category filter shows only books of the selected category")
    void filterByCategory() {
        CataloguePage catalogue = new CataloguePage(driver()).open().filterByCategory("Data Science");
        List<String> tags = catalogue.categoryTags();

        assertAll(
                () -> assertTrue(tags.size() >= 3, "seed data has 3 Data Science books, found " + tags.size()),
                () -> assertTrue(tags.stream().allMatch("Data Science"::equals), "tags: " + tags),
                () -> assertTrue(catalogue.currentUrl().contains("category="), "filter is part of the URL"));
    }

    @Test
    @DisplayName("TC11 'Available only' filter hides books with no copies left")
    void availableOnlyFilter() {
        CataloguePage catalogue = new CataloguePage(driver()).open().showAvailableOnly();
        List<String> badges = catalogue.availabilityBadges();

        assertAll(
                () -> assertFalse(badges.isEmpty(), "some books are available"),
                () -> assertTrue(badges.stream().noneMatch(b -> b.startsWith("0 /")), "badges: " + badges),
                () -> assertTrue(catalogue.currentUrl().contains("available=1")));
    }

    @Test
    @DisplayName("TC12 Search bar on the home page opens the catalogue with the results")
    void homePageSearchBar() {
        CataloguePage catalogue = new HomePage(driver()).open().search("Algorithms");

        assertAll(
                () -> assertEquals("/books", catalogue.currentPath()),
                () -> assertEquals("Catalogue | LibraryHub", catalogue.pageTitle()),
                () -> assertTrue(catalogue.bookTitles().contains("Introduction to Algorithms"), "results: " + catalogue.bookTitles()));
    }
}
