package com.citics.glxt.contractchange.confirmation.config;

/** 询证上游接口地址在 TSYSPARAM 中对应的配置项。 */
public enum ConfirmationApiConfig {
    CUSTODY_INTEREST(935),
    INVESTOR_ASSETS(936),
    DETAIL_FEES(937);

    private final int parameterId;

    ConfirmationApiConfig(int parameterId) {
        this.parameterId = parameterId;
    }

    public int getParameterId() {
        return parameterId;
    }
}
