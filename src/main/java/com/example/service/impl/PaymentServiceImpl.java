package com.example.service.impl;

import com.example.model.Listing;
import com.example.model.Payment;
import com.example.model.Transaction;
import com.example.model.User;
import com.example.repository.PaymentRepository;
import com.example.repository.TransactionRepository;
import com.example.repository.ListingRepository; 
import com.example.service.IPaymentService;
import com.example.service.IWalletService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class PaymentServiceImpl implements IPaymentService {

    private final PaymentRepository paymentRepository;
    private final TransactionRepository transactionRepository;
    private final IWalletService walletService;    
    private final ListingRepository listingRepository; 

    private static final BigDecimal PLATFORM_FEE_RATE = BigDecimal.valueOf(0.05);

    private BigDecimal calcFee(BigDecimal amount) {
        if (amount == null) return BigDecimal.ZERO;
        return amount.multiply(PLATFORM_FEE_RATE);
    }

    @Override
    public Long createPaymentRecord(Long transactionId,
                                    BigDecimal totalAmount,
                                    String paymentMethod) {

        Transaction tx = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found: " + transactionId));

        User buyer   = tx.getBuyer();
        Listing listing = tx.getListing();

        Payment payment = Payment.builder()
                .user(buyer)
                .listing(listing)
                .amount(totalAmount)
                .paymentMethod(paymentMethod)
                .status("PENDING")         
                .commissionFee(calcFee(totalAmount))
                .build();

        payment = paymentRepository.save(payment);

        tx.setPayment(payment);
        tx.setStatus("PENDING");
        transactionRepository.save(tx);

        return payment.getPaymentID();
    }

@Override
public void processMomoSuccess(String orderId, Map<String, Object> momoResponse) {
    Long paymentId = Long.parseLong(orderId);

    Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new RuntimeException("Payment not found: " + paymentId));

    if ("SUCCESS".equalsIgnoreCase(payment.getStatus())) {
        return;
    }

    payment.setStatus("SUCCESS");
    payment.setPaymentDate(LocalDateTime.now());
    paymentRepository.save(payment);

    Transaction tx = transactionRepository
            .findByPayment_PaymentID(paymentId)
            .orElse(null);

    if (tx != null) {
        tx.setStatus("SUCCESS");
        transactionRepository.save(tx);

        User seller = tx.getSeller();  
        if (seller != null) {
            BigDecimal amount = payment.getAmount() != null
                    ? payment.getAmount()
                    : BigDecimal.ZERO;
            BigDecimal fee = payment.getCommissionFee() != null
                    ? payment.getCommissionFee()
                    : BigDecimal.ZERO;

            BigDecimal sellerNet = amount.subtract(fee);

            if (sellerNet.compareTo(BigDecimal.ZERO) > 0) {
                walletService.deposit(seller.getUserID(), sellerNet);
            }
        }

        if (tx.getListing() != null) {
            tx.getListing().setStatus("SOLD");
            listingRepository.save(tx.getListing());
        }
    }
}


    @Override
    public void processMomoFailure(String orderId, Map<String, Object> momoResponse) {
        Long paymentId = Long.parseLong(orderId);

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("Payment not found: " + paymentId));

        payment.setStatus("FAILED");
        payment.setPaymentDate(LocalDateTime.now());
        paymentRepository.save(payment);

        Transaction tx = transactionRepository.findByPayment_PaymentID(paymentId).orElse(null);
        if (tx != null) {
            tx.setStatus("FAILED");
            transactionRepository.save(tx);
        }
    }

    // ====== CRUD / history ======
    @Override
    @Transactional(readOnly = true)
    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Payment> getPaymentById(Long id) {
        return paymentRepository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Payment> getPaymentsByUser(Long userId) {
        return paymentRepository.findByUser_UserID(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Payment> getPaymentsByListing(Long listingId) {
        return paymentRepository.findByListing_ListingID(listingId);
    }

    @Override
    public Payment createPayment(Payment payment) {
        return paymentRepository.save(payment);
    }

    @Override
    public void deletePayment(Long id) {
        paymentRepository.deleteById(id);
    }
}
