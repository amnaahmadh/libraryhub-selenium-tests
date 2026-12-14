package com.libraryhub.support;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import com.libraryhub.base.BaseTest;

/**
 * Saves a PNG screenshot of the browser, and the page URL, when a test fails. Runs before
 * {@code @AfterEach} so the browser is still open. Jenkins archives target/screenshots and
 * attaches the files to the result e-mail.
 */
public class ScreenshotOnFailure implements AfterTestExecutionCallback {

    public static final Path DIRECTORY = Path.of("target", "screenshots");

    @Override
    public void afterTestExecution(ExtensionContext context) {
        if (context.getExecutionException().isEmpty()) return;
        if (!(context.getRequiredTestInstance() instanceof BaseTest test)) return;
        WebDriver driver = test.driver();
        if (driver == null) return;

        String name = context.getRequiredTestClass().getSimpleName() + "_" + context.getRequiredTestMethod().getName();
        try {
            Files.createDirectories(DIRECTORY);
            Path png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE).toPath();
            Path target = DIRECTORY.resolve(name + ".png");
            Files.copy(png, target, StandardCopyOption.REPLACE_EXISTING);
            System.err.println("[screenshot] " + target.toAbsolutePath() + " (page: " + driver.getCurrentUrl() + ")");
        } catch (IOException | RuntimeException e) {
            System.err.println("[screenshot] could not be saved for " + name + ": " + e.getMessage());
        }
    }
}
