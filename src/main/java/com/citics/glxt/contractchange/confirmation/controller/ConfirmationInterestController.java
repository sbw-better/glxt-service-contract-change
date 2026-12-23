package com.citics.glxt.contractchange.confirmation.controller;

import com.citics.glxt.contractchange.common.constants.CommonConstants;
import com.citics.glxt.contractchange.common.exception.ContractChangeBusinessException;
import com.citics.glxt.contractchange.common.result.ContractChangeResult;
import com.citics.glxt.contractchange.confirmation.model.ConfirmationInterestRequest;
import com.citics.glxt.contractchange.confirmation.service.ConfirmationInterestService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/service/confirmation")
@Api(tags = "询证函")
public class ConfirmationInterestController {
    private final ConfirmationInterestService service;

    public ConfirmationInterestController(ConfirmationInterestService service) {
        this.service = service;
    }

    /** 当前路径暂定；接入后续询证来源时再统一调整名称。 */
    @PostMapping(value = "/interest/query", consumes = "application/json")
    @ApiOperation("同步询证相关数据")
    public ContractChangeResult<Void> queryInterest(
            @Valid @RequestBody ConfirmationInterestRequest request) {
        // JSON 字面量 null 可能被反序列化为空对象，Bean Validation 此时不会执行。
        if (request == null) {
            throw new ContractChangeBusinessException(CommonConstants.BAD_REQUEST, "请求参数不能为空");
        }
        return service.queryAllAndSave(request);
    }
}
