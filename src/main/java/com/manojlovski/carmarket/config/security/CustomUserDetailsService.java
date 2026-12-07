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
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    private final AccountRepository accountRepository;

    // People log in with their username or their email. Anything with an "@" is looked up as an email first
    // (emails are kept in lower case; an old one in other letters is found too, as long as that doesn't make it
    // match more than one account), and only then as a username,
    // for accounts made before usernames had to be free of "@". So an old username can't block someone else's
    // email login.
    @Override
    public UserDetails loadUserByUsername(String login) throws UsernameNotFoundException {
        Optional<Account> account = login.contains("@")
                ? accountRepository.findByEmail(login.toLowerCase(Locale.ROOT))
                        .or(() -> onlyMatch(accountRepository.findAllByEmailIgnoreCase(login)))
                        .or(() -> accountRepository.findByUsername(login))
                : accountRepository.findByUsername(login);

        return mapToCustomUserDetails(account.orElseThrow(() -> new UsernameNotFoundException("User not found")));
    }

    // For a browser that logs in with its cookie (see LoginTokens), whose token already says which account it is
    public CustomUserDetails loadUserByAccount(Account account) {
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
        userDetails.setRole(account.getRole());
        userDetails.setBlocked(account.isBlocked());
        userDetails.setEmailVerified(account.isEmailVerified());
        return userDetails;
    }
}
