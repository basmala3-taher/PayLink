package com.paylink.fees.domain;
import java.math.BigDecimal;
public record FixedFeeStrategy(BigDecimal fixedFee) implements FeeStrategy { public BigDecimal calculate(BigDecimal amount){return fixedFee;} }
