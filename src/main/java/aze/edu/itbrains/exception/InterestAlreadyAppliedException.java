package aze.edu.itbrains.exception;

import java.time.LocalDate;

public class InterestAlreadyAppliedException extends BankException {

    public InterestAlreadyAppliedException(LocalDate lastInterestDate) {
        super("Bu ay üçün faiz artıq əlavə olunub (son tarix: " + lastInterestDate + ").");
    }
}
