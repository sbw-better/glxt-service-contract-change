package com.citics.glxt.contractchange.confirmation.controller;

import com.citics.glxt.contractchange.common.handler.GlobalExceptionHandler;
import com.citics.glxt.contractchange.confirmation.model.ConfirmationInterestRequest;
import com.citics.glxt.contractchange.confirmation.service.ConfirmationInterestService;
import org.junit.Before;
import org.junit.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class ConfirmationInterestControllerTest {
    private ConfirmationInterestService service;
    private MockMvc mockMvc;

    @Before
    public void setUp() {
        service = mock(ConfirmationInterestService.class);
        when(service.queryAllAndSave(any(ConfirmationInterestRequest.class)))
                .thenReturn(com.citics.glxt.contractchange.common.result.ContractChangeResult.success(
                        "ok", null));
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new ConfirmationInterestController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).setValidator(validator).build();
    }

    @Test
    public void shouldAcceptNewFieldsAndRouteToService() throws Exception {
        mockMvc.perform(post("/service/confirmation/interest/query").contentType("application/json")
                        .content("{\"bbh\":\"V10001\",\"rq\":\"20260630\","
                                + "\"cpdms\":[\"SD0791\"],\"hzlx\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(service).queryAllAndSave(any(ConfirmationInterestRequest.class));
    }

    @Test
    public void shouldRejectMalformedDateBeforeCallingService() throws Exception {
        mockMvc.perform(post("/service/confirmation/interest/query").contentType("application/json")
                        .content("{\"bbh\":\"10001\",\"rq\":\"2026-06-30\","
                                + "\"cpdms\":[\"SD0791\"],\"hzlx\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
        verify(service, never()).queryAllAndSave(any(ConfirmationInterestRequest.class));
    }

    @Test
    public void shouldRejectUnsupportedConfirmationTypeBeforeCallingService() throws Exception {
        mockMvc.perform(post("/service/confirmation/interest/query").contentType("application/json")
                        .content("{\"bbh\":\"V10001\",\"rq\":\"20260630\","
                                + "\"cpdms\":[\"SD0791\"],\"hzlx\":7}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
        verify(service, never()).queryAllAndSave(any(ConfirmationInterestRequest.class));
    }

    @Test
    public void shouldRejectJsonNullBody() throws Exception {
        mockMvc.perform(post("/service/confirmation/interest/query").contentType("application/json").content("null"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
        verify(service, never()).queryAllAndSave(any(ConfirmationInterestRequest.class));
    }
}
