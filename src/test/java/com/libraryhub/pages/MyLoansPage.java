package com.libraryhub.pages;

import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** /loans/my : the logged-in member's loans. */
public class MyLoansPage extends BasePage {

    private static final By ROWS = By.cssSelector("table.table tbody tr");
    private static final By SLOTS = By.cssSelector(".page-head .muted");

    public MyLoansPage(WebDriver driver) {
        super(driver);
    }

    public MyLoansPage open() {
        visit("/loans/my");
        return this;
    }

    public List<String> borrowedTitles() {
        return driver.findElements(ROWS).stream().map(r -> r.findElement(By.cssSelector("td a")).getText().trim()).toList();
    }

    /** Status badge of the loan of the given book: "On loan", "Overdue" or "Returned dd Mon yyyy". */
    public String statusOf(String title) {
        return row(title).findElement(By.cssSelector(".badge")).getText().trim();
    }

    /** e.g. "1 of 3 loan slots used · Fine: Rs. 10/day late" */
    public String slotsText() {
        return driver.findElement(SLOTS).getText().trim();
    }

    public MyLoansPage returnBook(String title) {
        submitWith(row(title).findElement(By.xpath(".//form[contains(@action,'/return')]/button")));
        return this;
    }

    private WebElement row(String title) {
        return driver.findElement(By.xpath("//table[contains(@class,'table')]//tbody/tr[td[1]/a[normalize-space()='" + title + "']]"));
    }
}
