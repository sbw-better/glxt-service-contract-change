package com.citics.glxt.contractchange.confirmation.service;

import com.citics.glxt.contractchange.common.exception.ContractChangeBusinessException;
import com.citics.glxt.contractchange.confirmation.mapper.ConfirmationInterestMapper;
import com.citics.glxt.contractchange.confirmation.config.ConfirmationApiConfig;
import com.citics.glxt.contractchange.confirmation.model.ConfirmationInterestDO;
import com.citics.glxt.contractchange.confirmation.model.ConfirmationInterestRequest;
import com.citics.glxt.contractchange.confirmation.model.ProductFeeDO;
import org.junit.Before;
import org.junit.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;

public class ConfirmationInterestServiceTest {
    private static final String URL = "http://localhost/custody-interest";
    private static final String INVESTOR_URL = "http://localhost/investor-confirmation";
    private static final String FEE_URL = "http://localhost/detail-fee";
    private ConfirmationInterestMapper mapper;
    private ConfirmationInterestPersistenceService persistence;
    private ConfirmationInterestService service;
    private MockRestServiceServer server;

    @Before
    public void setUp() {
        mapper = mock(ConfirmationInterestMapper.class);
        persistence = mock(ConfirmationInterestPersistenceService.class);
        RestTemplate restTemplate = new RestTemplate();
        server = MockRestServiceServer.bindTo(restTemplate).build();
        service = new ConfirmationInterestService(mapper, persistence, restTemplate);
        when(mapper.selectApiUrl(ConfirmationApiConfig.CUSTODY_INTEREST.getParameterId())).thenReturn(URL);
        when(mapper.selectApiUrl(ConfirmationApiConfig.INVESTOR_ASSETS.getParameterId())).thenReturn(INVESTOR_URL);
        when(mapper.selectApiUrl(ConfirmationApiConfig.DETAIL_FEES.getParameterId())).thenReturn(FEE_URL);
    }

    @Test
    public void shouldConvertDateCallUpstreamAndPersistOnlyRowsWithAnAmount() {
        server.expect(requestTo(URL)).andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("{\"baseDate\":\"2026-06-30\",\"productCodes\":[\"SD0791\",\"SD0792\"]}"))
                .andRespond(withSuccess("{\"success\":true,\"code\":0,\"data\":["
                        + "{\"baseDate\":\"2026-06-30\",\"productCode\":\"SD0791\",\"interestIncome\":123.40,\"accruedInterest\":null},"
                        + "{\"baseDate\":\"2026-06-30\",\"productCode\":\"SD0792\",\"interestIncome\":null,\"accruedInterest\":null}]}" ,
                        MediaType.APPLICATION_JSON));
        when(persistence.replaceForInstId(org.mockito.ArgumentMatchers.eq("V10001"), anyList())).thenReturn(1);

        ConfirmationInterestRequest request = request();
        request.setCpdms(Arrays.asList(" SD0791 ", "SD0792"));
        service.queryAndSave(request);

        org.mockito.ArgumentCaptor<java.util.List<ConfirmationInterestDO>> captor =
                org.mockito.ArgumentCaptor.forClass((Class) java.util.List.class);
        verify(persistence).replaceForInstId(org.mockito.ArgumentMatchers.eq("V10001"), captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals("2026-06-30", captor.getValue().get(0).getBenchmarkDate());
        assertEquals("SD0791", captor.getValue().get(0).getProductCode());
        assertEquals("123.40", captor.getValue().get(0).getInterestIncome());
        assertEquals(null, captor.getValue().get(0).getAccruedInterest());
        server.verify();
    }

    @Test
    public void shouldPreserveExistingRowsWhenUpstreamReturnsEmptyData() {
        server.expect(requestTo(URL)).andRespond(withSuccess(
                "{\"success\":true,\"code\":0,\"data\":[]}", MediaType.APPLICATION_JSON));

        assertTrue(service.queryAndSave(request()).getData().isExistingDataPreserved());
        verify(persistence, never()).replaceForInstId(org.mockito.ArgumentMatchers.anyString(), anyList());
        server.verify();
    }

    @Test
    public void shouldPreserveExistingRowsWhenUpstreamDataIsNull() {
        server.expect(requestTo(URL)).andRespond(withSuccess(
                "{\"success\":true,\"code\":0,\"data\":null}", MediaType.APPLICATION_JSON));

        assertTrue(service.queryAndSave(request()).getData().isExistingDataPreserved());
        verify(persistence, never()).replaceForInstId(org.mockito.ArgumentMatchers.anyString(), anyList());
        server.verify();
    }

