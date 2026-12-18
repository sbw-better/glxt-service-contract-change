package com.citics.glxt.contractchange.equityreport.model;

import java.util.List;

public class EquityReportRequest {
    private List<EquityReportFund> fundParamList;
    private String periodStartDate;
    private String periodEndDate;

    public List<EquityReportFund> getFundParamList() {
        return fundParamList;
    }

    public void setFundParamList(List<EquityReportFund> fundParamList) {
        this.fundParamList = fundParamList;
    }

    public String getPeriodStartDate() {
        return periodStartDate;
    }

    public void setPeriodStartDate(String periodStartDate) {
        this.periodStartDate = periodStartDate;
    }

    public String getPeriodEndDate() {
        return periodEndDate;
    }

    public void setPeriodEndDate(String periodEndDate) {
        this.periodEndDate = periodEndDate;
    }
}
