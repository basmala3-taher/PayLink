package com.paylink.fees.domain;
import java.math.BigDecimal;
public record PercentageFeeStrategy(BigDecimal rate,BigDecimal minimum) implements FeeStrategy { public BigDecimal calculate(BigDecimal amount){return amount.multiply(rate).max(minimum);} }
