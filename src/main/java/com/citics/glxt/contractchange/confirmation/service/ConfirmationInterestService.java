package com.citics.glxt.contractchange.confirmation.service;

import com.citics.glxt.contractchange.common.constants.CommonConstants;
import com.citics.glxt.contractchange.common.exception.ContractChangeBusinessException;
import com.citics.glxt.contractchange.common.result.ContractChangeResult;
import com.citics.glxt.contractchange.confirmation.mapper.ConfirmationInterestMapper;
import com.citics.glxt.contractchange.confirmation.config.ConfirmationApiConfig;
import com.citics.glxt.contractchange.confirmation.model.ConfirmationInterestDO;
import com.citics.glxt.contractchange.confirmation.model.ConfirmationInterestRequest;
import com.citics.glxt.contractchange.confirmation.model.ConfirmationInterestSyncResponse;
import com.citics.glxt.contractchange.confirmation.model.CustodyInterestApiRequest;
import com.citics.glxt.contractchange.confirmation.model.CustodyInterestApiResponse;
import com.citics.glxt.contractchange.confirmation.model.DetailFeeApiRequest;
import com.citics.glxt.contractchange.confirmation.model.DetailFeeApiResponse;
import com.citics.glxt.contractchange.confirmation.model.InvestorConfirmationApiRequest;
import com.citics.glxt.contractchange.confirmation.model.InvestorConfirmationApiResponse;
import com.citics.glxt.contractchange.confirmation.model.InvestorConfirmationDO;
import com.citics.glxt.contractchange.confirmation.model.ProductFeeDO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Service
public class ConfirmationInterestService {
    private static final DateTimeFormatter INPUT_DATE = DateTimeFormatter.ofPattern("uuuuMMdd")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter API_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final List<String> DETAIL_FEE_TYPES = Arrays.asList("GLF", "YJBC", "TGF", "XZFWF", "XSFWF");
    private static final List<String> DETAIL_FEE_COLUMNS = Arrays.asList(
            "fcpdm",
            "jtglf", "zfglf", "wzfglf",
            "jtyjbc", "zfyjbc", "wzfyjbc",
            "jttgf", "zftgf", "wzftgf",
            "jtxzfwf", "zfxzfwf", "wzfxzfwf",
            "jtxsfwf", "zfxsfwf", "wzfxsfwf");

    private final ConfirmationInterestMapper mapper;
    private final ConfirmationInterestPersistenceService persistenceService;
    private final RestTemplate restTemplate;

    public ConfirmationInterestService(ConfirmationInterestMapper mapper,
                                       ConfirmationInterestPersistenceService persistenceService,
                                       RestTemplate restTemplate) {
        this.mapper = mapper;
        this.persistenceService = persistenceService;
        this.restTemplate = restTemplate;
    }

    /** 根据函证类型独立调用对应数据源；部分失败时在统一响应消息中说明失败接口。 */
    public ContractChangeResult<Void> queryAllAndSave(ConfirmationInterestRequest request) {
        List<String> productCodes = validateAndNormalizeRequest(request);
        List<String> failures = new ArrayList<String>();

        if (Integer.valueOf(5).equals(request.getHzlx())) {
            try {
                queryAndSave(request);
            } catch (RuntimeException ex) {
                log.error("托管银行利息接口处理失败, bbh={}, exceptionType={}",
                        request.getBbh().trim(), ex.getClass().getSimpleName(), ex);
                failures.add("托管银行利息接口失败");
            }
        }

        if (Integer.valueOf(6).equals(request.getHzlx())) {
            try {
                queryInvestorAssetsAndSave(request, productCodes);
            } catch (RuntimeException ex) {
                log.error("投资者资产列表接口处理失败, bbh={}, exceptionType={}",
                        request.getBbh().trim(), ex.getClass().getSimpleName(), ex);
                failures.add("投资者资产列表接口失败");
            }
        }

        try {
            queryProductFeesAndSave(request, productCodes);
        } catch (RuntimeException ex) {
            log.error("费用明细接口处理失败, bbh={}, exceptionType={}",
                    request.getBbh().trim(), ex.getClass().getSimpleName(), ex);
            failures.add("费用明细接口失败");
        }

        if (!failures.isEmpty()) {
            return ContractChangeResult.of(CommonConstants.FAIL, String.join("；", failures), null);
        }
        return ContractChangeResult.success("询证数据同步完成", null);
    }

