package com.wht.Wallets.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WalletResponse {

    private BigDecimal balance;
    private String message;

    public WalletResponse(BigDecimal balance, String message) {
        this.balance = balance;
        this.message = message;
    }


    public WalletResponse(String message) {
        this.message = message;
    }


}
