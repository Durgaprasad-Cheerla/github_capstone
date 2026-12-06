package org.example.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.example.config.AppConfig;
import org.example.http.HttpServerBootstrap;
import org.example.persistence.FileBookRepository;
import org.example.persistence.JsonFileStore;
import org.example.service.BookService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.openqa.selenium.chrome.ChromeDriver;

class DashboardE2E {

    @TempDir
    Path tempDir;

    private HttpServer server;
    private WebDriver driver;

    private URI baseUrl() {
        int port = server.getAddress().getPort();
        return URI.create("http://" + AppConfig.HOST + ":" + port + "/");
    }

    @BeforeEach
    void setUp() throws Exception {
        AppConfig cfg = new AppConfig(0, tempDir);
        FileBookRepository repo = new FileBookRepository(new JsonFileStore(cfg.dataFile()));
        repo.verifyStartup();
        server = HttpServerBootstrap.start(cfg, new BookService(repo));

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        driver = new ChromeDriver(options);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(10));
    }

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
    void filtersShowAndCountsUpdateAfterAddAndStatusChange() {
        driver.get(baseUrl().toString());
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));

        // Wait for filter bar
        WebElement filters = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("filters")));
        assertTrue(filters.isDisplayed());

        // Initial empty shelf message
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("emptyState")));

        // Add a book
        driver.findElement(By.id("title")).sendKeys("Dune");
        driver.findElement(By.id("author")).sendKeys("Frank Herbert");
        WebElement statusSelect = driver.findElement(By.id("status"));
        statusSelect.findElement(By.cssSelector("option[value='TO_READ']")).click();
        driver.findElement(By.id("addBookBtn")).click();

        // Count should become 1 on All and To Read
        wait.until(d -> d.findElement(By.id("filter-all")).getText().contains("(1)"));
        wait.until(d -> d.findElement(By.id("filter-to_read")).getText().contains("(1)"));

        // Switch to Finished (empty)
        driver.findElement(By.id("filter-finished")).click();
        wait.until(d -> d.findElement(By.id("emptyState")).getText().toLowerCase().contains("finished"));

        // Switch to To Read and update status dropdown in first row
        driver.findElement(By.id("filter-to_read")).click();
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("#booksList .book")));

        WebElement firstStatus = driver.findElement(By.cssSelector("#booksList .book select"));
        firstStatus.findElement(By.cssSelector("option[value='FINISHED']")).click();

        // Counts should update: To Read 0, Finished 1, All 1
        wait.until(d -> d.findElement(By.id("filter-to_read")).getText().contains("(0)"));
        wait.until(d -> d.findElement(By.id("filter-finished")).getText().contains("(1)"));
        wait.until(d -> d.findElement(By.id("filter-all")).getText().contains("(1)"));

        // Finished filter shows the book
        driver.findElement(By.id("filter-finished")).click();
        List<WebElement> rows = wait.until(d -> d.findElements(By.cssSelector("#booksList .book")));
        assertEquals(1, rows.size());
    }
}
