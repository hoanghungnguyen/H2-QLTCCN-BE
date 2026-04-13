package com.finance.quanlytccn.dto.response;

import com.finance.quanlytccn.domain.enums.TransactionType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class TransactionResponse {
    private Long id;
    private TransactionType type;
    private BigDecimal amount;
    private String note;
    private LocalDateTime transactionDate;
    
    private WalletResponse wallet;
    private CategoryResponse category; // Can be null if TRANSFER
    private WalletResponse toWallet; // Can be null if INCOME/EXPENSE
}
