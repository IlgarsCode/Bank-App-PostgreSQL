package aze.edu.itbrains;

import aze.edu.itbrains.config.DatabaseConfig;
import aze.edu.itbrains.exception.BankException;
import aze.edu.itbrains.exception.DataAccessException;
import aze.edu.itbrains.model.Account;
import aze.edu.itbrains.model.AccountType;
import aze.edu.itbrains.repository.JdbcAccountRepository;
import aze.edu.itbrains.service.BankService;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.util.Optional;
import java.util.Scanner;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Console user interface and application entry point.
 * Reads user input, calls {@link BankService} and prints the results.
 */
public class BankApp {

    private static final Logger LOGGER = Logger.getLogger(BankApp.class.getName());

    private final BankService bankService;
    private final Scanner scanner;
    private final PrintStream out;

    public BankApp(BankService bankService, Scanner scanner, PrintStream out) {
        this.bankService = bankService;
        this.scanner = scanner;
        this.out = out;
    }

    public static void main(String[] args) {
        DatabaseConfig databaseConfig;
        try {
            databaseConfig = DatabaseConfig.fromEnvironment();
        } catch (IllegalStateException e) {
            System.err.println(e.getMessage());
            System.exit(1);
            return;
        }
        BankService bankService = new BankService(new JdbcAccountRepository(databaseConfig), Clock.systemDefaultZone());
        new BankApp(bankService, new Scanner(System.in), System.out).run();
    }

    public void run() {
        boolean running = true;
        while (running) {
            printMenu();
            try {
                String choice = readLine("Seçiminizi edin: ").trim();
                switch (choice) {
                    case "1" -> openAccount();
                    case "2" -> deposit();
                    case "3" -> withdraw();
                    case "4" -> checkBalance();
                    case "5" -> applyInterest();
                    case "0" -> running = false;
                    default -> out.println("Yanlış seçim!");
                }
            } catch (BankException e) {
                out.println(e.getMessage());
            } catch (DataAccessException e) {
                LOGGER.log(Level.FINE, "Database operation failed", e);
                out.println(e.getMessage() + " Verilənlər bazasının işlədiyini və DB_URL / DB_USER / DB_PASSWORD "
                        + "parametrlərini yoxlayın. Səbəb: " + rootCauseMessage(e));
            } catch (EndOfInputException e) {
                running = false;
            }
        }
        out.println("Proqramdan çıxılır...");
    }

    private void printMenu() {
        out.println();
        out.println("--- Bank Menyusu ---");
        out.println("1. Hesab açmaq");
        out.println("2. Pul yatırmaq");
        out.println("3. Pul çəkmək");
        out.println("4. Balansı yoxlamaq");
        out.println("5. Faiz əlavə etmək");
        out.println("0. Çıxış");
    }

    private void openAccount() {
        String accountNumber = bankService.requireAvailableAccountNumber(readLine("Hesab nömrəsi: "));
        BigDecimal initialBalance = readAmount("Başlanğıc balans: ");
        AccountType type = readAccountType();
        Account account = bankService.openAccount(accountNumber, type, initialBalance);
        out.println("Hesab yaradıldı: " + account.getAccountNumber()
                + " (" + account.getType().getDbValue() + "), balans: " + formatMoney(account.getBalance()));
    }

    private void deposit() {
        Account account = bankService.getAccount(readLine("Hesab nömrəsi: "));
        out.println("Cari balans: " + formatMoney(account.getBalance()));
        BigDecimal amount = readAmount("Yatırmaq istədiyiniz məbləğ: ");
        Account updated = bankService.deposit(account.getAccountNumber(), amount);
        out.println(formatMoney(amount) + " yükləndi. Yeni balans: " + formatMoney(updated.getBalance()));
    }

    private void withdraw() {
        Account account = bankService.getAccount(readLine("Hesab nömrəsi: "));
        out.println("Cari balans: " + formatMoney(account.getBalance()));
        BigDecimal amount = readAmount("Çıxarmaq istədiyiniz məbləğ: ");
        Account updated = bankService.withdraw(account.getAccountNumber(), amount);
        out.println(formatMoney(amount) + " çıxıldı. Yeni balans: " + formatMoney(updated.getBalance()));
    }

    private void checkBalance() {
        Account account = bankService.getAccount(readLine("Hesab nömrəsi: "));
        out.println("Hesab nömrəsi: " + account.getAccountNumber()
                + ", tip: " + account.getType().getDbValue()
                + ", balans: " + formatMoney(account.getBalance()));
    }

    private void applyInterest() {
        BankService.InterestResult result = bankService.applyInterest(readLine("Hesab nömrəsi: "));
        Account account = result.account();
        String accountName = account.getType() == AccountType.SAVING ? "Yığım hesabına" : "Cari hesaba";
        out.println(accountName + " faiz əlavə olundu: " + formatMoney(result.interest())
                + ". Yeni balans: " + formatMoney(account.getBalance()));
    }

    private AccountType readAccountType() {
        while (true) {
            Optional<AccountType> type = AccountType.fromValue(readLine("Hesab tipi (saving/checking): "));
            if (type.isPresent()) {
                return type.get();
            }
            out.println("Yanlış tip! 'saving' və ya 'checking' daxil edin.");
        }
    }

    /**
     * Reads a number until the input can be parsed. Both "10.50" and "10,50" are accepted.
     * Business rules (positive, max 2 decimals) are checked by the service/model.
     */
    private BigDecimal readAmount(String prompt) {
        while (true) {
            String input = readLine(prompt).trim().replace(',', '.');
            try {
                return new BigDecimal(input);
            } catch (NumberFormatException e) {
                out.println("Yanlış məbləğ! Rəqəm daxil edin (məsələn: 150.50).");
            }
        }
    }

    private String readLine(String prompt) {
        out.print(prompt);
        out.flush();
        if (!scanner.hasNextLine()) {
            throw new EndOfInputException();
        }
        return scanner.nextLine();
    }

    private static String formatMoney(BigDecimal amount) {
        return amount.setScale(Account.MONEY_SCALE, RoundingMode.HALF_EVEN).toPlainString() + " AZN";
    }

    private static String rootCauseMessage(Throwable e) {
        Throwable cause = e;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.getMessage();
    }

    /** Thrown when the input stream is closed (e.g. Ctrl+D), so the program can exit cleanly. */
    private static final class EndOfInputException extends RuntimeException {
    }
}
