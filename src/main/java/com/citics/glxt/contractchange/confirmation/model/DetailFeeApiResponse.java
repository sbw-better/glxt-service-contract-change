package com.citics.glxt.contractchange.confirmation.model;

import lombok.Data;

import java.util.List;

/** 费用明细查询上游响应中本功能使用的字段。 */
@Data
public class DetailFeeApiResponse {
    private Integer code;
    private String message;
    private PageData data;

    @Data
    public static class PageData {
        private Long total;
        private Long pageNum;
        private Long pageSize;
        private Long pages;
        private List<Row> list;
    }

    @Data
    public static class Row {
        private String fcpdm;
        private String jtglf;
        private String zfglf;
        private String wzfglf;
        private String jtyjbc;
        private String zfyjbc;
        private String wzfyjbc;
        private String jttgf;
        private String zftgf;
        private String wzftgf;
        private String jtxzfwf;
        private String zfxzfwf;
        private String wzfxzfwf;
        private String jtxsfwf;
        private String zfxsfwf;
        private String wzfxsfwf;
    }
}
