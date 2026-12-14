
package com.ridehailing.model.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Objects;

public final class Money {

    public static final Money ZERO = new Money(BigDecimal.ZERO);

    private final BigDecimal amount;

    // Private constructor: objects must be created using of()
    private Money(BigDecimal amount) {

        Objects.requireNonNull(amount, "Amount cannot be null");

        BigDecimal rounded = amount.setScale(2, RoundingMode.HALF_UP);

        if (rounded.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "Money cannot be negative"
            );
        }

        this.amount = rounded;
    }

    // Overloaded factory methods
    public static Money of(long amount) {
        return new Money(BigDecimal.valueOf(amount));
    }

    public static Money of(String amount) {
        return new Money(new BigDecimal(amount));
    }

    public static Money of(BigDecimal amount) {
        return new Money(amount);
    }

    public Money plus(Money other) {
        return new Money(this.amount.add(other.amount));
    }

    public Money minus(Money other) {
        return new Money(this.amount.subtract(other.amount));
    }

    public Money times(double multiplier) {
        if (!Double.isFinite(multiplier)) {
            throw new IllegalArgumentException("Invalid multiplier");
        }

        return new Money(
            this.amount.multiply(BigDecimal.valueOf(multiplier))
        );
    }

    public Money percent(int percentage) {
        BigDecimal result = this.amount
            .multiply(BigDecimal.valueOf(percentage))
            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        return new Money(result);
    }

    public boolean isGreaterThan(Money other) {
        return this.amount.compareTo(other.amount) > 0;
    }

    public boolean isLessThan(Money other) {
        return this.amount.compareTo(other.amount) < 0;
    }

    public Money max(Money other) {
        return isGreaterThan(other) ? this : other;
    }

    public Money min(Money other) {
        return isLessThan(other) ? this : other;
    }

    public boolean isZero() {
        return amount.compareTo(BigDecimal.ZERO) == 0;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;

        if (!(obj instanceof Money)) return false;

        Money other = (Money) obj;

        return amount.compareTo(other.amount) == 0;
    }

    @Override
    public int hashCode() {
        return amount.stripTrailingZeros().hashCode();
    }

    @Override
    public String toString() {
        NumberFormat formatter =
            NumberFormat.getNumberInstance(Locale.US);

        formatter.setMinimumFractionDigits(2);
        formatter.setMaximumFractionDigits(2);

        return "₹" + formatter.format(amount);
    }
}
