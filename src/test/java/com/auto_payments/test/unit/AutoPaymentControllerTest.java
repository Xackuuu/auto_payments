package com.auto_payments.test.unit;

import com.auto_payments.controller.AutoPaymentController;
import com.auto_payments.dto.rq.AutoPaymentCreateRequest;
import com.auto_payments.dto.rs.AutoPaymentResponse;
import com.auto_payments.service.AutoPaymentService;
import com.auto_payments.test.util.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(AutoPaymentController.class)
public class AutoPaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private AutoPaymentService autoPaymentService;

    @Test
    void shouldCreateAutoPayment() throws Exception {
        AutoPaymentCreateRequest request = TestDataFactory.createValidAutoPaymentCreateRequest();
        AutoPaymentResponse response = TestDataFactory.createValidAutoPaymentResponse();


        when(autoPaymentService.create(any(AutoPaymentCreateRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/auto-payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(response.name()))
                .andExpect(jsonPath("$.description").value(response.description()))
                .andExpect(jsonPath("$.status").value(response.status().name()))
                .andExpect(jsonPath("$.period").value(response.period().name()));


        verify(autoPaymentService, times(1))
                .create(any(AutoPaymentCreateRequest.class));

    }

}
