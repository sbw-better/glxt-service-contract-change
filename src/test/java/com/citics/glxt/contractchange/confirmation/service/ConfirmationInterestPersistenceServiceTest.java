package com.citics.glxt.contractchange.confirmation.service;

import com.citics.glxt.contractchange.confirmation.mapper.ConfirmationInterestMapper;
import com.citics.glxt.contractchange.confirmation.model.ConfirmationInterestDO;
import com.citics.glxt.contractchange.confirmation.model.InvestorConfirmationDO;
import com.citics.glxt.contractchange.confirmation.model.ProductFeeDO;
import org.junit.Test;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ConfirmationInterestPersistenceServiceTest {
    @Test
    public void shouldDeleteThenInsertInsideRollbackEnabledTransaction() throws Exception {
        ConfirmationInterestMapper mapper = mock(ConfirmationInterestMapper.class);
        ConfirmationInterestPersistenceService service = new ConfirmationInterestPersistenceService(mapper);
        ConfirmationInterestDO row = new ConfirmationInterestDO();
        row.setProductCode("SD0791");
        when(mapper.insert(row)).thenReturn(1);

        assertEquals(1, service.replaceForInstId("V10001", Arrays.asList(row)));

        org.mockito.InOrder order = inOrder(mapper);
        order.verify(mapper).deleteByInstId("V10001");
        order.verify(mapper).insert(row);
        assertEquals("V10001", row.getInstId());

        Method method = ConfirmationInterestPersistenceService.class
                .getMethod("replaceForInstId", String.class, java.util.List.class);
        Transactional transactional = method.getAnnotation(Transactional.class);
        assertNotNull(transactional);
        assertEquals(1, transactional.rollbackFor().length);
        assertEquals(Exception.class, transactional.rollbackFor()[0]);
    }

    @Test
    public void shouldPropagateInsertFailureSoTransactionCanRollbackDelete() {
        ConfirmationInterestMapper mapper = mock(ConfirmationInterestMapper.class);
        ConfirmationInterestPersistenceService service = new ConfirmationInterestPersistenceService(mapper);
        ConfirmationInterestDO row = new ConfirmationInterestDO();
        when(mapper.insert(row)).thenThrow(new IllegalStateException("insert failed"));

        try {
            service.replaceForInstId("V10001", Arrays.asList(row));
            org.junit.Assert.fail("Expected insert failure");
        } catch (IllegalStateException ex) {
            assertEquals("insert failed", ex.getMessage());
        }
        verify(mapper).deleteByInstId("V10001");
        verify(mapper).insert(row);
    }

    @Test
    public void shouldReplaceInvestorRowsWithItsOwnRollbackEnabledTransaction() throws Exception {
        ConfirmationInterestMapper mapper = mock(ConfirmationInterestMapper.class);
        ConfirmationInterestPersistenceService service = new ConfirmationInterestPersistenceService(mapper);
        InvestorConfirmationDO row = new InvestorConfirmationDO();
        row.setFundCode("SD0791");
        when(mapper.insertInvestorAsset(row)).thenReturn(1);

        assertEquals(1, service.replaceInvestorAssetsForInstId("V10001", Arrays.asList(row)));
        org.mockito.InOrder order = inOrder(mapper);
        order.verify(mapper).deleteInvestorAssetsByInstId("V10001");
        order.verify(mapper).insertInvestorAsset(row);
        assertEquals("V10001", row.getInstId());

        Method method = ConfirmationInterestPersistenceService.class
                .getMethod("replaceInvestorAssetsForInstId", String.class, java.util.List.class);
        Transactional transactional = method.getAnnotation(Transactional.class);
        assertNotNull(transactional);
        assertEquals(Exception.class, transactional.rollbackFor()[0]);
    }

    @Test
    public void shouldReplaceProductFeeRowsInsideRollbackEnabledTransaction() throws Exception {
        ConfirmationInterestMapper mapper = mock(ConfirmationInterestMapper.class);
        ConfirmationInterestPersistenceService service = new ConfirmationInterestPersistenceService(mapper);
        ProductFeeDO row = new ProductFeeDO();
        row.setFeeType(1);
        row.setProductCode("SD0791");
        when(mapper.insertProductFee(row)).thenReturn(1);

        assertEquals(1, service.replaceProductFeesForInstId("V10001", Arrays.asList(row)));

        org.mockito.InOrder order = inOrder(mapper);
        order.verify(mapper).deleteProductFeesByInstId("V10001");
        order.verify(mapper).insertProductFee(row);
        assertEquals("V10001", row.getInstId());

        Method method = ConfirmationInterestPersistenceService.class
                .getMethod("replaceProductFeesForInstId", String.class, java.util.List.class);
        Transactional transactional = method.getAnnotation(Transactional.class);
        assertNotNull(transactional);
        assertEquals(Exception.class, transactional.rollbackFor()[0]);
    }

    @Test
    public void shouldPropagateProductFeeInsertFailureSoDeleteCanRollback() {
        ConfirmationInterestMapper mapper = mock(ConfirmationInterestMapper.class);
        ConfirmationInterestPersistenceService service = new ConfirmationInterestPersistenceService(mapper);
        ProductFeeDO row = new ProductFeeDO();
        when(mapper.insertProductFee(row)).thenThrow(new IllegalStateException("insert failed"));

        try {
            service.replaceProductFeesForInstId("V10001", Arrays.asList(row));
            org.junit.Assert.fail("Expected insert failure");
        } catch (IllegalStateException ex) {
            assertEquals("insert failed", ex.getMessage());
        }
        verify(mapper).deleteProductFeesByInstId("V10001");
        verify(mapper).insertProductFee(row);
    }
}
