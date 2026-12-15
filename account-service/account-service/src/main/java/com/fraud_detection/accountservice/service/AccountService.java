package com.fraud_detection.accountservice.service;

import com.fraud_detection.accountservice.dto.AccountResponse;
import com.fraud_detection.accountservice.dto.CreateAccountRequest;
import com.fraud_detection.accountservice.entity.Account;
import com.fraud_detection.accountservice.entity.AccountStatus;
import com.fraud_detection.accountservice.entity.AccountType;
import com.fraud_detection.accountservice.repository.AccountRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.Objects;

@Service
@Slf4j
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private  static final SecureRandom secureRandom=new SecureRandom();
    public @Nullable AccountResponse createAccount(@Valid CreateAccountRequest request) {
        log.info("Creating account for: {}", request.getEmail());

        if(accountRepository.existsByEmail(request.getEmail())){
            throw new RuntimeException(("Account is already existed: " + request.getEmail()));

        }
        Account account= Account.builder()
                .accountHolderName(request.getAccountHolderName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .accountType(request.getAccountType())
                .accountStatus(AccountStatus.ACTIVE)
                .balance(request.getInitialDeposit())
                .accountNumber(generateAccountNumber())
                .dailyTransactionLimit(
                        request.getAccountType()== AccountType.SAVINGS
                         ? new BigDecimal("100000")
                          : new BigDecimal("500000")
                )
                .build();

        Account savedAccount=accountRepository.save(account);
        log.info("Account created: {}", savedAccount.getAccountNumber());


        return mapToResponse(savedAccount);
    }

    private String generateAccountNumber(){
              String accountNumber;
              do{
                  long number= secureRandom.nextLong(1_000_000_000_000L);

                  accountNumber=String.format("%012d",number);
              }while(accountRepository.existsByAccountNumber(accountNumber));

              return accountNumber;
    }

    private AccountResponse mapToResponse(Account account){
        AccountResponse response = new AccountResponse();
        response.setId(account.getId());
        response.setAccountNumber(account.getAccountNumber());
        response.setAccountHolderName(account.getAccountHolderName());
        response.setEmail(account.getEmail());
        response.setPhone(account.getPhone());
        response.setAccountType(account.getAccountType());
        response.setAccountStatus(account.getAccountStatus());
        response.setBalance(account.getBalance());
        response.setDailyTransactionLimit(account.getDailyTransactionLimit());
        response.setCreatedAt(account.getCreatedAt());

        return response;
    }

    public  AccountResponse getAccount(String accountNumber) {
            Account account= accountRepository.findByAccountNumber(accountNumber)
                    .orElseThrow(()-> new RuntimeException("Account not found"));

            return mapToResponse(account);

    }

    public @Nullable BigDecimal getBalance(String accountNumber) {

        Account account= accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(()-> new RuntimeException("Account not found"));

        return account.getBalance();

    }
/**  Called by Fraud Detection Service via Kafka**/
    public void blockAccount(String accountNumber) {

        log.info("Blocking account: {}" ,  accountNumber);
        Account account= accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(()-> new RuntimeException("Account not found"));

        account.setAccountStatus(AccountStatus.BLOCKED);
        accountRepository.save(account);
        log.info("Account Blocked:  {}",accountNumber);
    }
/** deduct balance from sender request which is called by transaction service **/
    public void deductBalance(String accountNumber, BigDecimal amount) {
        log.info("Deducting balance {} from account: {}", accountNumber);

        Account account= accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(()-> new RuntimeException("Account not found"));

        if(account.getAccountStatus() != AccountStatus.ACTIVE){
            throw new RuntimeException("Account is not active " + accountNumber );
        }
        if(account.getBalance().compareTo(amount)<0){
            throw new RuntimeException("Insufficient fund for account" + accountNumber);
        }

        account.setBalance(account.getBalance().subtract(amount));

        accountRepository.save(account);
        log.info("Balance updated. New Balance : {}" + account.getBalance());


    }
/**  credit balance called by transaction service via kafka **/
    public void creditBalance(String accountNumber, BigDecimal amount) {
           log.info("Crediting {} to account: {} " , amount, accountNumber);
        Account account= accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(()-> new RuntimeException("Account not found"));

        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);
        log.info("Balance Credited. New Balance: {}", account.getBalance());

    }
}
