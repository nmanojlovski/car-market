package com.manojlovski.carmarket.service.impl;

import com.manojlovski.carmarket.config.exception.ConflictException;
import com.manojlovski.carmarket.config.exception.ForbiddenException;
import com.manojlovski.carmarket.config.exception.NotFoundException;
import com.manojlovski.carmarket.config.security.context.SecurityContext;
import com.manojlovski.carmarket.dto.request.AccountRequest;
import com.manojlovski.carmarket.dto.response.AccountResponse;
import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.model.Customer;
import com.manojlovski.carmarket.repository.AccountRepository;
import com.manojlovski.carmarket.repository.CustomerRepository;
import com.manojlovski.carmarket.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityContext securityContext;

    @Override
    public AccountResponse getCurrentAccount() {
        return mapToAccountResponse(findAccount(securityContext.getPrincipal().getAccountId()));
    }

    @Override
    public AccountResponse findById(String id) {
        requireOwnAccount(id);
        return mapToAccountResponse(findAccount(id));
    }

    @Override
    @Transactional
    public AccountResponse createAccount(AccountRequest accountRequest) {
        requireNoAtSign(accountRequest.getUsername());
        requireUniqueUsernameAndEmail(accountRequest, null);

        Account account = new Account();
        account.setUsername(accountRequest.getUsername());
        account.setPassword(passwordEncoder.encode(accountRequest.getPassword()));
        account.setEmail(accountRequest.getEmail());
        accountRepository.save(account);

        return mapToAccountResponse(account);
    }

    @Override
    @Transactional
    public AccountResponse updateAccount(String id, AccountRequest accountRequest) {
        requireOwnAccount(id);
        Account account = findAccount(id);
        // An account made before usernames had to be free of "@" may keep its name, but not pick a new one with it
        if (!accountRequest.getUsername().equals(account.getUsername())) {
            requireNoAtSign(accountRequest.getUsername());
        }
        requireUniqueUsernameAndEmail(accountRequest, id);

        account.setUsername(accountRequest.getUsername());
        account.setPassword(passwordEncoder.encode(accountRequest.getPassword()));
        account.setEmail(accountRequest.getEmail());
        accountRepository.save(account);

        return mapToAccountResponse(account);
    }

    @Override
    @Transactional
    public void deleteAccount(String id) {
        requireOwnAccount(id);
        Account account = findAccount(id);
        Customer customer = account.getCustomer();

        accountRepository.delete(account);
        // The customer profile and its cars belong to this account, so they go with it
        if (customer != null) {
            customerRepository.delete(customer);
        }
    }

    private Account findAccount(String id) {
        return accountRepository.findById(id).orElseThrow(
                () -> new NotFoundException("Account with the id: " + id + " not found")
        );
    }

    private void requireOwnAccount(String id) {
        if (!id.equals(securityContext.getPrincipal().getAccountId())) {
            throw new ForbiddenException("You can only access your own account");
        }
    }

    // So that a username can never be mistaken for an email when logging in
    private static void requireNoAtSign(String username) {
        if (username.contains("@")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username must not contain @");
        }
    }

    // accountId is the account being updated, or null when creating a new one
    private void requireUniqueUsernameAndEmail(AccountRequest accountRequest, String accountId) {
        accountRepository.findByUsername(accountRequest.getUsername())
                .filter(other -> !other.getId().equals(accountId))
                .ifPresent(other -> {
                    throw new ConflictException("Username " + accountRequest.getUsername() + " is already taken");
                });
        // Compared ignoring case, since logging in by email ignores it too
        accountRepository.findAllByEmailIgnoreCase(accountRequest.getEmail()).stream()
                .filter(other -> !other.getId().equals(accountId))
                .findFirst()
                .ifPresent(other -> {
                    throw new ConflictException("Email " + accountRequest.getEmail() + " is already in use");
                });
    }

    private AccountResponse mapToAccountResponse(Account account) {
        AccountResponse accountResponse = new AccountResponse();
        accountResponse.setId(account.getId());
        accountResponse.setUsername(account.getUsername());
        accountResponse.setEmail(account.getEmail());
        accountResponse.setRole(account.getRole());

        if (account.getCustomer() != null) {
            accountResponse.setCustomerId(account.getCustomer().getId());
        }

        accountResponse.setCreatedAt(account.getCreatedAt());
        accountResponse.setUpdatedAt(account.getUpdatedAt());

        return accountResponse;
    }

}
