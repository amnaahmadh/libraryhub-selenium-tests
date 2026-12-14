package com.libraryhub.support;

import java.time.Duration;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.UnexpectedAlertBehaviour;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

/** Creates the Chrome browser used by every test. */
public final class DriverFactory {

    // The tests use only the W3C WebDriver protocol, not Chrome DevTools (CDP). When Chrome is older
    // or newer than the CDP versions bundled with Selenium, every session logs a harmless "Unable to
    // find CDP implementation" warning; silence it. Strong reference: JUL keeps loggers weakly.
    private static final Logger[] QUIET_LOGGERS = {
            Logger.getLogger("org.openqa.selenium.devtools.CdpVersionFinder"),
            Logger.getLogger("org.openqa.selenium.chromium.ChromiumDriver"),
    };

    static {
        for (Logger logger : QUIET_LOGGERS) logger.setLevel(Level.SEVERE);
    }

    private DriverFactory() {
    }

    public static WebDriver createChrome() {
        ChromeOptions options = new ChromeOptions();
        if (TestConfig.HEADLESS) {
            options.addArguments("--headless=new");
        }
        options.addArguments(
                "--window-size=1366,900",     // fixed viewport: same layout in every run
                "--no-sandbox",               // Chrome's sandbox needs privileges a container does not have
                "--disable-dev-shm-usage",    // Docker's /dev/shm is only 64 MB; use /tmp instead
                "--disable-gpu",
                "--disable-extensions",
                "--no-first-run",
                "--no-default-browser-check",
                "--lang=en-GB");
        // The application is served over plain HTTP; stop Chrome's password-leak and HTTPS-upgrade prompts.
        options.addArguments("--disable-features=PasswordLeakDetection,HttpsUpgrades,HttpsFirstBalancedModeAutoEnable");
        options.setPageLoadStrategy(PageLoadStrategy.NORMAL);
        // Tests handle the delete-confirmation dialog explicitly; any other dialog is a test failure.
        options.setUnhandledPromptBehaviour(UnexpectedAlertBehaviour.DISMISS_AND_NOTIFY);

        // A chromedriver on the PATH (as in the markhobson/maven-chrome image) is used as is; otherwise
        // Selenium Manager downloads a driver that matches the installed Chrome.
        ChromeDriver driver = new ChromeDriver(options);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
        driver.manage().timeouts().implicitlyWait(Duration.ZERO); // explicit waits only
        return driver;
    }
}
