package com.libraryhub.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.Select;

/** /books/new and /books/:id/edit (admin only). */
public class BookFormPage extends BasePage {

    private static final By FORM = By.cssSelector("main form.form");
    private static final By TITLE = By.name("title");
    private static final By AUTHOR = By.name("author");
    private static final By ISBN = By.name("isbn");
    private static final By CATEGORY = By.name("category_id");
    private static final By PUBLISHER = By.name("publisher");
    private static final By YEAR = By.name("published_year");
    private static final By COPIES = By.name("total_copies");
    private static final By DESCRIPTION = By.name("description");
    private static final By SUBMIT = By.cssSelector("main form.form button");

    /** Values typed into the form; null leaves a field unchanged. */
    public record Book(String title, String author, String isbn, String category, String publisher,
                       Integer year, Integer copies, String description) {
    }

    public BookFormPage(WebDriver driver) {
        super(driver);
    }

    public BookFormPage openNew() {
        visit("/books/new");
        return this;
    }

    public boolean isDisplayed() {
        return !driver.findElements(FORM).isEmpty() && !driver.findElements(TITLE).isEmpty();
    }

    public BookFormPage fill(Book book) {
        if (book.title() != null) type(TITLE, book.title());
        if (book.author() != null) type(AUTHOR, book.author());
        if (book.isbn() != null) type(ISBN, book.isbn());
        if (book.category() != null) new Select(driver.findElement(CATEGORY)).selectByVisibleText(book.category());
        if (book.publisher() != null) type(PUBLISHER, book.publisher());
        if (book.year() != null) type(YEAR, String.valueOf(book.year()));
        if (book.copies() != null) type(COPIES, String.valueOf(book.copies()));
        if (book.description() != null) type(DESCRIPTION, book.description());
        return this;
    }

    /** Submits; on success the server redirects to the book's detail page. */
    public BookDetailPage save() {
        submitWith(driver.findElement(SUBMIT));
        return new BookDetailPage(driver);
    }

    /** Submits data the server must reject; the form is shown again with the errors. */
    public BookFormPage saveExpectingErrors() {
        submitWith(driver.findElement(SUBMIT));
        return this;
    }
}
