package com.paylink.fees;
import com.paylink.fees.domain.*; import org.junit.jupiter.api.Test; import java.math.BigDecimal; import static org.junit.jupiter.api.Assertions.*;
class FeeStrategyTest {
 @Test void fixedFeeIsConstant(){assertEquals(0,new FixedFeeStrategy(new BigDecimal("2.50")).calculate(new BigDecimal("300")).compareTo(new BigDecimal("2.50")));}
 @Test void percentageFeeHonorsMinimum(){assertEquals(0,new PercentageFeeStrategy(new BigDecimal("0.015"),new BigDecimal("1.00")).calculate(new BigDecimal("20")).compareTo(new BigDecimal("1.00")));}
 @Test void tieredFeeUsesUpperTierAboveThreshold(){assertEquals(0,new TieredFeeStrategy(new BigDecimal("200"),new BigDecimal("2"),new BigDecimal("4")).calculate(new BigDecimal("201")).compareTo(new BigDecimal("4")));}
}