    /** 查询费用明细；单次上游响应在本地按费用类型展开后替换费用快照。 */
    private void queryProductFeesAndSave(ConfirmationInterestRequest request, List<String> productCodes) {
        int parameterId = ConfirmationApiConfig.DETAIL_FEES.getParameterId();
        String url = mapper.selectApiUrl(parameterId);
        if (url == null || url.trim().isEmpty()) {
            log.error("费用明细接口地址未配置, paramId={}", parameterId);
            throw new ContractChangeBusinessException(CommonConstants.SERVICE_UNAVAILABLE,
                    "费用明细接口地址未配置");
        }

        String apiDate;
        try {
            apiDate = LocalDate.parse(request.getRq(), INPUT_DATE).format(API_DATE);
        } catch (RuntimeException ex) {
            throw new ContractChangeBusinessException(CommonConstants.BAD_REQUEST,
                    "rq不是有效日期，请使用yyyyMMdd格式");
        }

        DetailFeeApiRequest apiRequest = new DetailFeeApiRequest(
                productCodes, "3", apiDate, apiDate, 4, DETAIL_FEE_TYPES, 0,
                "json", DETAIL_FEE_COLUMNS, 1, Integer.MAX_VALUE);
        long startedAt = System.currentTimeMillis();
        log.info("费用明细上游请求开始, bbh={}, productCount={}, feeTypeCount={}, pageNum=1, pageSize={}",
                request.getBbh().trim(), productCodes.size(), DETAIL_FEE_TYPES.size(), Integer.MAX_VALUE);
        DetailFeeApiResponse response;
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            response = restTemplate.postForObject(url.trim(),
                    new HttpEntity<DetailFeeApiRequest>(apiRequest, headers), DetailFeeApiResponse.class);
        } catch (RuntimeException ex) {
            log.warn("费用明细上游请求异常, bbh={}, exceptionType={}, elapsedMs={}",
                    request.getBbh().trim(), ex.getClass().getSimpleName(), System.currentTimeMillis() - startedAt, ex);
            throw new ContractChangeBusinessException(CommonConstants.SERVICE_UNAVAILABLE,
                    "费用明细接口调用异常");
        }

        if (response == null || response.getCode() == null || response.getCode() != 0) {
            log.warn("费用明细接口业务返回失败, bbh={}, code={}, elapsedMs={}",
                    request.getBbh().trim(), response == null ? null : response.getCode(),
                    System.currentTimeMillis() - startedAt);
            throw new ContractChangeBusinessException(CommonConstants.SERVICE_UNAVAILABLE,
                    "费用明细查询失败");
        }
        List<DetailFeeApiResponse.Row> data = response.getData() == null
                ? null : response.getData().getList();
        if (data == null || data.isEmpty()) {
            log.info("费用明细接口无记录，保留旧数据, bbh={}, elapsedMs={}",
                    request.getBbh().trim(), System.currentTimeMillis() - startedAt);
            return;
        }

