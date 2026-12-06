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
import org.openqa.selenium.support.ui.Select;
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

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        driver.get("http://127.0.0.1:" + port + "/");

        // Wait for initial load complete (loading hidden)
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.id("loading")));

        // Verify filter controls exist
        By allFilter = By.cssSelector("#filters button.filter[data-filter='ALL']");
        By toReadFilter = By.cssSelector("#filters button.filter[data-filter='TO_READ']");
        By readingFilter = By.cssSelector("#filters button.filter[data-filter='READING']");
        By finishedFilter = By.cssSelector("#filters button.filter[data-filter='FINISHED']");

        wait.until(ExpectedConditions.presenceOfElementLocated(allFilter));
        wait.until(ExpectedConditions.presenceOfElementLocated(toReadFilter));
        wait.until(ExpectedConditions.presenceOfElementLocated(readingFilter));
        wait.until(ExpectedConditions.presenceOfElementLocated(finishedFilter));

        // Initial empty shelf
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("empty")));
        WebElement empty = driver.findElement(By.id("empty"));
        assertTrue(empty.getText().contains("No books yet"));

        // Add a book
        wait.until(ExpectedConditions.elementToBeClickable(By.id("title"))).sendKeys("Dune");
        driver.findElement(By.id("author")).sendKeys("Frank Herbert");

        WebElement statusSelect = wait.until(ExpectedConditions.elementToBeClickable(By.id("status")));
        new Select(statusSelect).selectByValue("TO_READ");

        wait.until(ExpectedConditions.elementToBeClickable(By.id("add-btn"))).click();

        // Count updates
        wait.until(ExpectedConditions.textToBe(By.id("count-ALL"), "1"));
        wait.until(ExpectedConditions.textToBe(By.id("count-TO_READ"), "1"));
        assertEquals("1", driver.findElement(By.id("count-TO_READ")).getText());

        // Filter to Reading -> empty state specific
        wait.until(ExpectedConditions.elementToBeClickable(readingFilter)).click();
        wait.until(ExpectedConditions.attributeContains(readingFilter, "class", "active"));

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("empty")));
        assertTrue(driver.findElement(By.id("empty")).getText().contains("No books in Reading"));

        // Switch back to All and change status via dropdown
        wait.until(ExpectedConditions.elementToBeClickable(allFilter)).click();
        wait.until(ExpectedConditions.attributeContains(allFilter, "class", "active"));
        wait.until(ExpectedConditions.textToBe(By.id("count-ALL"), "1"));

        wait.until(ExpectedConditions.presenceOfElementLocated(By.id("book-list")));
        List<WebElement> selects =
                wait.until(d -> {
                    List<WebElement> found = d.findElements(By.cssSelector("#book-list select"));
                    return found.isEmpty() ? null : found;
                });
        assertEquals(1, selects.size());

        new Select(selects.get(0)).selectByValue("FINISHED");

        wait.until(ExpectedConditions.textToBe(By.id("count-FINISHED"), "1"));
        wait.until(ExpectedConditions.textToBe(By.id("count-TO_READ"), "0"));
        assertEquals("0", driver.findElement(By.id("count-TO_READ")).getText());
    }
}