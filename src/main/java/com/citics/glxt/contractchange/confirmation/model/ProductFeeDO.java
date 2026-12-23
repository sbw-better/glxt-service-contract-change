package com.citics.glxt.contractchange.confirmation.model;

import lombok.Data;

/** TPIF_CPFYLB 产品费用数据。 */
@Data
public class ProductFeeDO {
    private Long id;
    private String instId;
    private Integer feeType;
    private String benchmarkDate;
    private String productCode;
    private String accruedFee;
    private String paidFee;
    private String unpaidFee;
}
