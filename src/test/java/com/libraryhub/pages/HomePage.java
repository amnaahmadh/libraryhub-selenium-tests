package com.libraryhub.pages;

import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** / : hero, live statistics read from MySQL, recently added books. */
public class HomePage extends BasePage {

    private static final By SEARCH_INPUT = By.cssSelector(".search-bar input[name='q']");
    private static final By SEARCH_BUTTON = By.cssSelector(".search-bar button");
    private static final By RECENT_TITLES = By.cssSelector(".card-grid .book-card h3");

    public HomePage(WebDriver driver) {
        super(driver);
    }

    public HomePage open() {
        visit("/");
        return this;
    }

    /** Number shown in the statistics tile with the given label, e.g. "Titles". */
    public int statistic(String label) {
        String xpath = "//div[contains(@class,'stat')][span[contains(@class,'stat-label') and normalize-space()='"
                + label + "']]/span[contains(@class,'stat-value')]";
        return Integer.parseInt(driver.findElement(By.xpath(xpath)).getText().trim());
    }

    public List<String> recentlyAddedTitles() {
        return driver.findElements(RECENT_TITLES).stream().map(e -> e.getText().trim()).toList();
    }

    public CataloguePage search(String query) {
        type(SEARCH_INPUT, query);
        submitWith(driver.findElement(SEARCH_BUTTON));
        return new CataloguePage(driver);
    }
}
