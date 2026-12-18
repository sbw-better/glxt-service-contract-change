package com.citics.glxt.contractchange.equityreport.service;

import com.citics.glxt.contractchange.equityreport.mapper.EquityReportMapper;
import com.citics.glxt.contractchange.equityreport.model.EquityReportApiResponse;
import com.citics.glxt.contractchange.equityreport.model.EquityReportFund;
import com.citics.glxt.contractchange.equityreport.model.EquityReportRequest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.web.client.RestTemplate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class EquityReportServiceImpl implements EquityReportService {
    private final EquityReportMapper equityReportMapper;
    private final RestTemplate restTemplate;

    public EquityReportServiceImpl(EquityReportMapper equityReportMapper,
                                   RestTemplateBuilder restTemplateBuilder) {
        this.equityReportMapper = equityReportMapper;
        this.restTemplate = restTemplateBuilder.build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void fetchAndSave(String year) {
        validateYear(year);

        EquityReportRequest request = buildRequest(year);
        if (request.getFundParamList() == null || request.getFundParamList().isEmpty()) {
            throw new IllegalStateException("未查询到" + year + "年的基金信息");
        }
        EquityReportApiResponse response = callApi(request);
        if (response == null || !Boolean.TRUE.equals(response.getSuccess())) {
            throw new IllegalStateException("股权年报接口调用失败: "
                    + (response == null ? "响应为空" : response.getMessage()));
        }

        equityReportMapper.markLoaded(year);
        saveResponse(year, response.getData());
    }

    private EquityReportRequest buildRequest(String year) {
        List<EquityReportFund> funds = new ArrayList<>();
        List<Map<String, Object>> rows = equityReportMapper.selectFunds(year);
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                funds.add(EquityReportFund.fromCsv(asString(row.get("FUND_ID")),
                        asString(row.get("INCEPTION_DATE")), asString(row.get("SUB_FUND_ID_CSV"))));
            }
        }

        EquityReportRequest request = new EquityReportRequest();
        request.setFundParamList(funds);
        request.setPeriodStartDate(year + "1201");
        request.setPeriodEndDate(year + "1231");
        return request;
    }

    private EquityReportApiResponse callApi(EquityReportRequest request) {
        String url = equityReportMapper.selectApiUrl();
        if (url == null || url.trim().isEmpty()) {
            throw new IllegalStateException("接口配置表 FZ_AMAC26_QCQSBGDYPZ 未配置 ID=2 的 URL");
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return restTemplate.postForObject(url, new HttpEntity<>(request, headers),
                EquityReportApiResponse.class);
    }

    private void saveResponse(String year, List<EquityReportApiResponse.Data> rows) {
        if (rows != null) {
            for (EquityReportApiResponse.Data row : rows) {
                if (row.getFundId() != null && !row.getFundId().trim().isEmpty()) {
                    equityReportMapper.insertReport(year, row.getFundId(),
                            row.getPeriodEndDateAmountOfPayment());
                }
            }
        }
    }

    private void validateYear(String year) {
        if (year == null || !year.matches("\\d{4}")) {
            throw new IllegalArgumentException("year必须为4位年份");
        }
    }

    private String asString(Object value) {
        if (value == null) {
            return null;
        }
        return value.toString();
    }
}
