package com.citics.glxt.contractchange.confirmation.model;

import lombok.Data;

/** 托管银行利息表 TPIF_YXCKLXSRJYJLX 的入库字段；金额按表结构使用字符串保存。 */
@Data
public class ConfirmationInterestDO {
    private Long id;
    private String instId;
    private String benchmarkDate;
    private String productCode;
    private String interestIncome;
    private String accruedInterest;
}
