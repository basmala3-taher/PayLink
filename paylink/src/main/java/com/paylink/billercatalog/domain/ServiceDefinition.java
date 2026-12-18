package com.paylink.billercatalog.domain;
import java.math.BigDecimal;
public record ServiceDefinition(Long id, String billerCode, String code, String name,
                                BigDecimal minimumAmount, BigDecimal maximumAmount,
                                boolean active) { }
