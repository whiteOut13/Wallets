package com.wht.Wallets.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class TransactionDto {

    @NotNull(message = "не должен быть null")
    private UUID walletId;

    @NotBlank
    @Pattern(regexp = "DEPOSIT|WITHDRAW", message = "Тип операции должен быть DEPOSIT или WITHDRAW")
    private String operationType;

    @NotNull
    @DecimalMin(value = "0.01", message = "Сумма операции должна быть больше 0")
    private BigDecimal amount;
}
