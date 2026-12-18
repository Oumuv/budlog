package dev.oumuv.budlog.summary;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class TrendDay {
    private LocalDate date;
    private BigDecimal bottleAmountMl;
    private int bottleCount;
    private long directMinutes;
    private BigDecimal storedMilkAmountMl;
    private int storageCount;
    private BigDecimal weightKg;
}