        List<ProductFeeDO> rows = new ArrayList<ProductFeeDO>();
        int skippedNullFeeCount = 0;
        for (DetailFeeApiResponse.Row item : data) {
            if (item == null) {
                throw invalidFeeResponse("响应记录为空");
            }
            if (item.getFcpdm() == null || item.getFcpdm().trim().isEmpty()) {
                throw invalidFeeResponse("响应记录缺少产品代码");
            }
            String productCode = item.getFcpdm().trim();
            if (productCode.length() > 50) {
                throw invalidFeeResponse("响应产品代码超出字段长度");
            }
            skippedNullFeeCount += addProductFee(rows, request.getRq(), productCode,
                    1, item.getJttgf(), item.getZftgf(), item.getWzftgf());
            skippedNullFeeCount += addProductFee(rows, request.getRq(), productCode,
                    2, item.getJtxzfwf(), item.getZfxzfwf(), item.getWzfxzfwf());
            skippedNullFeeCount += addProductFee(rows, request.getRq(), productCode,
                    3, item.getJtglf(), item.getZfglf(), item.getWzfglf());
            skippedNullFeeCount += addProductFee(rows, request.getRq(), productCode,
                    4, item.getJtxsfwf(), item.getZfxsfwf(), item.getWzfxsfwf());
            skippedNullFeeCount += addProductFee(rows, request.getRq(), productCode,
                    5, item.getJtyjbc(), item.getZfyjbc(), item.getWzfyjbc());
        }
        if (rows.isEmpty()) {
            log.info("费用明细记录均为三项金额空值，保留旧数据, bbh={}, responseCount={}, skippedTypeCount={}, elapsedMs={}",
                    request.getBbh().trim(), data.size(), skippedNullFeeCount, System.currentTimeMillis() - startedAt);
            return;
        }

