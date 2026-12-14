package com.libraryhub.pages;

import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** /categories (admin only): list, create and delete categories. */
public class CategoriesPage extends BasePage {

    private static final By NAMES = By.cssSelector("table.table tbody tr td:first-child a");
    private static final By NAME_INPUT = By.cssSelector("form[action='/categories'] input[name='name']");
    private static final By DESCRIPTION_INPUT = By.cssSelector("form[action='/categories'] input[name='description']");
    private static final By CREATE = By.cssSelector("form[action='/categories'] button");

    public CategoriesPage(WebDriver driver) {
        super(driver);
    }

    public CategoriesPage open() {
        visit("/categories");
        return this;
    }

    public List<String> categoryNames() {
        return driver.findElements(NAMES).stream().map(e -> e.getText().trim()).toList();
    }

    public CategoriesPage create(String name, String description) {
        type(NAME_INPUT, name);
        type(DESCRIPTION_INPUT, description);
        submitWith(driver.findElement(CREATE));
        return this;
    }

    /** Number in the "Books" column of the category's row. */
    public int bookCount(String name) {
        return Integer.parseInt(row(name).findElement(By.cssSelector("td:nth-child(3)")).getText().trim());
    }

    public CategoriesPage deleteAndConfirm(String name) {
        WebElement oldPage = driver.findElement(By.tagName("html"));
        row(name).findElement(By.cssSelector("form.confirm-delete button")).click();
        wait.until(ExpectedConditions.alertIsPresent()).accept();
        waitForNewPage(oldPage);
        return this;
    }

    private WebElement row(String name) {
        return driver.findElement(By.xpath("//table[contains(@class,'table')]//tr[td[1][normalize-space()='" + name + "']]"));
    }
}
