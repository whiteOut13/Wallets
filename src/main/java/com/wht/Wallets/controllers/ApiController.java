package com.wht.Wallets.controllers;

import com.wht.Wallets.dto.WalletResponse;
import com.wht.Wallets.dto.TransactionDto;
import com.wht.Wallets.services.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ApiController {

    public final WalletService walletService;

    @GetMapping("v1/wallets/{walletUuid}")
    public ResponseEntity<WalletResponse> balance(@PathVariable UUID walletUuid) {
        return ResponseEntity.ok(walletService.balance(walletUuid));
    }

    @PostMapping("v1/wallet")
    public ResponseEntity<WalletResponse> transaction(@Valid @RequestBody TransactionDto transaction) {
        return ResponseEntity.ok(walletService.transaction(transaction));
    }
}