        int saved = persistenceService.replaceProductFeesForInstId(request.getBbh().trim(), rows);
        log.info("费用明细数据同步完成, bbh={}, responseCount={}, savedCount={}, skippedNullFeeTypeCount={}, elapsedMs={}",
                request.getBbh().trim(), data.size(), saved, skippedNullFeeCount, System.currentTimeMillis() - startedAt);
    }

    /** 一个费用类型三项值全空时跳过；其余值按原字符串写入，不补零。 */
    private int addProductFee(List<ProductFeeDO> rows, String benchmarkDate, String productCode, int feeType,
                              String accruedFee, String paidFee, String unpaidFee) {
        if (accruedFee == null && paidFee == null && unpaidFee == null) {
            return 1;
        }
        if (tooLong(accruedFee) || tooLong(paidFee) || tooLong(unpaidFee)) {
            throw invalidFeeResponse("响应费用金额超出字段长度");
        }
        ProductFeeDO row = new ProductFeeDO();
        row.setFeeType(feeType);
        row.setBenchmarkDate(benchmarkDate);
        row.setProductCode(productCode);
        row.setAccruedFee(accruedFee);
        row.setPaidFee(paidFee);
        row.setUnpaidFee(unpaidFee);
        rows.add(row);
        return 0;
    }

    private ContractChangeBusinessException invalidFeeResponse(String detail) {
        log.warn("费用明细接口响应结构无效, detail={}", detail);
        return new ContractChangeBusinessException(CommonConstants.SERVICE_UNAVAILABLE,
                "费用明细接口返回数据无效，未更新原有数据");
    }

    /**
     * 先调用托管银行利息接口并校验可入库记录，再交给事务服务替换数据。
     * 上游无记录或一条记录中的两个利息字段都为空时，保留原有数据。
     */
    public ContractChangeResult<ConfirmationInterestSyncResponse> queryAndSave(
            ConfirmationInterestRequest request) {
        List<String> productCodes = validateAndNormalizeRequest(request);
        String apiDate;
        try {
            apiDate = LocalDate.parse(request.getRq(), INPUT_DATE).format(API_DATE);
        } catch (RuntimeException ex) {
            throw new ContractChangeBusinessException(CommonConstants.BAD_REQUEST,
                    "rq不是有效日期，请使用yyyyMMdd格式");
        }

        long startedAt = System.currentTimeMillis();
        log.info("托管银行利息同步开始, bbh={}, rq={}, productCount={}",
                request.getBbh().trim(), request.getRq(), productCodes.size());
        int parameterId = ConfirmationApiConfig.CUSTODY_INTEREST.getParameterId();
        String url = mapper.selectApiUrl(parameterId);
        if (url == null || url.trim().isEmpty()) {
            log.error("托管银行利息接口地址未配置, paramId={}", parameterId);
            throw new ContractChangeBusinessException(CommonConstants.SERVICE_UNAVAILABLE,
                    "托管银行利息接口暂不可用，请联系管理员");
        }

        CustodyInterestApiResponse response = callApi(url.trim(), apiDate, productCodes, request.getBbh().trim());
        // 上游约定 code=0 表示成功；上游 message 不直接返回给调用方。
        if (response == null || response.getCode() == null || response.getCode() != 0) {
            log.warn("托管银行利息接口业务返回失败, bbh={}, codePresent={}, code={}, elapsedMs={}",
                    request.getBbh().trim(), response != null && response.getCode() != null,
                    response == null ? null : response.getCode(), System.currentTimeMillis() - startedAt);
            throw new ContractChangeBusinessException(CommonConstants.SERVICE_UNAVAILABLE,
                    "托管银行利息查询失败，请稍后重试或联系管理员");
        }
        if (response.getData() == null || response.getData().isEmpty()) {
            log.info("托管银行利息接口无记录，保留旧数据, bbh={}, elapsedMs={}",
                    request.getBbh().trim(), System.currentTimeMillis() - startedAt);
            return ContractChangeResult.success("上游未返回利息记录，保留原有数据",
                    new ConfirmationInterestSyncResponse(0, 0, true));
        }

        List<ConfirmationInterestDO> rows = new ArrayList<ConfirmationInterestDO>();
        int skipped = 0;
        for (CustodyInterestApiResponse.DataRow item : response.getData()) {
            if (item == null) {
                throw invalidResponse("响应记录为空");
            }
            if (item.getInterestIncome() == null && item.getAccruedInterest() == null) {
                // 保留字段原有 null；两个金额都为空的记录没有可入库内容。
                skipped++;
                continue;
            }
            if (item.getProductCode() == null || item.getProductCode().trim().isEmpty()) {
                throw invalidResponse("响应记录缺少产品代码");
            }
            if (item.getProductCode().length() > 50) {
                throw invalidResponse("响应产品代码超出字段长度");
            }
            if (item.getBaseDate() != null && item.getBaseDate().length() > 30) {
                throw invalidResponse("响应基准日超出字段长度");
            }
            ConfirmationInterestDO row = new ConfirmationInterestDO();
            row.setBenchmarkDate(item.getBaseDate());
            row.setProductCode(item.getProductCode());
            row.setInterestIncome(decimalString(item.getInterestIncome()));
            row.setAccruedInterest(decimalString(item.getAccruedInterest()));
            rows.add(row);
        }

        if (rows.isEmpty()) {
            log.info("托管银行利息记录均无可保存金额，保留旧数据, bbh={}, responseCount={}, elapsedMs={}",
                    request.getBbh().trim(), response.getData().size(), System.currentTimeMillis() - startedAt);
            return ContractChangeResult.success("上游记录均无可保存利息金额，保留原有数据",
                    new ConfirmationInterestSyncResponse(0, skipped, true));
        }

        // 完成网络调用及字段长度检查后，才会进入删除旧数据的事务。
        int saved = persistenceService.replaceForInstId(request.getBbh().trim(), rows);
        log.info("托管银行利息数据同步完成, bbh={}, responseCount={}, savedCount={}, skippedNullInterestCount={}, elapsedMs={}",
                request.getBbh().trim(), response.getData().size(), saved, skipped,
                System.currentTimeMillis() - startedAt);
        return ContractChangeResult.success("托管银行利息数据同步成功",
                new ConfirmationInterestSyncResponse(saved, skipped, false));
    }

    /** 调用不分页的投资者资产接口，并保存完整快照。 */
    private void queryInvestorAssetsAndSave(ConfirmationInterestRequest request, List<String> productCodes) {
        String url = mapper.selectApiUrl(ConfirmationApiConfig.INVESTOR_ASSETS.getParameterId());
        if (url == null || url.trim().isEmpty()) {
            throw new ContractChangeBusinessException(CommonConstants.SERVICE_UNAVAILABLE,
                    "投资者资产列表接口地址未配置");
        }

        InvestorConfirmationApiRequest apiRequest = new InvestorConfirmationApiRequest(
                "GLXT", request.getRq(), productCodes);
        long startedAt = System.currentTimeMillis();
        log.info("投资者资产列表上游请求开始, bbh={}, productCount={}, pagination=false",
                request.getBbh().trim(), productCodes.size());
        InvestorConfirmationApiResponse response;
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            response = restTemplate.postForObject(url.trim(),
                    new HttpEntity<InvestorConfirmationApiRequest>(apiRequest, headers),
                    InvestorConfirmationApiResponse.class);
        } catch (RuntimeException ex) {
            log.warn("投资者资产列表上游请求异常, bbh={}, exceptionType={}, elapsedMs={}",
                    request.getBbh().trim(), ex.getClass().getSimpleName(), System.currentTimeMillis() - startedAt, ex);
            throw new ContractChangeBusinessException(CommonConstants.SERVICE_UNAVAILABLE,
                    "投资者资产列表接口调用异常");
        }

        if (response == null || response.getCode() == null || response.getCode() != 200) {
            log.warn("投资者资产列表接口业务返回失败, bbh={}, code={}, traceId={}, elapsedMs={}",
                    request.getBbh().trim(), response == null ? null : response.getCode(),
                    response == null ? null : response.getTraceId(), System.currentTimeMillis() - startedAt);
            throw new ContractChangeBusinessException(CommonConstants.SERVICE_UNAVAILABLE,
                    "投资者资产列表查询失败");
        }
        if (response.getRows() == null || response.getRows().isEmpty()) {
            log.info("投资者资产列表接口无记录，保留旧数据, bbh={}, traceId={}, elapsedMs={}",
                    request.getBbh().trim(), response.getTraceId(), System.currentTimeMillis() - startedAt);
            return;
        }

        List<InvestorConfirmationDO> rows = new ArrayList<InvestorConfirmationDO>(response.getRows().size());
        for (InvestorConfirmationApiResponse.Row item : response.getRows()) {
            rows.add(toInvestorConfirmationRow(item, request.getRq()));
        }
        int saved = persistenceService.replaceInvestorAssetsForInstId(request.getBbh().trim(), rows);
        log.info("投资者资产数据同步完成, bbh={}, responseCount={}, savedCount={}, traceId={}, elapsedMs={}",
                request.getBbh().trim(), response.getRows().size(), saved, response.getTraceId(),
                System.currentTimeMillis() - startedAt);
    }

    private InvestorConfirmationDO toInvestorConfirmationRow(InvestorConfirmationApiResponse.Row item,
                                                               String expectedDate) {
        if (item == null) {
            throw invalidInvestorResponse("响应记录为空");
        }
        if (item.getConfirmBaseDate() == null || !item.getConfirmBaseDate().equals(expectedDate)) {
            throw invalidInvestorResponse("响应基准日为空或与请求日期不一致");
        }
        if (item.getFundCode() == null || item.getFundCode().trim().isEmpty()) {
            throw invalidInvestorResponse("响应记录缺少产品代码");
        }
        if (item.getRemainShares() == null) {
            throw invalidInvestorResponse("响应记录缺少基金份额余额");
        }
        if (item.getFundCode().length() > 50 || item.getConfirmBaseDate().length() > 30
                || tooLong(item.getInvestorName()) || tooLong(item.getRemainShares())
                || tooLong(item.getActualNetValue()) || tooLong(item.getVirtualNav())) {
            throw invalidInvestorResponse("响应字段超出目标表字段长度");
        }

        InvestorConfirmationDO row = new InvestorConfirmationDO();
        row.setConfirmBaseDate(item.getConfirmBaseDate());
        row.setFundCode(item.getFundCode());
        row.setInvestorName(item.getInvestorName());
        row.setRemainShares(item.getRemainShares());
        row.setActualNetValue(item.getActualNetValue());
        row.setVirtualNav(item.getVirtualNav());
        return row;
    }

    private boolean tooLong(String value) {
        return value != null && value.length() > 200;
    }

    private ContractChangeBusinessException invalidInvestorResponse(String detail) {
        log.warn("投资者资产列表接口响应结构无效, detail={}", detail);
        return new ContractChangeBusinessException(CommonConstants.SERVICE_UNAVAILABLE,
                "投资者资产列表接口返回数据无效，未更新原有数据");
    }

    /** 调用已配置的上游接口；调用期间不持有数据库事务。 */
    private CustodyInterestApiResponse callApi(String url, String apiDate,
                                                List<String> productCodes, String bbh) {
        CustodyInterestApiRequest apiRequest = new CustodyInterestApiRequest(apiDate, productCodes);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        long startedAt = System.currentTimeMillis();
        log.info("托管银行利息上游请求开始, bbh={}, productCount={}", bbh, productCodes.size());
        try {
            CustodyInterestApiResponse response = restTemplate.postForObject(url,
                    new HttpEntity<CustodyInterestApiRequest>(apiRequest, headers),
                    CustodyInterestApiResponse.class);
            log.info("托管银行利息上游请求完成, bbh={}, responseReceived={}, responseCount={}, elapsedMs={}",
                    bbh, response != null,
                    response == null || response.getData() == null ? 0 : response.getData().size(),
                    System.currentTimeMillis() - startedAt);
            return response;
        } catch (RuntimeException ex) {
            log.warn("托管银行利息接口调用异常, bbh={}, exceptionType={}, elapsedMs={}",
                    bbh, ex.getClass().getSimpleName(), System.currentTimeMillis() - startedAt, ex);
            throw new ContractChangeBusinessException(CommonConstants.SERVICE_UNAVAILABLE,
                    "托管银行利息接口调用异常，请稍后重试或联系管理员");
        }
    }

    /** 校验服务层直接调用，并清理后续传给上游的产品代码空格。 */
    private List<String> validateAndNormalizeRequest(ConfirmationInterestRequest request) {
        if (request == null) {
            throw new ContractChangeBusinessException(CommonConstants.BAD_REQUEST,
                    "请求参数不能为空");
        }
        if (!Integer.valueOf(5).equals(request.getHzlx()) && !Integer.valueOf(6).equals(request.getHzlx())) {
            throw new ContractChangeBusinessException(CommonConstants.BAD_REQUEST,
                    "hzlx仅支持5或6");
        }
        if (request.getBbh() == null || request.getBbh().trim().isEmpty()) {
            throw new ContractChangeBusinessException(CommonConstants.BAD_REQUEST,
                    "bbh不能为空");
        }
        if (request.getRq() == null || !request.getRq().matches("\\d{8}")) {
            throw new ContractChangeBusinessException(CommonConstants.BAD_REQUEST,
                    "rq格式必须为yyyyMMdd");
        }
        try {
            LocalDate.parse(request.getRq(), INPUT_DATE);
        } catch (RuntimeException ex) {
            throw new ContractChangeBusinessException(CommonConstants.BAD_REQUEST,
                    "rq不是有效日期，请使用yyyyMMdd格式");
        }
        if (request.getCpdms() == null || request.getCpdms().isEmpty()) {
            throw new ContractChangeBusinessException(CommonConstants.BAD_REQUEST, "cpdms不能为空");
        }
        if (request.getCpdms().size() > 50) {
            throw new ContractChangeBusinessException(CommonConstants.BAD_REQUEST, "产品代码最多50个");
        }
        List<String> normalized = new ArrayList<String>(request.getCpdms().size());
        for (String code : request.getCpdms()) {
            if (code == null || code.trim().isEmpty()) {
                throw new ContractChangeBusinessException(CommonConstants.BAD_REQUEST,
                        "cpdms中的产品代码不能为空");
            }
            String normalizedCode = code.trim();
            if (normalizedCode.length() > 50) {
                throw new ContractChangeBusinessException(CommonConstants.BAD_REQUEST,
                        "产品代码不能超过50个字符");
            }
            normalized.add(normalizedCode);
        }
        return normalized;
    }

    /** 将上游结构或字段长度错误转换成安全提示，且不修改已落库数据。 */
    private ContractChangeBusinessException invalidResponse(String detail) {
        log.warn("托管银行利息接口响应结构无效, detail={}", detail);
        return new ContractChangeBusinessException(CommonConstants.SERVICE_UNAVAILABLE,
                "托管银行利息接口返回数据无效，未更新原有数据");
    }

    private String decimalString(BigDecimal value) {
        if (value == null) {
            return null;
        }
        String text = value.toPlainString();
        if (text.length() > 200) {
            throw invalidResponse("响应金额超出字段长度");
        }
        return text;
    }
}
