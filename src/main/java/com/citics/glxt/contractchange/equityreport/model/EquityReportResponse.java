package com.citics.glxt.contractchange.equityreport.model;

/** 本服务股权年报调用结果，不包含上游接口返回数据。 */
public class EquityReportResponse {
    private boolean success;
    private String message;

    public EquityReportResponse() {
    }

    public EquityReportResponse(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
