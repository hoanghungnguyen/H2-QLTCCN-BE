package com.finance.quanlytccn.dto.request;

import com.finance.quanlytccn.domain.enums.WalletType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class WalletRequest {
    @NotBlank(message = "Tên ví không được để trống")
    private String name;

    @NotNull(message = "Loại ví không được để trống")
    private WalletType type;

    private BigDecimal balance = BigDecimal.ZERO;

    private String currency = "VND";
}
