package com.libraryhub.tests;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.libraryhub.base.BaseTest;
import com.libraryhub.pages.BookDetailPage;
import com.libraryhub.pages.BookFormPage;
import com.libraryhub.pages.BookFormPage.Book;
import com.libraryhub.pages.CataloguePage;
import com.libraryhub.pages.CategoriesPage;
import com.libraryhub.support.TestData;

/**
 * Create, read, update and delete through the admin UI: proves that data is written to and read
 * back from MySQL. Every book or category a test creates is deleted again in {@link #cleanUp()}.
 */
@DisplayName("5. Book and category management (admin, database CRUD)")
class BookManagementTest extends BaseTest {

    private Integer createdBookId;
    private String createdCategory;

    private Book newBook(String title) {
        return new Book(title, "Selenium Author", TestData.uniqueIsbn(), "Cloud & DevOps", "CI Press", 2024, 4,
                "Created by an automated Selenium test.");
    }

    private BookDetailPage createBook(String title) {
        BookDetailPage detail = new BookFormPage(driver()).openNew().fill(newBook(title)).save();
        createdBookId = detail.bookId();
        return detail;
    }

    @AfterEach
    void cleanUp() {
        if (createdBookId != null) {
            try {
                new BookDetailPage(driver()).open(createdBookId).deleteAndConfirm();
            } catch (RuntimeException ignored) {
                // already deleted by the test itself
            }
        }
        if (createdCategory != null) {
            CategoriesPage categories = new CategoriesPage(driver()).open();
            if (categories.categoryNames().contains(createdCategory)) categories.deleteAndConfirm(createdCategory);
        }
    }

    @Test
    @DisplayName("TC23 Admin adds a book; it is saved in MySQL and found by catalogue search")
    void adminAddsBook() {
        loginAsAdmin();
        String title = "Selenium CI Book " + TestData.uniqueSuffix();
        BookDetailPage detail = createBook(title);

        assertAll(
                () -> assertEquals("\"" + title + "\" added to the catalogue.", detail.successMessage()),
                () -> assertEquals(title, detail.title()),
                () -> assertEquals("Selenium Author", detail.author()),
                () -> assertEquals("CI Press", detail.detail("Publisher")),
                () -> assertEquals(4, detail.totalCopies()),
                () -> assertEquals(4, detail.availableCopies(), "a new book has every copy available"));

        CataloguePage catalogue = new CataloguePage(driver()).open().search(title);
        assertEquals(List.of(title), catalogue.bookTitles(), "the new book is read back from the database");
    }

    @Test
    @DisplayName("TC24 Admin edits a book; the changes persist after reloading the page")
    void adminEditsBook() {
        loginAsAdmin();
        BookDetailPage detail = createBook("Selenium Edit Book " + TestData.uniqueSuffix());
        String newTitle = "Selenium Edited Book " + TestData.uniqueSuffix();

        detail.edit().fill(new Book(newTitle, "Edited Author", null, null, "Edited Press", 2025, 7, null)).save();
        BookDetailPage reloaded = new BookDetailPage(driver()).open(createdBookId);

        assertAll(
                () -> assertEquals(newTitle, reloaded.title()),
                () -> assertEquals("Edited Author", reloaded.author()),
                () -> assertEquals("Edited Press", reloaded.detail("Publisher")),
                () -> assertEquals("2025", reloaded.detail("Published")),
                () -> assertEquals(7, reloaded.totalCopies()));
    }

    @Test
    @DisplayName("TC25 Admin deletes a book after confirming the dialog; cancelling keeps it")
    void adminDeletesBook() {
        loginAsAdmin();
        String title = "Selenium Delete Book " + TestData.uniqueSuffix();
        BookDetailPage detail = createBook(title);

        String dialog = detail.deleteAndCancel();
        assertEquals("Are you sure? This cannot be undone.", dialog);
        assertEquals(title, new BookDetailPage(driver()).open(createdBookId).title(), "cancel must not delete");

        CataloguePage catalogue = new BookDetailPage(driver()).open(createdBookId).deleteAndConfirm();
        assertAll(
                () -> assertEquals("/books", catalogue.currentPath()),
                () -> assertEquals("\"" + title + "\" was removed from the catalogue.", catalogue.successMessage()),
                () -> assertTrue(catalogue.search(title).showsEmptyState(), "the book is gone from the database"));
        createdBookId = null;
    }

    @Test
    @DisplayName("TC26 Book with an invalid ISBN is rejected and not saved")
    void invalidIsbnIsRejected() {
        loginAsAdmin();
        String title = "Selenium Invalid Book " + TestData.uniqueSuffix();
        BookFormPage form = new BookFormPage(driver()).openNew()
                .fill(new Book(title, "Nobody", "12345", null, null, null, 1, null))
                .saveExpectingErrors();

        assertAll(
                () -> assertTrue(form.isDisplayed(), "the form is shown again"),
                () -> assertTrue(form.errorMessages().contains("ISBN must be a valid 10 or 13 digit ISBN."), form.errorMessages()));
        assertTrue(new CataloguePage(driver()).open().search(title).showsEmptyState(), "nothing was stored");
    }

    @Test
    @DisplayName("TC27 Book with an ISBN that already exists is rejected (unique constraint)")
    void duplicateIsbnIsRejected() {
        loginAsAdmin();
        BookFormPage form = new BookFormPage(driver()).openNew()
                .fill(new Book("Duplicate Clean Code", "Someone", "9780132350884", null, null, null, 1, null))
                .saveExpectingErrors();

        assertAll(
                () -> assertTrue(form.isDisplayed()),
                () -> assertTrue(form.errorMessages().contains("A book with this ISBN already exists."), form.errorMessages()));
    }

    @Test
    @DisplayName("TC28 Admin creates a category, it appears in the catalogue filter, then deletes it")
    void adminManagesCategory() {
        loginAsAdmin();
        createdCategory = "Selenium Category " + TestData.uniqueSuffix();

        CategoriesPage categories = new CategoriesPage(driver()).open().create(createdCategory, "Created by Selenium");
        assertAll(
                () -> assertEquals("Category \"" + createdCategory + "\" created.", categories.successMessage()),
                () -> assertTrue(categories.categoryNames().contains(createdCategory)),
                () -> assertEquals(0, categories.bookCount(createdCategory)));

        CataloguePage filtered = new CataloguePage(driver()).open().filterByCategory(createdCategory);
        assertTrue(filtered.showsEmptyState(), "the new category is offered in the filter and has no books");

        CategoriesPage afterDelete = new CategoriesPage(driver()).open().deleteAndConfirm(createdCategory);
        assertAll(
                () -> assertEquals("Category deleted; its books are now uncategorised.", afterDelete.successMessage()),
                () -> assertFalse(afterDelete.categoryNames().contains(createdCategory)));
        createdCategory = null;
    }
}
