package com.citics.glxt.contractchange.confirmation.model;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/** 费用明细查询上游请求。 */
@Data
@AllArgsConstructor
public class DetailFeeApiRequest {
    private List<String> vcProductCodeList;
    private String dateType;
    private String startTime;
    private String endTime;
    private Integer queryType;
    private List<String> feeTypes;
    private Integer ffjdmFlg;
    private String mode;
    private List<String> needColumns;
    private Integer pageNum;
    private Integer pageSize;
}
