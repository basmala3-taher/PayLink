package com.paylink.fees.domain;
import java.math.BigDecimal;
public interface FeeStrategy { BigDecimal calculate(BigDecimal amount); }
