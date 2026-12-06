package org.example.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.time.Duration;
import java.util.List;
import org.example.config.AppConfig;
import org.example.http.HttpServerBootstrap;
import org.example.persistence.FileBookRepository;
import org.example.persistence.JsonFileStore;
import org.example.service.BookService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

class DashboardFiltersE2E {

    private HttpServer server;
    private WebDriver driver;

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit();
        }
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void filterButtons_showCounts_andActiveState_updatesAfterAddAndStatusChange(@TempDir java.nio.file.Path tempDir)
            throws Exception {
        AppConfig config = new AppConfig(0, tempDir);
        FileBookRepository repo = new FileBookRepository(new JsonFileStore(config.dataFile()));
        repo.verifyStartup();
        server = HttpServerBootstrap.start(config, new BookService(repo));
        int port = server.getAddress().getPort();

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new");
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");
        driver = new ChromeDriver(options);

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(5));
        driver.get("http://127.0.0.1:" + port + "/");

        // Wait for initial load complete (loading hidden)
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.id("loading")));

        // Initial empty shelf
        WebElement empty = driver.findElement(By.id("empty"));
        wait.until(d -> !empty.getAttribute("hidden").equals("true"));
        assertTrue(empty.getText().contains("No books yet"));

        // Add a book
        driver.findElement(By.id("title")).sendKeys("Dune");
        driver.findElement(By.id("author")).sendKeys("Frank Herbert");
        driver.findElement(By.id("status")).sendKeys("To Read");
        driver.findElement(By.id("add-btn")).click();

        // Count updates
        wait.until(ExpectedConditions.textToBe(By.id("count-ALL"), "1"));
        assertEquals("1", driver.findElement(By.id("count-TO_READ")).getText());

        // Filter to Reading -> empty state specific
        driver.findElement(By.cssSelector("#filters .filter[data-filter='READING']")).click();
        wait.until(ExpectedConditions.attributeContains(
                By.cssSelector("#filters .filter[data-filter='READING']"), "class", "active"));

        wait.until(d -> !driver.findElement(By.id("empty")).getAttribute("hidden").equals("true"));
        assertTrue(driver.findElement(By.id("empty")).getText().contains("No books in Reading"));

        // Switch back to All and change status via dropdown
        driver.findElement(By.cssSelector("#filters .filter[data-filter='ALL']")).click();
        wait.until(ExpectedConditions.textToBe(By.id("count-ALL"), "1"));

        List<WebElement> selects = driver.findElements(By.cssSelector("#book-list select"));
        assertEquals(1, selects.size());
        selects.get(0).sendKeys("Finished");

        wait.until(ExpectedConditions.textToBe(By.id("count-FINISHED"), "1"));
        assertEquals("0", driver.findElement(By.id("count-TO_READ")).getText());
    }
}
