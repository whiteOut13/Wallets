package com.wht.Wallets.services;


import com.wht.Wallets.Exceptions.InsufficientFundsException;
import com.wht.Wallets.Exceptions.WalletNotFoundException;
import com.wht.Wallets.dto.TransactionDto;
import com.wht.Wallets.dto.WalletResponse;
import com.wht.Wallets.model.WalletEntity;
import com.wht.Wallets.repositories.TransactionRepository;
import com.wht.Wallets.repositories.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;


@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты Wallet Service")
public class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private TransactionRepository transactionRepository;

    private WalletService walletService;

    @BeforeEach
    void setUp() {
        walletService = new WalletService(walletRepository, transactionRepository);
    }


    @Nested
    @DisplayName("Тесты получения баланса")
    class BalanceTests {
        @Test
        @DisplayName("Если кошелёк существует — должен вернуть WalletResponse с балансом")
        void balanceWhenWalletExistsShouldReturnWalletResponse() {
            UUID walletId = UUID.randomUUID();
            WalletEntity walletEntity = new WalletEntity();

            walletEntity.setWalletId(walletId);
            walletEntity.setBalance(new BigDecimal(100));

            given(walletRepository.findById(eq(walletId))).willReturn(Optional.of(walletEntity));

            WalletResponse response = walletService.balance(walletId);

            assertThat(response.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(100.0));
            assertThat(response.getMessage()).isEqualTo("Баланс успешно получен");
        }


        @Test
        @DisplayName("Если кошелёк не существует — должен вернуть ошибку")
        void balanceWhenWalletNotExistsShouldReturnError() {
            UUID walletId = UUID.randomUUID();
            String errorMessage = "Кошелек не найден, id: " + walletId;

            given(walletRepository.findById(walletId)).willThrow(new WalletNotFoundException(errorMessage));

            WalletNotFoundException exception = assertThrows(
                    WalletNotFoundException.class,
                    () -> walletService.balance(walletId)
            );

            assertThat(exception.getMessage()).isEqualTo(errorMessage);
        }
    }

    @Nested
    @DisplayName("Тесты выполнения транзакции")
    class TransactionTests {
        @Test
        @DisplayName("Если кошелёк существует и денег достаточно — должен вернуть сообщение об успешной операции")
        void transactionWhenDepositSuccess() {
            UUID walletId = UUID.randomUUID();

            TransactionDto transactionDto = new TransactionDto(
                    walletId,
                    "DEPOSIT",
                    new BigDecimal(50)
            );

            WalletEntity walletEntity = new WalletEntity();
            walletEntity.setWalletId(walletId);
            walletEntity.setBalance(new BigDecimal(100));

            given(walletRepository.findByIdWithLock(walletId)).willReturn(Optional.of(walletEntity));
            given(walletRepository.save(any(WalletEntity.class))).willAnswer(invocation -> invocation.getArgument(0));

            WalletResponse response = walletService.transaction(transactionDto);

            assertThat(response.getMessage()).isEqualTo("Операция прошла успешно");
        }

        @Test
        @DisplayName("Если тип операции — списание и средств достаточно — должен вернуть сообщение об успехе")
        void transactionWhenWithdrawSuccess() {
            UUID walletId = UUID.randomUUID();
            TransactionDto transactionDto = new TransactionDto(walletId, "WITHDRAW", new BigDecimal("300.00"));

            WalletEntity walletEntity = new WalletEntity();
            walletEntity.setWalletId(walletId);
            walletEntity.setBalance(new BigDecimal("500.00"));

            given(walletRepository.findByIdWithLock(walletId)).willReturn(Optional.of(walletEntity));
            given(walletRepository.save(any(WalletEntity.class))).willAnswer(invocation -> invocation.getArgument(0));

            WalletResponse response = walletService.transaction(transactionDto);

            assertThat(response.getMessage()).isEqualTo("Операция прошла успешно");
        }

        @Test
        @DisplayName("Если тип операции — списание и средств не достаточно — должен вернуть сообщение об ошибке и баланс")
        void transactionWhenWithdrawNotSuccess() {
            UUID walletId = UUID.randomUUID();
            TransactionDto transactionDto = new TransactionDto(walletId, "WITHDRAW", new BigDecimal("300.00"));

            WalletEntity walletEntity = new WalletEntity();
            walletEntity.setWalletId(walletId);
            walletEntity.setBalance(new BigDecimal("100.00"));

            given(walletRepository.findByIdWithLock(walletId)).willReturn(Optional.of(walletEntity));

            InsufficientFundsException exception = assertThrows(
                    InsufficientFundsException.class,
                    () -> walletService.transaction(transactionDto)
            );

            assertThat(exception.getMessage()).isEqualTo("Недостаточно средств, баланс: 100.00");

        }
    }
}
