package com.citics.glxt.contractchange.equityreport.model;

import java.math.BigDecimal;
import java.util.List;

/** 上游接口响应，仅声明本流程使用的字段。 */
public class EquityReportApiResponse {
    private Boolean success;
    private String message;
    private List<Data> data;

    public Boolean getSuccess() {
        return success;
    }

    public void setSuccess(Boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public List<Data> getData() {
        return data;
    }

    public void setData(List<Data> data) {
        this.data = data;
    }

    public static class Data {
        private String fundId;
        private BigDecimal periodEndDateAmountOfPayment;

        public String getFundId() {
            return fundId;
        }

        public void setFundId(String fundId) {
            this.fundId = fundId;
        }

        public BigDecimal getPeriodEndDateAmountOfPayment() {
            return periodEndDateAmountOfPayment;
        }

        public void setPeriodEndDateAmountOfPayment(BigDecimal periodEndDateAmountOfPayment) {
            this.periodEndDateAmountOfPayment = periodEndDateAmountOfPayment;
        }
    }
}
