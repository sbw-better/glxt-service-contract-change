package com.citics.glxt.contractchange.equityreport.controller;

import com.citics.glxt.contractchange.equityreport.service.EquityReportService;
import com.citics.glxt.contractchange.equityreport.model.EquityReportResponse;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import lombok.extern.slf4j.Slf4j;


@RestController
@Slf4j
@RequestMapping("/service/equity-report")
@Api(tags = "股权年报")
public class EquityReportController {
    private final EquityReportService equityReportService;

    public EquityReportController(EquityReportService equityReportService) {
        this.equityReportService = equityReportService;
    }

    @PostMapping("/{year}/fetch")
    @ApiOperation("调用股权年报接口并保存返回结果")
    public ResponseEntity<EquityReportResponse> fetch(@PathVariable("year") String year) {
        try {
            equityReportService.fetchAndSave(year);
            log.info("股权年报接口处理完成, year={}", year);
            return ResponseEntity.ok(new EquityReportResponse(true, "成功"));
        } catch (Exception exception) {
            String message = exception.getMessage();
            if (message == null || message.trim().isEmpty()) {
                message = "接口调用或数据保存失败";
            }
            log.error("股权年报接口处理失败, year={}, message={}", year, message, exception);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new EquityReportResponse(false, "失败: " + message));
        }
    }
}
