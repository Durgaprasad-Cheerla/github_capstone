package org.example.ui;

import org.example.testsupport.TestAppFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DashboardFiltersE2E {

    @TempDir
    Path tempDir;

    private TestAppFactory.RunningApp app;
    private WebDriver driver;

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit();
        }
        if (app != null) {
            app.stop();
        }
    }

    private void start() throws Exception {
        app = TestAppFactory.start(tempDir);
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        driver = new ChromeDriver(options);
        driver.get(app.baseUrl() + "/");
        new WebDriverWait(driver, Duration.ofSeconds(5))
                .until(ExpectedConditions.invisibilityOfElementLocated(By.id("loading")));
    }

    @Test
    @DisplayName("SCRUM-240 AC1/AC4: empty shelf shows All=0 and filter-specific empty message")
    void emptyShelf_countsAndEmptyState() throws Exception {
        start();

        assertEquals("0", driver.findElement(By.id("count-ALL")).getText());
        driver.findElement(By.cssSelector("button.filter[data-filter='READING']")).click();

        WebElement empty = driver.findElement(By.id("empty"));
        assertFalse(Boolean.parseBoolean(empty.getAttribute("hidden")), "empty should be visible");
        assertTrue(empty.getText().contains("No books in Reading"));
    }

    @Test
    @DisplayName("SCRUM-240 AC2/AC3/AC5/AC6: filtering and counts update after add and status change")
    void addBook_filterAndChangeStatus_updatesWithoutReload() throws Exception {
        start();

        String initialUrl = driver.getCurrentUrl();

        driver.findElement(By.id("title")).sendKeys("Dune");
        driver.findElement(By.id("author")).sendKeys("Frank Herbert");
        driver.findElement(By.id("status")).sendKeys("To Read");
        driver.findElement(By.id("add-btn")).click();

        new WebDriverWait(driver, Duration.ofSeconds(5))
                .until(ExpectedConditions.textToBePresentInElementLocated(By.id("count-ALL"), "1"));

        // Filter To Read and verify list only shows the book
        driver.findElement(By.cssSelector("button.filter[data-filter='TO_READ']")).click();
        WebElement toReadBtn = driver.findElement(By.cssSelector("button.filter[data-filter='TO_READ']"));
        assertTrue(toReadBtn.getAttribute("class").contains("active"));

        assertEquals(1, driver.findElements(By.cssSelector("#book-list li")).size());
        assertTrue(driver.findElement(By.cssSelector("#book-list li")).getText().contains("Dune"));

        // Change status to Finished
        WebElement statusSelect = driver.findElement(By.cssSelector("#book-list li select"));
        statusSelect.sendKeys("Finished");

        new WebDriverWait(driver, Duration.ofSeconds(5))
                .until(ExpectedConditions.textToBePresentInElementLocated(By.id("count-FINISHED"), "1"));

        // Now To Read should be 0
        assertEquals("0", driver.findElement(By.id("count-TO_READ")).getText());

        // Switch to Finished filter and verify book appears
        driver.findElement(By.cssSelector("button.filter[data-filter='FINISHED']")).click();
        assertEquals(1, driver.findElements(By.cssSelector("#book-list li")).size());

        // Verify no full page reload (URL unchanged)
        assertEquals(initialUrl, driver.getCurrentUrl());
    }
}
