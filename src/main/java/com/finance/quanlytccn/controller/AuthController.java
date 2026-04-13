package com.finance.quanlytccn.controller;

import com.finance.quanlytccn.domain.entity.User;
import com.finance.quanlytccn.domain.entity.Wallet;
import com.finance.quanlytccn.domain.enums.WalletType;
import com.finance.quanlytccn.dto.request.LoginRequest;
import com.finance.quanlytccn.dto.request.RegisterRequest;
import com.finance.quanlytccn.dto.response.AuthResponse;
import com.finance.quanlytccn.repository.UserRepository;
import com.finance.quanlytccn.repository.WalletRepository;
import com.finance.quanlytccn.security.CustomUserDetails;
import com.finance.quanlytccn.security.JwtTokenProvider;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;

    @PostMapping("/login")
    public ResponseEntity<?> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {
        
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getEmail(),
                        loginRequest.getPassword()
                )
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        String jwt = tokenProvider.generateToken(userDetails);

        User user = userDetails.getUser();
        
        return ResponseEntity.ok(new AuthResponse(jwt, user.getId(), user.getEmail(), user.getFullName()));
    }

    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@Valid @RequestBody RegisterRequest registerRequest) {
        
        if (userRepository.existsByEmail(registerRequest.getEmail())) {
            return new ResponseEntity<>("Email is already taken!", HttpStatus.BAD_REQUEST);
        }

        // Creating user's account
        User user = new User();
        user.setEmail(registerRequest.getEmail());
        user.setFullName(registerRequest.getFullName());
        user.setPasswordHash(passwordEncoder.encode(registerRequest.getPassword()));

        User result = userRepository.save(user);

        // Auto create default wallet for new user
        Wallet defaultWallet = new Wallet();
        defaultWallet.setUser(result);
        defaultWallet.setName("Tiền mặt");
        defaultWallet.setType(WalletType.CASH);
        defaultWallet.setBalance(BigDecimal.ZERO);
        defaultWallet.setCurrency("VND");
        defaultWallet.setIsActive(true);
        walletRepository.save(defaultWallet);

        return ResponseEntity.ok("User registered successfully");
    }
}
