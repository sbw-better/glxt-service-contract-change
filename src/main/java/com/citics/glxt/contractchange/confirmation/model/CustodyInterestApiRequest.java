package com.citics.glxt.contractchange.confirmation.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** 托管银行利息上游接口的请求报文。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustodyInterestApiRequest {
    private String baseDate;
    private List<String> productCodes;
}
