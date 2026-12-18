package com.paylink.fees.domain;
import java.math.BigDecimal;
public record TieredFeeStrategy(BigDecimal threshold,BigDecimal atOrBelow,BigDecimal above) implements FeeStrategy { public BigDecimal calculate(BigDecimal amount){return amount.compareTo(threshold)<=0?atOrBelow:above;} }
