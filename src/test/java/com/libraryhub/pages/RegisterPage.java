package com.libraryhub.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** /register */
public class RegisterPage extends BasePage {

    private static final By NAME = By.name("name");
    private static final By EMAIL = By.cssSelector("form[action='/register'] input[name='email']");
    private static final By PASSWORD = By.cssSelector("form[action='/register'] input[name='password']");
    private static final By CONFIRM = By.name("confirm");
    private static final By SUBMIT = By.cssSelector("form[action='/register'] button");

    public RegisterPage(WebDriver driver) {
        super(driver);
    }

    public RegisterPage open() {
        visit("/register");
        return this;
    }

    public RegisterPage register(String name, String email, String password, String confirm) {
        type(NAME, name);
        type(EMAIL, email);
        type(PASSWORD, password);
        type(CONFIRM, confirm);
        submitWith(driver.findElement(SUBMIT));
        return this;
    }

    public RegisterPage register(String name, String email, String password) {
        return register(name, email, password, password);
    }

    public boolean isFormDisplayed() {
        return !driver.findElements(SUBMIT).isEmpty();
    }
}
