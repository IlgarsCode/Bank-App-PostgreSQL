package aze.edu.itbrains;

import aze.edu.itbrains.service.BankService;
import aze.edu.itbrains.service.InMemoryAccountRepository;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BankAppTest {

    private final InMemoryAccountRepository repository = new InMemoryAccountRepository();

    private String run(String input) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        BankService service = new BankService(repository, Clock.systemUTC());
        new BankApp(service, new Scanner(input), new PrintStream(output, true, StandardCharsets.UTF_8)).run();
        return output.toString(StandardCharsets.UTF_8);
    }

    @Test
    void fullScenario() {
        String output = run(String.join("\n",
                "1", "AZ001", "1000", "saving",
                "2", "AZ001", "500",
                "3", "AZ001", "200",
                "4", "AZ001",
                "0", ""));

        assertTrue(output.contains("Hesab yaradıldı: AZ001"), output);
        assertTrue(output.contains("Yeni balans: 1500.00 AZN"), output);
        assertTrue(output.contains("Yeni balans: 1300.00 AZN"), output);
        assertEquals(new BigDecimal("1300.00"), repository.stored("AZ001").getBalance());
    }

    @Test
    void nonNumericAmountIsAskedAgainInsteadOfCrashing() {
        String output = run(String.join("\n",
                "1", "AZ001", "100", "checking",
                "2", "AZ001", "abc", "25,50",
                "0", ""));

        assertTrue(output.contains("Yanlış məbləğ!"), output);
        assertEquals(new BigDecimal("125.50"), repository.stored("AZ001").getBalance());
    }

    @Test
    void invalidAccountTypeIsAskedAgain() {
        run(String.join("\n", "1", "AZ001", "10", "gold", "checking", "0", ""));
        assertEquals("checking", repository.stored("AZ001").getType().getDbValue());
    }

    @Test
    void negativeAmountShowsErrorAndKeepsBalance() {
        String output = run(String.join("\n",
                "1", "AZ001", "100", "checking",
                "3", "AZ001", "-500",
                "0", ""));

        assertTrue(output.contains("Məbləğ müsbət olmalıdır."), output);
        assertEquals(new BigDecimal("100.00"), repository.stored("AZ001").getBalance());
    }

    @Test
    void duplicateAccountNumberIsReportedBeforeAskingForBalance() {
        String output = run(String.join("\n",
                "1", "AZ001", "100", "saving",
                "1", "AZ001",
                "0", ""));

        assertTrue(output.contains("Bu nömrə ilə hesab artıq mövcuddur: AZ001"), output);
        assertEquals(new BigDecimal("100.00"), repository.stored("AZ001").getBalance());
    }

    @Test
    void unknownAccountShowsNotFound() {
        assertTrue(run("4\nXYZ99\n0\n").contains("Hesab tapılmadı: XYZ99"));
    }

    @Test
    void endOfInputExitsCleanly() {
        assertTrue(run("2\nAZ001").contains("Proqramdan çıxılır..."));
    }
}
