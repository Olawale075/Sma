package sms.com.sms.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import sms.com.sms.enums.TokenPurchaseStatus;
import sms.com.sms.enums.TokenType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "token_purchases")
public class TokenPurchase {

    @Id
    @Column(nullable = false, updatable = false)
    private String transactionReference;

    @Column(nullable = false)
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TokenType tokenType;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal tokenQuantity;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(precision = 19, scale = 2)
    private BigDecimal subtotal;

    @Column(precision = 5, scale = 2)
    private BigDecimal vatRate;

    @Column(precision = 19, scale = 2)
    private BigDecimal vatAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TokenPurchaseStatus status = TokenPurchaseStatus.PENDING;

    @Column(columnDefinition = "text")
    private String tgiInitiationResponse;

    @Column(length = 160)
    private String tgiAccessCode;

    @Column(length = 2048)
    private String tgiPaymentUrl;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected TokenPurchase() {
    }

    public TokenPurchase(String transactionReference, String phoneNumber, TokenType tokenType,
                         BigDecimal tokenQuantity, BigDecimal amount) {
        this(transactionReference, phoneNumber, tokenType, tokenQuantity,
                amount, BigDecimal.ZERO, BigDecimal.ZERO, amount);
    }

    public TokenPurchase(String transactionReference, String phoneNumber, TokenType tokenType,
                         BigDecimal tokenQuantity, BigDecimal subtotal, BigDecimal vatRate,
                         BigDecimal vatAmount, BigDecimal amount) {
        this.transactionReference = transactionReference;
        this.phoneNumber = phoneNumber;
        this.tokenType = tokenType;
        this.tokenQuantity = tokenQuantity;
        this.subtotal = subtotal;
        this.vatRate = vatRate;
        this.vatAmount = vatAmount;
        this.amount = amount;
        this.status = TokenPurchaseStatus.PENDING;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public TokenType getTokenType() {
        return tokenType;
    }

    public BigDecimal getTokenQuantity() {
        return tokenQuantity;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getSubtotal() {
        return subtotal == null ? amount : subtotal;
    }

    public BigDecimal getVatRate() {
        return vatRate == null ? BigDecimal.ZERO : vatRate;
    }

    public BigDecimal getVatAmount() {
        return vatAmount == null ? BigDecimal.ZERO : vatAmount;
    }

    public TokenPurchaseStatus getStatus() {
        return status;
    }

    public void setStatus(TokenPurchaseStatus status) {
        this.status = status;
    }

    public String getTgiInitiationResponse() {
        return tgiInitiationResponse;
    }

    public void setTgiInitiationResponse(String response) {
        this.tgiInitiationResponse = response;
    }

    public String getTgiAccessCode() {
        return tgiAccessCode;
    }

    public void setTgiAccessCode(String tgiAccessCode) {
        this.tgiAccessCode = tgiAccessCode;
    }

    public String getTgiPaymentUrl() {
        return tgiPaymentUrl;
    }

    public void setTgiPaymentUrl(String tgiPaymentUrl) {
        this.tgiPaymentUrl = tgiPaymentUrl;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
