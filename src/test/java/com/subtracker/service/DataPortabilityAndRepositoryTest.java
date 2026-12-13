package com.subtracker.service;

import com.subtracker.model.BillingCycle;
import com.subtracker.model.Category;
import com.subtracker.model.PaymentMethod;
import com.subtracker.model.Subscription;
import com.subtracker.model.SubscriptionStatus;
import com.subtracker.repository.SubscriptionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DataPortabilityAndRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void sqliteCrudHandlesSpecialCharactersAndQueries() throws Exception {
        Path dbFile = tempDir.resolve("test.db");
        DatabaseService db = new DatabaseService("jdbc:sqlite:" + dbFile.toAbsolutePath());
        db.initialize();

        SubscriptionRepository repo = new SubscriptionRepository(db);
        Subscription sub = new Subscription(
                null, "O'Reilly \"Tech\" 🚀", new BigDecimal("49.99"), "USD",
                BillingCycle.MONTHLY, null, LocalDate.of(2026, 1, 15),
                null, null, LocalDate.of(2026, 7, 15),
                Category.EDUCATION, PaymentMethod.CREDIT_CARD, SubscriptionStatus.ACTIVE,
                true, 7, "Notes with 'quotes', commas, and emoji 🔥"
        );

        Subscription inserted = repo.insert(sub);
        assertNotNull(inserted.getId());

        List<Subscription> all = repo.findAll();
        assertEquals(1, all.size());
        assertEquals("O'Reilly \"Tech\" 🚀", all.get(0).getName());
        assertEquals(new BigDecimal("49.99"), all.get(0).getAmount());

        repo.deleteById(inserted.getId());
        assertTrue(repo.findAll().isEmpty());
    }

    @Test
    void csvAndJsonRoundTripAndSkipMalformedRows() throws Exception {
        DataPortabilityService service = new DataPortabilityService();
        Subscription valid = new Subscription(
                null, "Cloud, Inc. \"Pro\" ☁️", new BigDecimal("19.50"), "USD",
                BillingCycle.MONTHLY, null, LocalDate.of(2026, 2, 1),
                null, null, LocalDate.of(2026, 7, 1),
                Category.CLOUD_DEV, PaymentMethod.PAYPAL, SubscriptionStatus.ACTIVE,
                true, 7, "Line 1, \"quoted\""
        );

        Path csvFile = tempDir.resolve("subs.csv");
        service.exportToCsv(List.of(valid), csvFile);

        // Append a malformed row to test graceful skipping
        String content = Files.readString(csvFile)
                + "Bad Row,-10.00,USD,MONTHLY,,2026-01-01,,,,OTHER,OTHER,ACTIVE,true,7,neg\n";
        Files.writeString(csvFile, content);

        DataPortabilityService.ImportResult csvResult = service.importFromCsv(csvFile);
        assertEquals(1, csvResult.imported().size());
        assertEquals(1, csvResult.skippedCount());
        assertEquals("Cloud, Inc. \"Pro\" ☁️", csvResult.imported().get(0).getName());

        Path jsonFile = tempDir.resolve("subs.json");
        service.exportToJson(List.of(valid), jsonFile);
        DataPortabilityService.ImportResult jsonResult = service.importFromJson(jsonFile);
        assertEquals(1, jsonResult.imported().size());
        assertEquals(0, jsonResult.skippedCount());
    }
}
