package com.brandanalytics.authservice.services;

import com.brandanalytics.authservice.dto.*;
import com.brandanalytics.authservice.exceptions.UserEmailAlreadyExistsException;
import com.brandanalytics.authservice.models.Role;
import com.brandanalytics.authservice.models.User;
import com.brandanalytics.authservice.properties.JwtProperties;
import com.brandanalytics.authservice.repositories.TokenRepository;
import com.brandanalytics.authservice.repositories.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    private final AuthenticationManager authenticationManager;

    private final JwtService jwtService;

    private final UserDetailsService userDetailsService;

    private final TokenRepository tokenRepository;

    private final JwtProperties jwtProperties;

    public AuthServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager, JwtService jwtService, UserDetailsService userDetailsService, TokenRepository repository, JwtProperties jwtProperties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.tokenRepository = repository;
        this.jwtProperties = jwtProperties;
    }

    @Override
    @Transactional
    public RegisterResponse createUser(UserCreateRequest request) {
        log.debug("AuthService: start creating user: {}", request);
        String email = normalizeEmail(request.email());

        if (userRepository.existsByEmail(email)) {
            log.debug("User with email already exists");
            throw new UserEmailAlreadyExistsException();
        }

        User user = User.builder()
                .username(request.username())
                .email(email)
                .password(passwordEncoder.encode(request.password()))
                .role(Role.USER)
                .build();

        User savedUser = userRepository.save(user);

        log.info("User was created: {}, {}", savedUser.getEmail(), savedUser.getUsername());
        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getEmail(),
                Instant.now()
        );
    }

    @Override
    public TokenPair authenticate(UserLoginRequest request) {
        String email = normalizeEmail(request.email());

        log.debug("Authenticating user: {}", email);

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        email,
                        request.password()
                )
        );

        log.debug("Authenticating successful for {}", email);

        TokenPair tokenPair = jwtService.generateTokenPair(authentication);
        log.debug("Tokens have been created");
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        tokenRepository.storeRefreshToken(
                userDetails.getUsername(),
                tokenPair.refreshToken(),
                jwtProperties.refreshExpiration()
        );

        log.debug("Refresh token stored");

        return tokenPair;
    }

    @Override
    public TokenPair refreshToken(RefreshTokenRequest request) {
        log.debug("AuthService: start replace token");
        String refreshToken = request.refreshToken();

        if (!jwtService.isRefreshToken(refreshToken)) {
            log.error("Invalid refresh token");
            throw new IllegalArgumentException("Invalid refresh token");
        }

        String username = jwtService.extractUsernameFromToken(refreshToken);

        if (username == null) {
            log.error("Invalid refresh token");
            throw new IllegalArgumentException(
                    "Invalid refresh token"
            );
        }

        if (!tokenRepository.isRefreshTokenValid(username, refreshToken)) {
            log.error("Refresh token is revoked or invalid");

            throw new IllegalArgumentException(
                    "Refresh token is revoked or invalid"
            );
        }

        UserDetails userDetails = userDetailsService.loadUserByUsername(username);

        log.debug("Username: {}", userDetails.getUsername());


        Authentication authentication = new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities()
        );

        TokenPair newTokenPair = jwtService.generateTokenPair(authentication);

        log.debug("New pair of Tokens has been created");

        tokenRepository.storeRefreshToken(
                username,
                newTokenPair.refreshToken(),
                jwtProperties.refreshExpiration()
        );

        return newTokenPair;
    }


    @Override
    public void logout() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !(authentication.getPrincipal() instanceof  UserDetails userDetails)) {
            log.error("User is not authenticated");
            throw new IllegalStateException(
                    "User is not authenticated"
            );
        }

        tokenRepository.removeRefreshToken(userDetails.getUsername());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
