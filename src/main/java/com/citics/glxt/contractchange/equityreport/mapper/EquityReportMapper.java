package com.citics.glxt.contractchange.equityreport.mapper;

import com.citics.glxt.contractchange.equityreport.model.EquityReportFund;
import org.apache.ibatis.annotations.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface EquityReportMapper {
    List<Long> selectIds(
            @Param("reportYear") String reportYear,
            @Param("productCode") String productCode,
            @Param("managerId") Long managerId);
    String selectApiUrl();
    List<Map<String, Object>> selectFunds(@Param("year") String year);
    int markLoaded(@Param("year") String year);
    int insertReport(@Param("year") String year, @Param("fundId") String fundId,
                     @Param("amount") BigDecimal amount);
}
