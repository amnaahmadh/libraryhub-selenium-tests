package com.libraryhub.base;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.openqa.selenium.WebDriver;

import com.libraryhub.pages.LoginPage;
import com.libraryhub.support.DriverFactory;
import com.libraryhub.support.ScreenshotOnFailure;
import com.libraryhub.support.TestConfig;

/**
 * Every test gets its own fresh headless Chrome session (no cookies, no login carried over), so
 * the tests are independent and can run in any order.
 */
@ExtendWith(ScreenshotOnFailure.class)
public abstract class BaseTest {

    private WebDriver driver;

    @BeforeEach
    void startBrowser() {
        driver = DriverFactory.createChrome();
    }

    @AfterEach
    void closeBrowser() {
        if (driver != null) {
            driver.quit();
            driver = null;
        }
    }

    public WebDriver driver() {
        return driver;
    }

    protected LoginPage loginAsAdmin() {
        return new LoginPage(driver).open().loginAs(TestConfig.ADMIN_EMAIL, TestConfig.ADMIN_PASSWORD);
    }

    protected LoginPage loginAsMember() {
        return new LoginPage(driver).open().loginAs(TestConfig.MEMBER_EMAIL, TestConfig.MEMBER_PASSWORD);
    }
}
