package com.finance.ledger.producer.controller;

import com.finance.ledger.producer.config.SecurityFilter;
import com.finance.ledger.producer.service.TransactionProducerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TransactionController.class)
@Import(SecurityFilter.class)
@TestPropertySource(properties = "app.security.api-key=test-key")
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TransactionProducerService transactionProducerService;

    @Test
    void acceptsValidTransactionRequests() throws Exception {
        mockMvc.perform(post("/transactions")
                        .header("X-API-Key", "test-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "idem-100",
                                  "userId": "user-100",
                                  "amount": 1250.50,
                                  "currency": "INR",
                                  "timestamp": "2026-04-17T13:00:00Z"
                                }
                                """))
                .andExpect(status().isAccepted())
                .andExpect(content().string("Transaction accepted for processing"));

        verify(transactionProducerService).publishTransaction(any());
    }

    @Test
    void rejectsInvalidTransactionPayloads() throws Exception {
        mockMvc.perform(post("/transactions")
                        .header("X-API-Key", "test-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "",
                                  "userId": "user-100",
                                  "amount": 0,
                                  "currency": "INR"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(transactionProducerService, never()).publishTransaction(any());
    }

    @Test
    void rejectsRequestsWithMissingApiKey() throws Exception {
        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "idem-101",
                                  "userId": "user-100",
                                  "amount": 1250.50,
                                  "currency": "INR"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        verify(transactionProducerService, never()).publishTransaction(any());
    }
}
