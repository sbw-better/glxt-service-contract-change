package com.citics.glxt.contractchange.confirmation.model;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 托管银行利息上游响应中本功能使用的字段。 */
@Data
public class CustodyInterestApiResponse {
    private Boolean success;
    private Integer code;
    private String message;
    private List<DataRow> data;

    @Data
    public static class DataRow {
        private String baseDate;
        private String productCode;
        private String productName;
        private BigDecimal interestIncome;
        private BigDecimal accruedInterest;
    }
}
