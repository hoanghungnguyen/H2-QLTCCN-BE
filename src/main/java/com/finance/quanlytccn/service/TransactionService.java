package com.finance.quanlytccn.service;

import com.finance.quanlytccn.domain.entity.Category;
import com.finance.quanlytccn.domain.entity.Transaction;
import com.finance.quanlytccn.domain.entity.User;
import com.finance.quanlytccn.domain.entity.Wallet;
import com.finance.quanlytccn.domain.enums.TransactionType;
import com.finance.quanlytccn.dto.request.TransactionRequest;
import com.finance.quanlytccn.dto.response.CategoryResponse;
import com.finance.quanlytccn.dto.response.TransactionResponse;
import com.finance.quanlytccn.dto.response.WalletResponse;
import com.finance.quanlytccn.repository.CategoryRepository;
import com.finance.quanlytccn.repository.TransactionRepository;
import com.finance.quanlytccn.repository.UserRepository;
import com.finance.quanlytccn.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final WalletRepository walletRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Tài khoản không tồn tại"));
    }

    public Page<TransactionResponse> getMyTransactions(LocalDateTime startDate, LocalDateTime endDate, Pageable pageable) {
        User user = getCurrentUser();
        Page<Transaction> transactions;
        if (startDate != null && endDate != null) {
            transactions = transactionRepository.findByUserIdAndDateRange(user.getId(), startDate, endDate, pageable);
        } else {
            transactions = transactionRepository.findByUserIdOrderByTransactionDateDesc(user.getId(), pageable);
        }
        return transactions.map(this::mapToResponse);
    }

    @Transactional
    public TransactionResponse createTransaction(TransactionRequest request) {
        User user = getCurrentUser();
        
        Wallet wallet = walletRepository.findById(request.getWalletId())
                .orElseThrow(() -> new RuntimeException("Ví không tồn tại"));
                
        if (!wallet.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Bạn không có quyền thao tác với ví này");
        }

        Transaction transaction = Transaction.builder()
                .user(user)
                .wallet(wallet)
                .type(request.getType())
                .amount(request.getAmount())
                .transactionDate(request.getTransactionDate())
                .note(request.getNote())
                .imageUrl(request.getImageUrl())
                .build();

        if (request.getType() == TransactionType.INCOME || request.getType() == TransactionType.EXPENSE) {
            Category category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new RuntimeException("Danh mục không tồn tại"));
            
            // Check if user has permission to use this category (own category or system default)
            if (category.getUser() != null && !category.getUser().getId().equals(user.getId())) {
                throw new RuntimeException("Danh mục không hợp lệ");
            }
            transaction.setCategory(category);
            
            // Update wallet balance
            if (request.getType() == TransactionType.INCOME) {
                wallet.setBalance(wallet.getBalance().add(request.getAmount()));
            } else { // EXPENSE
                BigDecimal newBalance = wallet.getBalance().subtract(request.getAmount());
                if (newBalance.compareTo(BigDecimal.ZERO) < 0) {
                    throw new RuntimeException("Ví không đủ tiền! Số dư của ví không được phép âm.");
                }
                wallet.setBalance(newBalance);
            }
            walletRepository.save(wallet);
            
        } else if (request.getType() == TransactionType.TRANSFER) {
            Wallet toWallet = walletRepository.findById(request.getToWalletId())
                    .orElseThrow(() -> new RuntimeException("Ví nhận không tồn tại"));
            if (!toWallet.getUser().getId().equals(user.getId())) {
                throw new RuntimeException("Bạn không có quyền thao tác với ví đến này");
            }
            if (wallet.getId().equals(toWallet.getId())) {
                throw new RuntimeException("Không thể chuyển khoản vào chính ví đó");
            }
            
            BigDecimal newSourceBalance = wallet.getBalance().subtract(request.getAmount());
            if (newSourceBalance.compareTo(BigDecimal.ZERO) < 0) {
                throw new RuntimeException("Ví nguồn không đủ tiền để chuyển khoản!");
            }
            
            wallet.setBalance(newSourceBalance);
            toWallet.setBalance(toWallet.getBalance().add(request.getAmount()));
            
            transaction.setToWallet(toWallet);
            
            walletRepository.save(wallet);
            walletRepository.save(toWallet);
        }

        Transaction savedTransaction = transactionRepository.save(transaction);
        return mapToResponse(savedTransaction);
    }

    @Transactional
    public void deleteTransaction(Long id) {
        User user = getCurrentUser();
        Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Giao dịch không tồn tại"));
                
        if (!transaction.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Bạn không có quyền xóa giao dịch này");
        }

        // Rollback balance
        Wallet wallet = transaction.getWallet();
        if (transaction.getType() == TransactionType.INCOME) {
            BigDecimal newBalance = wallet.getBalance().subtract(transaction.getAmount());
            if (newBalance.compareTo(BigDecimal.ZERO) < 0) {
                throw new RuntimeException("Không thể xóa: Số dư ví sẽ bị âm nếu rollback khoản Thu này!");
            }
            wallet.setBalance(newBalance);
        } else if (transaction.getType() == TransactionType.EXPENSE) {
            wallet.setBalance(wallet.getBalance().add(transaction.getAmount()));
        } else if (transaction.getType() == TransactionType.TRANSFER) {
            Wallet toWallet = transaction.getToWallet();
            wallet.setBalance(wallet.getBalance().add(transaction.getAmount()));
            BigDecimal newToWBalance = toWallet.getBalance().subtract(transaction.getAmount());
            if (newToWBalance.compareTo(BigDecimal.ZERO) < 0) {
                 throw new RuntimeException("Không thể rollback: Ví nhận sẽ bị âm tiền!");
            }
            toWallet.setBalance(newToWBalance);
            walletRepository.save(toWallet);
        }
        
        walletRepository.save(wallet);
        transactionRepository.delete(transaction);
    }

    private TransactionResponse mapToResponse(Transaction t) {
        WalletResponse walletRes = WalletResponse.builder()
                .id(t.getWallet().getId())
                .name(t.getWallet().getName())
                .type(t.getWallet().getType())
                .currency(t.getWallet().getCurrency())
                .build();
                
        CategoryResponse catRes = t.getCategory() != null ? CategoryResponse.builder()
                .id(t.getCategory().getId())
                .name(t.getCategory().getName())
                .type(t.getCategory().getType())
                .icon(t.getCategory().getIcon())
                .color(t.getCategory().getColor())
                .build() : null;
                
        WalletResponse toWalletRes = t.getToWallet() != null ? WalletResponse.builder()
                .id(t.getToWallet().getId())
                .name(t.getToWallet().getName())
                .type(t.getToWallet().getType())
                .build() : null;

        return TransactionResponse.builder()
                .id(t.getId())
                .type(t.getType())
                .amount(t.getAmount())
                .note(t.getNote())
                .transactionDate(t.getTransactionDate())
                .wallet(walletRes)
                .category(catRes)
                .toWallet(toWalletRes)
                .build();
    }
}
