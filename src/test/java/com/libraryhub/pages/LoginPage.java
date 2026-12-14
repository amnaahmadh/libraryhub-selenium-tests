package com.libraryhub.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** /login */
public class LoginPage extends BasePage {

    private static final By EMAIL = By.cssSelector("form[action='/login'] input[name='email']");
    private static final By PASSWORD = By.cssSelector("form[action='/login'] input[name='password']");
    private static final By SUBMIT = By.cssSelector("form[action='/login'] button");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public LoginPage open() {
        visit("/login");
        return this;
    }

    /** Submits the login form; afterwards the browser is on whatever page the server redirected to. */
    public LoginPage loginAs(String email, String password) {
        type(EMAIL, email);
        type(PASSWORD, password);
        submitWith(driver.findElement(SUBMIT));
        return this;
    }

    public boolean isDisplayed() {
        return currentPath().equals("/login") && !driver.findElements(SUBMIT).isEmpty();
    }

    public String prefilledEmail() {
        return driver.findElement(EMAIL).getDomProperty("value");
    }
}
