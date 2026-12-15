package com.fraud_detection.accountservice.dto;


import com.fraud_detection.accountservice.entity.AccountType;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateAccountRequest {
    @NotBlank(message="Account holder name is required")
    private String accountHolderName;

    @NotBlank(message="Account holder name is required")
    @Email(message="Invalid email format")
    private String email;

    @NotBlank(message="Phone number is required")
    private String phone;

   @NotNull(message="Account type is required")
    private AccountType accountType;

    @NotNull(message="Initial deposit is required")
    @Positive(message="Initial deposit must be positive")
    private BigDecimal initialDeposit;
}
