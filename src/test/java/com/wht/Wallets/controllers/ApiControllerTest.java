package com.wht.Wallets.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wht.Wallets.Exceptions.WalletNotFoundException;
import com.wht.Wallets.dto.TransactionDto;
import com.wht.Wallets.dto.WalletResponse;
import com.wht.Wallets.services.WalletService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;


import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@TestPropertySource(properties = {
        "server.port=0"  // или любое конкретное значение, например 8080
})
@WebMvcTest(ApiController.class)
@DisplayName("Тесты контроллера API кошельков")
public class ApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WalletService walletService;

    @Autowired
    private ObjectMapper objectMapper;


    @Nested
    @DisplayName("Тесты получения баланса")
    class BalanceTests {

        @Test
        @DisplayName("GET /api/v1/wallets/{id} — должен вернуть баланс, если кошелёк существует")
        void balanceWhenWalletExists() throws Exception {
            UUID walletUuid = UUID.randomUUID();
            String message = "Баланс успешно получен";
            WalletResponse mockResponse = new WalletResponse(new BigDecimal(2.0E02), message);

            given(walletService.balance(eq(walletUuid))).willReturn(mockResponse);

            mockMvc.perform(get("/api/v1/wallets/{walletUuid}", walletUuid)
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.message").value("Баланс успешно получен"))
                    .andExpect(jsonPath("$.balance").value(200.0));
        }

        @Test
        @DisplayName("POST /api/v1/wallet/{id} — должен выбросить исключение, если кошелек не существует")
        void balanceWhenWalletNotExists() throws Exception {
            UUID walletUuid = UUID.randomUUID();
            String errorMessage = "Кошелек не найден, id: " + walletUuid;

            given(walletService.balance(eq(walletUuid))).willThrow(new WalletNotFoundException(errorMessage));

            mockMvc.perform(get("/api/v1/wallets/{walletUuid}", walletUuid)
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Кошелек не найден, id: " + walletUuid));
        }
    }


    @Nested
    @DisplayName("Тесты выполнения транзакции")
    class TransactionTests {

        @Test
        @DisplayName("POST /api/v1/wallet — должен выполнить транзакцию и вернуть обновлённый баланс")
        void transactionWhenValidRequestShouldReturnWalletResponse() throws Exception{
            TransactionDto transactionDto = new TransactionDto(
                    UUID.randomUUID(),
                    "DEPOSIT",
                    new BigDecimal(50)
            );

            WalletResponse mockResponse = new WalletResponse(new BigDecimal(50), "Операция прошла успешно");
            given(walletService.transaction(any(TransactionDto.class))).willReturn(mockResponse);

            mockMvc.perform(post("/api/v1/wallet")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(transactionDto)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.balance").value(50.0))
                    .andExpect(jsonPath("$.message").value("Операция прошла успешно"));
        }

        @Test
        @DisplayName("POST /api/v1/wallet, Невалидный запрос — должен вернуть 400")
        void transaction_WhenInvalidRequest_ShouldReturn400() throws Exception {
            TransactionDto transactionDto = new TransactionDto(
                    UUID.randomUUID(),
                    "",
                    new BigDecimal(50)
            );

            WalletResponse mockResponse = new WalletResponse("Ошибка валидации operationType: must not be blank; " +
                    "operationType: Тип операции должен быть DEPOSIT или WITHDRAW");
            given(walletService.transaction(any(TransactionDto.class))).willReturn(mockResponse);

            mockMvc.perform(post("/api/v1/wallet")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(transactionDto)))
                    .andExpect(status().is4xxClientError())
                    .andExpect(jsonPath("$.message").value(containsString("must not be blank")));
        }
    }
}
