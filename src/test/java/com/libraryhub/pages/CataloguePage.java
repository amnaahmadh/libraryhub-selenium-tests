package com.libraryhub.pages;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

/** /books : search, category filter, availability filter, book cards. */
public class CataloguePage extends BasePage {

    private static final By SEARCH_INPUT = By.cssSelector("form.filters input[name='q']");
    private static final By CATEGORY = By.cssSelector("form.filters select[name='category']");
    private static final By AVAILABLE_ONLY = By.cssSelector("form.filters input[name='available']");
    private static final By FILTER_BUTTON = By.cssSelector("form.filters button");
    private static final By BOOK_CARDS = By.cssSelector(".card-grid a.book-card");
    private static final By EMPTY_STATE = By.cssSelector(".empty-state");
    private static final By TITLE_COUNT = By.cssSelector(".page-head h1 .muted");
    private static final Pattern COUNT = Pattern.compile("(\\d+)\\s+titles?");

    public CataloguePage(WebDriver driver) {
        super(driver);
    }

    public CataloguePage open() {
        visit("/books");
        return this;
    }

    public CataloguePage search(String query) {
        type(SEARCH_INPUT, query);
        submitWith(driver.findElement(FILTER_BUTTON));
        return this;
    }

    public CataloguePage filterByCategory(String categoryName) {
        new Select(driver.findElement(CATEGORY)).selectByVisibleText(categoryName);
        submitWith(driver.findElement(FILTER_BUTTON));
        return this;
    }

    public CataloguePage showAvailableOnly() {
        WebElement box = driver.findElement(AVAILABLE_ONLY);
        if (!box.isSelected()) box.click();
        submitWith(driver.findElement(FILTER_BUTTON));
        return this;
    }

    public String searchBoxValue() {
        return driver.findElement(SEARCH_INPUT).getDomProperty("value");
    }

    /** The "(N titles)" counter next to the heading: total matches across all pages. */
    public int totalTitles() {
        Matcher m = COUNT.matcher(driver.findElement(TITLE_COUNT).getText());
        if (!m.find()) throw new IllegalStateException("No title counter on the catalogue page");
        return Integer.parseInt(m.group(1));
    }

    public List<String> bookTitles() {
        return driver.findElements(BOOK_CARDS).stream().map(c -> c.findElement(By.tagName("h3")).getText().trim()).toList();
    }

    public List<String> bookAuthors() {
        return driver.findElements(BOOK_CARDS).stream().map(c -> c.findElement(By.cssSelector("p.muted")).getText().trim()).toList();
    }

    public List<String> categoryTags() {
        return driver.findElements(BOOK_CARDS).stream().map(c -> c.findElement(By.cssSelector(".tag")).getText().trim()).toList();
    }

    /** Availability badges, e.g. "3 / 4 available". */
    public List<String> availabilityBadges() {
        return driver.findElements(BOOK_CARDS).stream().map(c -> c.findElement(By.cssSelector(".availability")).getText().trim()).toList();
    }

    public boolean showsEmptyState() {
        return !driver.findElements(EMPTY_STATE).isEmpty();
    }

    public String emptyStateText() {
        return driver.findElement(EMPTY_STATE).getText().trim();
    }

    public BookDetailPage openBook(String title) {
        WebElement card = driver.findElements(BOOK_CARDS).stream()
                .filter(c -> c.findElement(By.tagName("h3")).getText().trim().equals(title))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Book not in the catalogue: " + title));
        submitWith(card);
        return new BookDetailPage(driver);
    }
}
