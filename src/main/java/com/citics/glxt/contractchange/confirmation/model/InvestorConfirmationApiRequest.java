package com.citics.glxt.contractchange.confirmation.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** 投资者资产询证上游接口请求报文，不包含分页参数。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class InvestorConfirmationApiRequest {
    private String sysId;
    private String confirmBaseDate;
    private List<String> fundCodes;
}