    @Test
    public void shouldPreserveExistingRowsWhenAllAmountsAreNull() {
        server.expect(requestTo(URL)).andRespond(withSuccess(
                "{\"success\":true,\"code\":0,\"data\":["
                        + "{\"baseDate\":\"2026-06-30\",\"productCode\":\"SD0791\",\"interestIncome\":null,\"accruedInterest\":null}]}" ,
                MediaType.APPLICATION_JSON));

        assertEquals(1, service.queryAndSave(request()).getData().getSkippedNullInterestCount());
        verify(persistence, never()).replaceForInstId(org.mockito.ArgumentMatchers.anyString(), anyList());
        server.verify();
    }

    @Test
    public void shouldPreserveZeroAmountWithoutConvertingItToNull() {
        server.expect(requestTo(URL)).andRespond(withSuccess(
                "{\"success\":true,\"code\":0,\"data\":["
                        + "{\"baseDate\":\"2026-06-30\",\"productCode\":\"SD0791\","
                        + "\"interestIncome\":0.00,\"accruedInterest\":null}]}", MediaType.APPLICATION_JSON));
        when(persistence.replaceForInstId(org.mockito.ArgumentMatchers.eq("V10001"), anyList())).thenReturn(1);

        service.queryAndSave(request());

        org.mockito.ArgumentCaptor<java.util.List<ConfirmationInterestDO>> captor =
                org.mockito.ArgumentCaptor.forClass((Class) java.util.List.class);
        verify(persistence).replaceForInstId(org.mockito.ArgumentMatchers.eq("V10001"), captor.capture());
        assertEquals("0.00", captor.getValue().get(0).getInterestIncome());
        assertEquals(null, captor.getValue().get(0).getAccruedInterest());
        server.verify();
    }

    @Test
    public void shouldRejectNonzeroBusinessCodeWithoutReplacingData() {
        server.expect(requestTo(URL)).andRespond(withSuccess(
                "{\"success\":false,\"code\":12,\"message\":\"private upstream detail\",\"data\":[]}",
                MediaType.APPLICATION_JSON));

        try {
            service.queryAndSave(request());
            org.junit.Assert.fail("Expected business failure");
        } catch (ContractChangeBusinessException ex) {
            assertTrue(!ex.getMessage().contains("private upstream detail"));
        }
        verify(persistence, never()).replaceForInstId(org.mockito.ArgumentMatchers.anyString(), anyList());
        server.verify();
    }

    @Test
    public void shouldSanitizeHttpFailureAndKeepExistingRows() {
        server.expect(requestTo(URL)).andRespond(withServerError());

        try {
            service.queryAndSave(request());
            org.junit.Assert.fail("Expected upstream failure");
        } catch (ContractChangeBusinessException ex) {
            assertTrue(ex.getMessage().contains("接口调用异常"));
            assertTrue(!ex.getMessage().contains(URL));
        }
        verify(persistence, never()).replaceForInstId(org.mockito.ArgumentMatchers.anyString(), anyList());
        server.verify();
    }

    @Test
    public void shouldRejectResponseValuesThatCannotFitTargetColumnsBeforeReplacement() {
        String tooLongAmount = new String(new char[201]).replace('\0', '9');
        server.expect(requestTo(URL)).andRespond(withSuccess(
                "{\"success\":true,\"code\":0,\"data\":["
                        + "{\"baseDate\":\"2026-06-30\",\"productCode\":\"SD0791\",\"interestIncome\":"
                        + tooLongAmount + ",\"accruedInterest\":null}]}", MediaType.APPLICATION_JSON));

        try {
            service.queryAndSave(request());
            org.junit.Assert.fail("Expected invalid response failure");
        } catch (ContractChangeBusinessException ex) {
            assertTrue(ex.getMessage().contains("返回数据无效"));
        }
        verify(persistence, never()).replaceForInstId(org.mockito.ArgumentMatchers.anyString(), anyList());
        server.verify();
    }

