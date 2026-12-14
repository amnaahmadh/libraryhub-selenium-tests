package com.libraryhub.pages;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** /books/:id : details, borrow / return for members, edit / delete for the admin. */
public class BookDetailPage extends BasePage {

    private static final By TITLE = By.cssSelector(".book-detail h1");
    private static final By AUTHOR = By.cssSelector(".book-detail .lead");
    private static final By AVAILABILITY = By.cssSelector(".book-detail .availability");
    private static final By BORROW = By.xpath("//form[@action='/loans']/button");
    private static final By RETURN = By.xpath("//aside//form[contains(@action,'/return')]/button");
    private static final By LOGIN_TO_BORROW = By.xpath("//aside//a[normalize-space()='Log in to borrow']");
    private static final By EDIT = By.xpath("//aside//a[normalize-space()='Edit book']");
    private static final By DELETE = By.cssSelector("aside form.confirm-delete button");
    private static final Pattern COPIES = Pattern.compile("(\\d+) of (\\d+) copies available");

    public BookDetailPage(WebDriver driver) {
        super(driver);
    }

    public BookDetailPage open(int bookId) {
        visit("/books/" + bookId);
        return this;
    }

    /** Numeric id taken from the URL /books/{id}. */
    public int bookId() {
        String[] parts = currentPath().split("/");
        return Integer.parseInt(parts[parts.length - 1]);
    }

    public String title() {
        return driver.findElement(TITLE).getText().trim();
    }

    /** "by Robert C. Martin" -> "Robert C. Martin" */
    public String author() {
        return driver.findElement(AUTHOR).getText().trim().replaceFirst("^by\\s+", "");
    }

    /** Value of a row in the details table: ISBN, Publisher, Published, Availability. */
    public String detail(String label) {
        return driver.findElement(By.xpath("//table[contains(@class,'kv')]//tr[th[normalize-space()='" + label + "']]/td"))
                .getText().trim();
    }

    public int availableCopies() {
        return copies(1);
    }

    public int totalCopies() {
        return copies(2);
    }

    private int copies(int group) {
        Matcher m = COPIES.matcher(driver.findElement(AVAILABILITY).getText());
        if (!m.find()) throw new IllegalStateException("Unexpected availability text");
        return Integer.parseInt(m.group(group));
    }

    public boolean offersLoginToBorrow() {
        return !driver.findElements(LOGIN_TO_BORROW).isEmpty();
    }

    public boolean offersBorrow() {
        return !driver.findElements(BORROW).isEmpty();
    }

    public boolean offersReturn() {
        return !driver.findElements(RETURN).isEmpty();
    }

    public boolean offersAdminActions() {
        return !driver.findElements(EDIT).isEmpty() && !driver.findElements(DELETE).isEmpty();
    }

    public BookDetailPage borrow() {
        submitWith(driver.findElement(BORROW));
        return this;
    }

    public BookDetailPage returnBook() {
        submitWith(driver.findElement(RETURN));
        return new BookDetailPage(driver);
    }

    public BookFormPage edit() {
        submitWith(driver.findElement(EDIT));
        return new BookFormPage(driver);
    }

    /** Clicks "Delete book", accepts the browser's confirmation dialog and waits for the catalogue. */
    public CataloguePage deleteAndConfirm() {
        WebElement oldPage = driver.findElement(By.tagName("html"));
        driver.findElement(DELETE).click();
        wait.until(ExpectedConditions.alertIsPresent()).accept();
        waitForNewPage(oldPage);
        return new CataloguePage(driver);
    }

    /** Clicks "Delete book" but cancels the confirmation dialog: nothing must be deleted. */
    public String deleteAndCancel() {
        driver.findElement(DELETE).click();
        var alert = wait.until(ExpectedConditions.alertIsPresent());
        String text = alert.getText();
        alert.dismiss();
        return text;
    }
}
