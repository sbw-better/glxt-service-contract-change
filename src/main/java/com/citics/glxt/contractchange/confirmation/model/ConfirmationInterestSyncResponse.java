package com.citics.glxt.contractchange.confirmation.model;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 托管银行利息接口和本地入库结果摘要。 */
@Data
@AllArgsConstructor
public class ConfirmationInterestSyncResponse {
    private int savedCount;
    private int skippedNullInterestCount;
    private boolean existingDataPreserved;
}