    @Test
    public void shouldRejectInvalidProductCodeBeforeReadingApiConfiguration() {
        ConfirmationInterestRequest request = request();
        request.setCpdms(Collections.singletonList("  "));
        try {
            service.queryAndSave(request);
            org.junit.Assert.fail("Expected product code validation failure");
        } catch (ContractChangeBusinessException expected) {
            assertEquals(400, expected.getCode());
        }
        verify(mapper, never()).selectApiUrl(ConfirmationApiConfig.CUSTODY_INTEREST.getParameterId());
    }

    @Test
    public void shouldRejectInvalidCalendarDateBeforeCallingUpstream() {
        ConfirmationInterestRequest request = request();
        request.setRq("20260230");
        try {
            service.queryAndSave(request);
            org.junit.Assert.fail("Expected invalid date failure");
        } catch (ContractChangeBusinessException expected) {
            assertEquals(400, expected.getCode());
        }
        verify(mapper, never()).selectApiUrl(ConfirmationApiConfig.CUSTODY_INTEREST.getParameterId());
    }

    @Test
    public void shouldCallInvestorApiWithoutPaginationAndPersistMappedRows() {
        ConfirmationInterestRequest request = request();
        request.setHzlx(6);
        server.expect(requestTo(INVESTOR_URL)).andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("{\"sysId\":\"GLXT\",\"confirmBaseDate\":\"20260630\","
                        + "\"fundCodes\":[\"SD0791\",\"SD0792\"]}", true))
                .andRespond(withSuccess("{\"code\":200,\"msg\":\"ok\",\"total\":1,\"rows\":["
                        + "{\"confirmBaseDate\":\"20260630\",\"fundCode\":\"SD0791\","
                        + "\"fundName\":\"ignored\",\"investorName\":\"Investor A\","
                        + "\"fundAcco\":\"00123\",\"remainShares\":\"10.00\","
                        + "\"actualNetValue\":null,\"virtualNav\":\"1.0200\"}]}", MediaType.APPLICATION_JSON));
        expectEmptyFeeResponse();
        when(persistence.replaceInvestorAssetsForInstId(
                org.mockito.ArgumentMatchers.eq("V10001"), anyList())).thenReturn(1);

        org.junit.Assert.assertEquals(200, service.queryAllAndSave(request).getCode().intValue());

