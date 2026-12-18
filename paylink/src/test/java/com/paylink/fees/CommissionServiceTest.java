package com.paylink.fees;
import com.paylink.fees.application.CommissionService; import org.junit.jupiter.api.Test; import java.math.BigDecimal; import static org.junit.jupiter.api.Assertions.*;
class CommissionServiceTest { private final CommissionService service=new CommissionService();
 @Test void paysFortyPercentOfFee(){assertEquals(0,new BigDecimal("1.00").compareTo(service.calculateCommission(new BigDecimal("2.50"))));}
 @Test void rejectsNegativeFee(){assertThrows(IllegalArgumentException.class,()->service.calculateCommission(new BigDecimal("-0.01")));}
}
