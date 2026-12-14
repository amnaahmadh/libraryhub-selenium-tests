package com.libraryhub.pages;

import java.net.URI;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import com.libraryhub.support.TestConfig;

/** Behaviour shared by every LibraryHub page: navigation, header, flash messages, form submission. */
public abstract class BasePage {

    private static final By HEADING = By.cssSelector("main h1");
    private static final By SUCCESS_ALERT = By.cssSelector("main .alert-success");
    private static final By ERROR_ALERT = By.cssSelector("main .alert-error");
    private static final By LOGOUT_BUTTON = By.cssSelector("header form[action='/logout'] button");
    private static final By PROFILE_LINK = By.cssSelector("header nav a[href='/profile']");
    private static final By NAV_LINKS = By.cssSelector("header nav a");

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, TestConfig.TIMEOUT);
    }

    /** Loads BASE_URL + path and waits until the page's main content is in the DOM. */
    protected void visit(String path) {
        driver.get(TestConfig.BASE_URL + path);
        waitUntilLoaded();
    }

    private void waitUntilLoaded() {
        wait.until(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));
        wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("footer")));
    }

    /**
     * Clicks a button that submits a form and waits for the server's response page: the old
     * document has to go stale and the new one has to finish rendering (it always ends with the footer).
     */
    protected void submitWith(WebElement button) {
        WebElement oldPage = driver.findElement(By.tagName("html"));
        button.click();
        waitForNewPage(oldPage);
    }

    protected void waitForNewPage(WebElement oldPage) {
        wait.until(d -> isDetached(oldPage));
        waitUntilLoaded();
    }

    /**
     * True once the element's document has been replaced. Chrome reports this either as a stale
     * element or, while the new document is being swapped in, as "Node ... does not belong to the
     * document"; Selenium's own stalenessOf() only understands the first form.
     */
    private static boolean isDetached(WebElement element) {
        try {
            element.isEnabled();
            return false;
        } catch (StaleElementReferenceException e) {
            return true;
        } catch (WebDriverException e) {
            if (isReplacedDocument(e)) return true;
            throw e;
        }
    }

    private static boolean isReplacedDocument(WebDriverException e) {
        return String.valueOf(e.getMessage()).contains("does not belong to the document");
    }

    /**
     * Replaces the text of an input. The element is looked up again on every attempt, so a page
     * that is replaced between "find" and "type" (stale element) is retried instead of failing.
     */
    protected void type(By field, String text) {
        String expected = text == null ? "" : text;
        // A wait of its own: ignoring()/withMessage() mutate the wait they are called on, and the
        // shared one would then report "could not type" for every later, unrelated timeout.
        new WebDriverWait(driver, TestConfig.TIMEOUT)
                .ignoring(StaleElementReferenceException.class)
                .withMessage(() -> "could not type into " + field)
                .until(d -> {
                    try {
                        WebElement input = d.findElement(field);
                        if (!input.isDisplayed()) return false;
                        input.clear();
                        input.sendKeys(expected);
                        return expected.equals(input.getDomProperty("value"));
                    } catch (NoSuchElementException e) {
                        return false;
                    } catch (WebDriverException e) {
                        if (isReplacedDocument(e)) return false;
                        throw e;
                    }
                });
    }

    // ---- what every page can report -------------------------------------------------------------

    public String pageTitle() {
        return driver.getTitle();
    }

    public String heading() {
        return driver.findElement(HEADING).getText().trim();
    }

    /** Path of the current URL, e.g. "/books" or "/admin". */
    public String currentPath() {
        return URI.create(driver.getCurrentUrl()).getPath();
    }

    public String currentUrl() {
        return driver.getCurrentUrl();
    }

    public String successMessage() {
        List<WebElement> alerts = driver.findElements(SUCCESS_ALERT);
        return alerts.isEmpty() ? "" : alerts.get(0).getText().trim();
    }

    /** Text of the error alert(s): flash errors and form-validation lists alike. */
    public String errorMessages() {
        return String.join("\n", driver.findElements(ERROR_ALERT).stream().map(e -> e.getText().trim()).toList());
    }

    public boolean isLoggedIn() {
        return !driver.findElements(LOGOUT_BUTTON).isEmpty();
    }

    public String loggedInUserName() {
        List<WebElement> link = driver.findElements(PROFILE_LINK);
        return link.isEmpty() ? "" : link.get(0).getText().trim();
    }

    public List<String> navigationLinks() {
        return driver.findElements(NAV_LINKS).stream().map(e -> e.getText().trim()).toList();
    }

    /**
     * Logs out and waits for the login page. On a busy CI host a click that lands while the page
     * is still settling can be dropped by Chrome, so the click is repeated (logout is idempotent)
     * until the server has redirected to /login.
     */
    public LoginPage logout() {
        WebDriverWait attempt = new WebDriverWait(driver, java.time.Duration.ofSeconds(5));
        for (int click = 1; !isLoggedOutOnLoginPage(); click++) {
            if (click > 3) throw new org.openqa.selenium.TimeoutException("logout did not reach /login after 3 clicks");
            try {
                List<WebElement> button = driver.findElements(LOGOUT_BUTTON);
                if (!button.isEmpty()) button.get(0).click();
                attempt.until(d -> isLoggedOutOnLoginPage());
            } catch (org.openqa.selenium.TimeoutException | StaleElementReferenceException e) {
                // page still settling or click dropped: check again and click once more
            } catch (WebDriverException e) {
                if (!isReplacedDocument(e)) throw e;
            }
        }
        waitUntilLoaded();
        return new LoginPage(driver);
    }

    private boolean isLoggedOutOnLoginPage() {
        try {
            return "/login".equals(currentPath()) && driver.findElements(LOGOUT_BUTTON).isEmpty();
        } catch (WebDriverException e) {
            if (isReplacedDocument(e)) return false;
            throw e;
        }
    }

    /** HTTP status shown by the application's error page (404, 403 ...), or "" on a normal page. */
    public String errorCode() {
        List<WebElement> code = driver.findElements(By.cssSelector(".error-code"));
        return code.isEmpty() ? "" : code.get(0).getText().trim();
    }

    public String leadText() {
        List<WebElement> lead = driver.findElements(By.cssSelector("main .lead"));
        return lead.isEmpty() ? "" : lead.get(0).getText().trim();
    }

    public String bodyText() {
        return driver.findElement(By.tagName("body")).getText();
    }
}