        org.mockito.ArgumentCaptor<java.util.List<com.citics.glxt.contractchange.confirmation.model.InvestorConfirmationDO>> captor =
                org.mockito.ArgumentCaptor.forClass((Class) java.util.List.class);
        verify(persistence).replaceInvestorAssetsForInstId(
                org.mockito.ArgumentMatchers.eq("V10001"), captor.capture());
        com.citics.glxt.contractchange.confirmation.model.InvestorConfirmationDO row = captor.getValue().get(0);
        assertEquals("20260630", row.getConfirmBaseDate());
        assertEquals("SD0791", row.getFundCode());
        assertEquals("Investor A", row.getInvestorName());
        assertEquals("10.00", row.getRemainShares());
        assertEquals(null, row.getActualNetValue());
        assertEquals("1.0200", row.getVirtualNav());
        server.verify();
    }

    @Test
    public void shouldContinueToFeeApiWhenInterestApiFailsForTypeFive() {
        ConfirmationInterestRequest request = request();
        request.setHzlx(5);
        server.expect(requestTo(URL)).andRespond(withServerError());
        expectEmptyFeeResponse();

        com.citics.glxt.contractchange.common.result.ContractChangeResult<Void> result =
                service.queryAllAndSave(request);

        assertEquals(500, result.getCode().intValue());
        assertTrue(result.getMessage().contains("托管银行利息接口失败"));
        server.verify();
    }

    @Test
    public void shouldPreserveInvestorRowsWhenInvestorApiReturnsNoRows() {
        ConfirmationInterestRequest request = request();
        request.setHzlx(6);
        server.expect(requestTo(INVESTOR_URL)).andRespond(withSuccess(
                "{\"code\":200,\"rows\":[]}", MediaType.APPLICATION_JSON));
        expectEmptyFeeResponse();

        assertEquals(200, service.queryAllAndSave(request).getCode().intValue());
        verify(persistence, never()).replaceInvestorAssetsForInstId(
                org.mockito.ArgumentMatchers.anyString(), anyList());
        server.verify();
    }

    @Test
    public void shouldRejectInvestorBusinessFailureReturnedWithHttp200() {
        ConfirmationInterestRequest request = request();
        request.setHzlx(6);
        server.expect(requestTo(INVESTOR_URL)).andRespond(withSuccess(
                "{\"code\":500,\"msg\":\"upstream detail\",\"rows\":[]}", MediaType.APPLICATION_JSON));
        expectEmptyFeeResponse();

        com.citics.glxt.contractchange.common.result.ContractChangeResult<Void> result =
                service.queryAllAndSave(request);

        assertEquals(500, result.getCode().intValue());
        assertTrue(result.getMessage().contains("投资者资产列表接口失败"));
        verify(persistence, never()).replaceInvestorAssetsForInstId(
                org.mockito.ArgumentMatchers.anyString(), anyList());
        server.verify();
    }

    @Test
    public void shouldRejectInvestorRowForAnotherDateBeforeReplacingExistingRows() {
        ConfirmationInterestRequest request = request();
        request.setHzlx(6);
        server.expect(requestTo(INVESTOR_URL)).andRespond(withSuccess(
                "{\"code\":200,\"rows\":[{\"confirmBaseDate\":\"20260629\","
                        + "\"fundCode\":\"SD0791\",\"remainShares\":\"10.00\"}]}",
                MediaType.APPLICATION_JSON));
        expectEmptyFeeResponse();

        com.citics.glxt.contractchange.common.result.ContractChangeResult<Void> result =
                service.queryAllAndSave(request);

        assertEquals(500, result.getCode().intValue());
        verify(persistence, never()).replaceInvestorAssetsForInstId(
                org.mockito.ArgumentMatchers.anyString(), anyList());
        server.verify();
    }

    @Test
    public void shouldKeepInterestWriteWhenFeeApiFailsForTypeFive() {
        ConfirmationInterestRequest request = request();
        request.setHzlx(5);
        server.expect(requestTo(URL)).andRespond(withSuccess(
                "{\"success\":true,\"code\":0,\"data\":["
                        + "{\"baseDate\":\"2026-06-30\",\"productCode\":\"SD0791\","
                        + "\"interestIncome\":1.00,\"accruedInterest\":null}]}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(FEE_URL)).andRespond(withSuccess(
                "{\"code\":1,\"message\":\"private upstream detail\",\"data\":{\"list\":[]}}",
                MediaType.APPLICATION_JSON));
        when(persistence.replaceForInstId(org.mockito.ArgumentMatchers.eq("V10001"), anyList())).thenReturn(1);

        com.citics.glxt.contractchange.common.result.ContractChangeResult<Void> result =
                service.queryAllAndSave(request);

        assertEquals(500, result.getCode().intValue());
        assertTrue(result.getMessage().contains("费用明细接口失败"));
        verify(persistence).replaceForInstId(org.mockito.ArgumentMatchers.eq("V10001"), anyList());
        server.verify();
    }

    @Test
    public void shouldRejectMoreThanFiftyProductsBeforeCallingEitherApi() {
        ConfirmationInterestRequest request = request();
        java.util.List<String> codes = new java.util.ArrayList<String>();
        for (int i = 0; i < 51; i++) {
            codes.add("P" + i);
        }
        request.setCpdms(codes);

        try {
            service.queryAllAndSave(request);
            org.junit.Assert.fail("Expected product count validation failure");
        } catch (ContractChangeBusinessException expected) {
            assertEquals(400, expected.getCode());
        }
        verify(mapper, never()).selectApiUrl(org.mockito.ArgumentMatchers.anyInt());
        server.verify();
    }

    @Test
    public void shouldRejectUnsupportedConfirmationTypeWithoutReadingApiUrls() {
        ConfirmationInterestRequest request = request();
        request.setHzlx(7);

        try {
            service.queryAllAndSave(request);
            org.junit.Assert.fail("Expected unsupported type failure");
        } catch (ContractChangeBusinessException expected) {
            assertEquals(400, expected.getCode());
        }

        verify(mapper, never()).selectApiUrl(org.mockito.ArgumentMatchers.anyInt());
        server.verify();
    }

    @Test
    public void shouldCallFeeApiOnceAndExpandFiveTypesInConfirmedOrder() {
        ConfirmationInterestRequest request = request();
        request.setHzlx(5);
        server.expect(requestTo(URL)).andRespond(withSuccess(
                "{\"success\":true,\"code\":0,\"data\":[]}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(FEE_URL)).andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("{\"vcProductCodeList\":[\"SD0791\",\"SD0792\"],"
                        + "\"dateType\":\"3\",\"startTime\":\"2026-06-30\",\"endTime\":\"2026-06-30\","
                        + "\"queryType\":4,\"feeTypes\":[\"GLF\",\"YJBC\",\"TGF\",\"XZFWF\",\"XSFWF\"],"
                        + "\"ffjdmFlg\":0,\"mode\":\"json\",\"needColumns\":[\"fcpdm\",\"jtglf\",\"zfglf\",\"wzfglf\","
                        + "\"jtyjbc\",\"zfyjbc\",\"wzfyjbc\",\"jttgf\",\"zftgf\",\"wzftgf\","
                        + "\"jtxzfwf\",\"zfxzfwf\",\"wzfxzfwf\",\"jtxsfwf\",\"zfxsfwf\",\"wzfxsfwf\"],"
                        + "\"pageNum\":1,\"pageSize\":2147483647}", true))
                .andRespond(withSuccess("{\"code\":0,\"data\":{\"total\":1,\"list\":[{"
                        + "\"fcpdm\":\"SD0791\",\"jtglf\":\"31\",\"zfglf\":\"32\",\"wzfglf\":\"33\","
                        + "\"jtyjbc\":\"51\",\"zfyjbc\":\"52\",\"wzfyjbc\":\"53\","
                        + "\"jttgf\":\"11\",\"zftgf\":\"12\",\"wzftgf\":\"13\","
                        + "\"jtxzfwf\":\"21\",\"zfxzfwf\":\"22\",\"wzfxzfwf\":\"23\","
                        + "\"jtxsfwf\":\"41\",\"zfxsfwf\":\"42\",\"wzfxsfwf\":\"43\"}]}}",
                        MediaType.APPLICATION_JSON));
        when(persistence.replaceProductFeesForInstId(org.mockito.ArgumentMatchers.eq("V10001"), anyList()))
                .thenReturn(5);

        assertEquals(200, service.queryAllAndSave(request).getCode().intValue());

        org.mockito.ArgumentCaptor<java.util.List<ProductFeeDO>> captor =
                org.mockito.ArgumentCaptor.forClass((Class) java.util.List.class);
        verify(persistence).replaceProductFeesForInstId(
                org.mockito.ArgumentMatchers.eq("V10001"), captor.capture());
        assertEquals(5, captor.getValue().size());
        assertEquals(Integer.valueOf(1), captor.getValue().get(0).getFeeType());
        assertEquals("11", captor.getValue().get(0).getAccruedFee());
        assertEquals("12", captor.getValue().get(0).getPaidFee());
        assertEquals("13", captor.getValue().get(0).getUnpaidFee());
        assertEquals(Integer.valueOf(2), captor.getValue().get(1).getFeeType());
        assertEquals(Integer.valueOf(3), captor.getValue().get(2).getFeeType());
        assertEquals("33", captor.getValue().get(2).getUnpaidFee());
        assertEquals(Integer.valueOf(4), captor.getValue().get(3).getFeeType());
        assertEquals(Integer.valueOf(5), captor.getValue().get(4).getFeeType());
        for (ProductFeeDO row : captor.getValue()) {
            assertEquals("20260630", row.getBenchmarkDate());
            assertEquals("SD0791", row.getProductCode());
        }
        server.verify();
    }

    @Test
    public void shouldPreserveOldFeeRowsWhenAllTypeValuesAreNull() {
        ConfirmationInterestRequest request = request();
        request.setHzlx(5);
        server.expect(requestTo(URL)).andRespond(withSuccess(
                "{\"success\":true,\"code\":0,\"data\":[]}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(FEE_URL)).andRespond(withSuccess(
                "{\"code\":0,\"data\":{\"list\":[{\"fcpdm\":\"SD0791\",\"jtglf\":null,\"zfglf\":null,\"wzfglf\":null,"
                        + "\"jtyjbc\":null,\"zfyjbc\":null,\"wzfyjbc\":null,\"jttgf\":null,\"zftgf\":null,\"wzftgf\":null,"
                        + "\"jtxzfwf\":null,\"zfxzfwf\":null,\"wzfxzfwf\":null,\"jtxsfwf\":null,\"zfxsfwf\":null,\"wzfxsfwf\":null}]}}",
                MediaType.APPLICATION_JSON));

        assertEquals(200, service.queryAllAndSave(request).getCode().intValue());
        verify(persistence, never()).replaceProductFeesForInstId(
                org.mockito.ArgumentMatchers.anyString(), anyList());
        server.verify();
    }

    @Test
    public void shouldPreserveOldFeeRowsWhenUpstreamListIsEmpty() {
        ConfirmationInterestRequest request = request();
        request.setHzlx(5);
        server.expect(requestTo(URL)).andRespond(withSuccess(
                "{\"success\":true,\"code\":0,\"data\":[]}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(FEE_URL)).andRespond(withSuccess(
                "{\"code\":0,\"data\":{\"list\":[]}}", MediaType.APPLICATION_JSON));

        assertEquals(200, service.queryAllAndSave(request).getCode().intValue());
        verify(persistence, never()).replaceProductFeesForInstId(
                org.mockito.ArgumentMatchers.anyString(), anyList());
        server.verify();
    }

    @Test
    public void shouldTreatNoDataTextAsEmptyAndPreserveOldFeeRows() {
        ConfirmationInterestRequest request = request();
        request.setHzlx(5);
        server.expect(requestTo(URL)).andRespond(withSuccess(
                "{\"success\":true,\"code\":0,\"data\":[]}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(FEE_URL)).andRespond(withSuccess(
                "{\"code\":0,\"message\":\"操作成功！\",\"data\":\"No Data.\",\"success\":true}",
                MediaType.APPLICATION_JSON));

        assertEquals(200, service.queryAllAndSave(request).getCode().intValue());
        verify(persistence, never()).replaceProductFeesForInstId(
                org.mockito.ArgumentMatchers.anyString(), anyList());
        server.verify();
    }

    @Test
    public void shouldContinueToFeeApiWhenEarlierApisFail() {
        ConfirmationInterestRequest request = request();
        request.setHzlx(5);
        server.expect(requestTo(URL)).andRespond(withServerError());
        server.expect(requestTo(FEE_URL)).andRespond(withSuccess(
                "{\"code\":0,\"data\":{\"list\":[]}}", MediaType.APPLICATION_JSON));

        com.citics.glxt.contractchange.common.result.ContractChangeResult<Void> result =
                service.queryAllAndSave(request);

        assertEquals(500, result.getCode().intValue());
        assertTrue(result.getMessage().contains("托管银行利息接口失败"));
        verify(persistence, never()).replaceProductFeesForInstId(
                org.mockito.ArgumentMatchers.anyString(), anyList());
        server.verify();
    }

    @Test
    public void shouldKeepEarlierWritesWhenFeeApiFails() {
        ConfirmationInterestRequest request = request();
        request.setHzlx(6);
        server.expect(requestTo(INVESTOR_URL)).andRespond(withSuccess(
                "{\"code\":200,\"rows\":[{\"confirmBaseDate\":\"20260630\","
                        + "\"fundCode\":\"SD0791\",\"remainShares\":\"10.00\"}]}",
                MediaType.APPLICATION_JSON));
        server.expect(requestTo(FEE_URL)).andRespond(withSuccess(
                "{\"code\":1,\"message\":\"private upstream detail\",\"data\":{\"list\":[]}}",
                MediaType.APPLICATION_JSON));
        when(persistence.replaceInvestorAssetsForInstId(
                org.mockito.ArgumentMatchers.eq("V10001"), anyList())).thenReturn(1);

        com.citics.glxt.contractchange.common.result.ContractChangeResult<Void> result =
                service.queryAllAndSave(request);

        assertEquals(500, result.getCode().intValue());
        assertTrue(result.getMessage().contains("费用明细接口失败"));
        assertTrue(!result.getMessage().contains("private upstream detail"));
        verify(persistence).replaceInvestorAssetsForInstId(
                org.mockito.ArgumentMatchers.eq("V10001"), anyList());
        verify(persistence, never()).replaceProductFeesForInstId(
                org.mockito.ArgumentMatchers.anyString(), anyList());
        server.verify();
    }

    private void expectEmptyFeeResponse() {
        server.expect(requestTo(FEE_URL)).andRespond(withSuccess(
                "{\"code\":0,\"data\":{\"list\":[]}}", MediaType.APPLICATION_JSON));
    }

    private ConfirmationInterestRequest request() {
        ConfirmationInterestRequest request = new ConfirmationInterestRequest();
        request.setBbh("V10001");
        request.setRq("20260630");
        request.setCpdms(Arrays.asList("SD0791", "SD0792"));
        request.setHzlx(5);
        return request;
    }
}
