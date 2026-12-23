package com.citics.glxt.contractchange.confirmation.model;

import lombok.Data;

/** 投资者资产表 TPIF_TZZZCLB 的入库字段。 */
@Data
public class InvestorConfirmationDO {
    private String instId;
    private String confirmBaseDate;
    private String fundCode;
    private String investorName;
    private String remainShares;
    private String actualNetValue;
    private String virtualNav;
}
