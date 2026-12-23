package com.citics.glxt.contractchange.confirmation.model;

import lombok.Data;

import java.util.List;

/** 投资者资产询证上游响应字段。 */
@Data
public class InvestorConfirmationApiResponse {
    private Integer code;
    private String msg;
    private Long total;
    private Long pageNum;
    private Long pageSize;
    private Long pages;
    private List<Row> rows;
    private String traceId;

    @Data
    public static class Row {
        private String confirmBaseDate;
        private String fundCode;
        private String fundName;
        private String investorName;
        private String fundAcco;
        private String remainShares;
        private String actualNetValue;
        private String virtualNav;
    }
}
