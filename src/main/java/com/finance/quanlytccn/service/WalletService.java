package com.finance.quanlytccn.service;

import com.finance.quanlytccn.domain.entity.User;
import com.finance.quanlytccn.domain.entity.Wallet;
import com.finance.quanlytccn.dto.request.WalletRequest;
import com.finance.quanlytccn.dto.response.WalletResponse;
import com.finance.quanlytccn.repository.UserRepository;
import com.finance.quanlytccn.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;
    private final UserRepository userRepository;

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Tài khoản không tồn tại"));
    }

    public List<WalletResponse> getAllMyWallets() {
        User user = getCurrentUser();
        List<Wallet> wallets = walletRepository.findByUserId(user.getId());
        return wallets.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional
    public WalletResponse createWallet(WalletRequest request) {
        User user = getCurrentUser();
        
        Wallet wallet = new Wallet();
        wallet.setUser(user);
        wallet.setName(request.getName());
        wallet.setType(request.getType());
        wallet.setBalance(request.getBalance());
        wallet.setCurrency(request.getCurrency());
        wallet.setIsActive(true);

        Wallet savedWallet = walletRepository.save(wallet);
        return mapToResponse(savedWallet);
    }

    @Transactional
    public WalletResponse updateWallet(Long id, WalletRequest request) {
        Wallet wallet = getWalletByIdAndOwnership(id);

        wallet.setName(request.getName());
        wallet.setType(request.getType());
        // Only update balance if needed, usually balance is updated via transactions
        wallet.setBalance(request.getBalance());
        wallet.setCurrency(request.getCurrency());

        Wallet updatedWallet = walletRepository.save(wallet);
        return mapToResponse(updatedWallet);
    }

    @Transactional
    public void deleteWallet(Long id) {
        Wallet wallet = getWalletByIdAndOwnership(id);
        walletRepository.delete(wallet);
    }

    private Wallet getWalletByIdAndOwnership(Long walletId) {
        User user = getCurrentUser();
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy ví"));
        
        if (!wallet.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Bạn không có quyền thao tác trên ví này");
        }
        return wallet;
    }

    private WalletResponse mapToResponse(Wallet wallet) {
        return WalletResponse.builder()
                .id(wallet.getId())
                .name(wallet.getName())
                .type(wallet.getType())
                .balance(wallet.getBalance())
                .currency(wallet.getCurrency())
                .isActive(wallet.getIsActive())
                .updatedAt(wallet.getUpdatedAt())
                .build();
    }
}
