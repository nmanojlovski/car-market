package com.manojlovski.carmarket.config.security;

import com.manojlovski.carmarket.config.security.user.CustomUserDetails;
import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    private final AccountRepository accountRepository;

    // People log in with their username or their email. Usernames can't contain "@", so the two never clash.
    // The email may be typed in any case, as long as that doesn't make it match more than one account.
    @Override
    public UserDetails loadUserByUsername(String login) throws UsernameNotFoundException {
        Account account = accountRepository.findByUsername(login)
                .or(() -> accountRepository.findByEmail(login))
                .or(() -> onlyMatch(accountRepository.findAllByEmailIgnoreCase(login)))
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        return mapToCustomUserDetails(account);
    }

    private static Optional<Account> onlyMatch(List<Account> accounts) {
        return accounts.size() == 1 ? Optional.of(accounts.getFirst()) : Optional.empty();
    }

    private CustomUserDetails mapToCustomUserDetails(Account account) {
        CustomUserDetails userDetails = new CustomUserDetails();
        userDetails.setAccountId(account.getId());
        userDetails.setUsername(account.getUsername());
        userDetails.setEmail(account.getEmail());
        userDetails.setPassword(account.getPassword());
        userDetails.setCustomerId(account.getCustomer() != null ? account.getCustomer().getId() : null);
        return userDetails;
    }
}
