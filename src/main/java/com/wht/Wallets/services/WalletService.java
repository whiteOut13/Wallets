package com.wht.Wallets.services;

import com.wht.Wallets.Exceptions.InsufficientFundsException;
import com.wht.Wallets.Exceptions.WalletNotFoundException;
import com.wht.Wallets.dto.WalletResponse;
import com.wht.Wallets.dto.TransactionDto;
import com.wht.Wallets.model.OperationType;
import com.wht.Wallets.model.TransactionEntity;
import com.wht.Wallets.model.WalletEntity;
import com.wht.Wallets.repositories.TransactionRepository;
import com.wht.Wallets.repositories.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;


    public WalletResponse balance(UUID walletId) {
        Optional<WalletEntity> optional = walletRepository.findById(walletId);
        if (optional.isEmpty()) {
            log.warn("Кошелек не найден, id={}", walletId);
            throw new WalletNotFoundException("Кошелек не найден, id: " + walletId);
        }

        WalletEntity walletEntity = optional.get();

        log.info("Кошелек найден, id={}", walletId);
        return new WalletResponse(walletEntity.getBalance(), "Баланс успешно получен");
    }

    @Transactional
    public WalletResponse transaction(TransactionDto transactionDto) {
        UUID uuid = transactionDto.getWalletId();
        com.wht.Wallets.model.OperationType operationType = OperationType.valueOf(transactionDto.getOperationType());
        BigDecimal amount = transactionDto.getAmount();

        Optional<WalletEntity> optional = walletRepository.findByIdWithLock(uuid);
        if (optional.isEmpty()) {
            log.warn("Кошелек не существует, id={}", uuid);
            throw  new WalletNotFoundException("Кошелек не существует");
        }

        WalletEntity walletEntity = optional.get();
        String error = null;

        TransactionEntity transactionEntity = new TransactionEntity();
        transactionEntity.setWallet(walletEntity);
        transactionEntity.setAmount(amount);
        transactionEntity.setOperationType(operationType);
        transactionEntity.setCreatedAt(Timestamp.valueOf(LocalDateTime.now()));



        if (operationType.equals(OperationType.DEPOSIT)) {
            BigDecimal balance = walletEntity.getBalance();
            BigDecimal deposit = transactionDto.getAmount();
            BigDecimal newBalance = balance.add(deposit);

            transactionRepository.save(transactionEntity);

            walletEntity.setBalance(newBalance);
            walletRepository.save(walletEntity);

            log.info("Пополнение кошелька, id= " + uuid
                    + ", на сумму " + deposit);

        }

        if (operationType.equals(OperationType.WITHDRAW)) {


            BigDecimal balance = walletEntity.getBalance();
            BigDecimal withdrawal = transactionDto.getAmount();

            int i = balance.compareTo(withdrawal);
            if (i < 0) {
                log.warn("Недостаточно средст, баланс: {}", balance);
                error = "Недостаточно средст для списания, баланс: " + balance;
                transactionEntity.setError(error);
                transactionEntity.setOperationType(OperationType.ERROR);
                transactionRepository.save(transactionEntity);

                throw new InsufficientFundsException("Недостаточно средств, баланс: " + balance);
            }

            BigDecimal newBalance = balance.subtract(withdrawal);

            walletEntity.setBalance(newBalance);
            walletRepository.save(walletEntity);

            transactionRepository.save(transactionEntity);
            log.info("Списание с кошелька, id= " + uuid
                    + ", на сумму " + withdrawal);

        }

        return new WalletResponse(walletEntity.getBalance(), "Операция прошла успешно");
    }
}
