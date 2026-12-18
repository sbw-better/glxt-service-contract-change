package com.citics.glxt.contractchange.equityreport.model;

import java.util.List;

public class EquityReportFund {
    private String fundId;
    private String inceptionDate;
    private List<String> subFundIdList;
    public String getFundId() { return fundId; }
    public void setFundId(String fundId) { this.fundId = fundId; }
    public String getInceptionDate() { return inceptionDate; }
    public void setInceptionDate(String inceptionDate) { this.inceptionDate = inceptionDate; }
    public List<String> getSubFundIdList() { return subFundIdList; }
    public void setSubFundIdList(List<String> subFundIdList) { this.subFundIdList = subFundIdList; }
    public static EquityReportFund fromCsv(String fundId, String inceptionDate, String csv) {
        EquityReportFund fund = new EquityReportFund();
        fund.setFundId(fundId);
        fund.setInceptionDate(inceptionDate);
        if (csv != null && !csv.trim().isEmpty()) {
            List<String> ids = new java.util.ArrayList<>();
            for (String id : csv.split(",")) {
                if (!id.trim().isEmpty()) {
                    ids.add(id.trim());
                }
            }
            if (!ids.isEmpty()) fund.setSubFundIdList(ids);
        }
        return fund;
    }
}
