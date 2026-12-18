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
import lombok.extern.slf4j.Slf4j;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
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
        long startedAt = System.currentTimeMillis();
        log.info("股权年报处理开始, year={}", year);
        try {
            validateYear(year);

            EquityReportRequest request = buildRequest(year);
            int fundCount = request.getFundParamList() == null ? 0 : request.getFundParamList().size();
            log.info("股权年报请求参数已组装, year={}, fundCount={}, periodStartDate={}, periodEndDate={}",
                    year, fundCount, request.getPeriodStartDate(), request.getPeriodEndDate());
            if (fundCount == 0) {
                log.warn("股权年报处理终止, year={}, reason=未查询到基金信息", year);
                throw new IllegalStateException("未查询到" + year + "年的基金信息");
            }

            EquityReportApiResponse response = callApi(request, year, fundCount);
            if (response == null || !Boolean.TRUE.equals(response.getSuccess())) {
                String message = response == null ? "响应为空" : response.getMessage();
                log.warn("股权年报接口返回失败, year={}, fundCount={}, message={}", year, fundCount, message);
                throw new IllegalStateException("股权年报接口调用失败: " + message);
            }

            int markedCount = equityReportMapper.markLoaded(year);
            int insertedCount = saveResponse(year, response.getData());
            log.info("股权年报处理成功, year={}, fundCount={}, responseCount={}, markedCount={}, insertedCount={}, elapsedMs={}",
                    year, fundCount, response.getData() == null ? 0 : response.getData().size(),
                    markedCount, insertedCount, System.currentTimeMillis() - startedAt);
        } catch (RuntimeException exception) {
            log.error("股权年报处理异常, year={}, elapsedMs={}, error={}",
                    year, System.currentTimeMillis() - startedAt, exception.getMessage(), exception);
            throw exception;
        }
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

    private EquityReportApiResponse callApi(EquityReportRequest request, String year, int fundCount) {
        String url = equityReportMapper.selectApiUrl();
        if (url == null || url.trim().isEmpty()) {
            throw new IllegalStateException("接口配置表 FZ_AMAC26_QCQSBGDYPZ 未配置 ID=2 的 URL");
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        long startedAt = System.currentTimeMillis();
        log.info("股权年报接口请求开始, year={}, fundCount={}", year, fundCount);
        try {
            EquityReportApiResponse response = restTemplate.postForObject(url,
                    new HttpEntity<>(request, headers), EquityReportApiResponse.class);
            log.info("股权年报接口请求完成, year={}, fundCount={}, responseReceived={}, elapsedMs={}",
                    year, fundCount, response != null, System.currentTimeMillis() - startedAt);
            return response;
        } catch (RuntimeException exception) {
            log.error("股权年报接口请求异常, year={}, fundCount={}, elapsedMs={}, error={}",
                    year, fundCount, System.currentTimeMillis() - startedAt, exception.getMessage(), exception);
            throw exception;
        }
    }

    private int saveResponse(String year, List<EquityReportApiResponse.Data> rows) {
        int insertedCount = 0;
        if (rows == null || rows.isEmpty()) {
            log.warn("股权年报接口成功但未返回 data 记录, year={}", year);
            return insertedCount;
        }

        log.info("股权年报数据入库开始, year={}, responseCount={}", year, rows.size());
        for (int index = 0; index < rows.size(); index++) {
            EquityReportApiResponse.Data row = rows.get(index);
            if (row.getFundId() == null || row.getFundId().trim().isEmpty()) {
                log.warn("股权年报响应记录缺少 fundId，跳过写入, year={}, rowIndex={}", year, index);
                continue;
            }

            int affectedRows = equityReportMapper.insertReport(year, row.getFundId(),
                    row.getPeriodEndDateAmountOfPayment());
            if (affectedRows != 1) {
                log.error("股权年报记录写入行数异常, year={}, rowIndex={}, affectedRows={}",
                        year, index, affectedRows);
                throw new IllegalStateException("股权年报数据写入失败，响应序号=" + index
                        + "，影响行数=" + affectedRows);
            }
            insertedCount += affectedRows;
        }
        log.info("股权年报数据入库完成, year={}, responseCount={}, insertedCount={}, skippedCount={}",
                year, rows.size(), insertedCount, rows.size() - insertedCount);
        return insertedCount;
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
