package com.channelflow.account;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountService implements UserDetailsService {
    private final AccountMapper accounts;
    private final PasswordEncoder encoder;
    private final Clock clock;

    AccountService(AccountMapper accounts, PasswordEncoder encoder, Clock clock) {
        this.accounts = accounts;
        this.encoder = encoder;
        this.clock = clock;
    }

    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public void signup(String email, String password, String displayName) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72 || normalize(email).length() > 254) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        String id = "user-" + UUID.randomUUID();
        String hash = encoder.encode(password);
        try {
            accounts.insert(id, normalize(email), displayName.strip(), clock.instant());
        } catch (DuplicateKeyException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        if (accounts.insertPassword(id, hash) != 1) {
            throw new IllegalStateException("Missing credential");
        }
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        var login = accounts.login(normalize(email))
                .orElseThrow(() -> new UsernameNotFoundException("Invalid login"));
        // Spring erases the hash after authentication. The session name is the public ID.
        return User.withUsername(login.userId()).password(login.hash()).roles("USER").build();
    }

    public Optional<Long> findActive(String userId) {
        return accounts.activeId(userId);
    }

    String displayName(String userId) {
        return accounts.displayName(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
