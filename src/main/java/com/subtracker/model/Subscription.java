package com.subtracker.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Core domain entity representing a recurring subscription or expense.
 */
public class Subscription {
    private Long id;
    private String name;
    private BigDecimal amount;
    private String currencyCode = "USD";
    private BillingCycle billingCycle = BillingCycle.MONTHLY;
    private Integer customIntervalDays;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDate trialEndDate;
    private LocalDate nextRenewalDate;
    private Category category = Category.OTHER;
    private PaymentMethod paymentMethod = PaymentMethod.CREDIT_CARD;
    private SubscriptionStatus status = SubscriptionStatus.ACTIVE;
    private boolean autoRenew = true;
    private int alertLeadDays = 7;
    private String notes = "";

    public Subscription() {
    }

    public Subscription(
            Long id,
            String name,
            BigDecimal amount,
            String currencyCode,
            BillingCycle billingCycle,
            Integer customIntervalDays,
            LocalDate startDate,
            LocalDate endDate,
            LocalDate trialEndDate,
            LocalDate nextRenewalDate,
            Category category,
            PaymentMethod paymentMethod,
            SubscriptionStatus status,
            boolean autoRenew,
            int alertLeadDays,
            String notes) {
        this.id = id;
        this.name = name;
        this.amount = amount;
        this.currencyCode = currencyCode != null ? currencyCode : "USD";
        this.billingCycle = billingCycle != null ? billingCycle : BillingCycle.MONTHLY;
        this.customIntervalDays = customIntervalDays;
        this.startDate = startDate;
        this.endDate = endDate;
        this.trialEndDate = trialEndDate;
        this.nextRenewalDate = nextRenewalDate;
        this.category = category != null ? category : Category.OTHER;
        this.paymentMethod = paymentMethod != null ? paymentMethod : PaymentMethod.OTHER;
        this.status = status != null ? status : SubscriptionStatus.ACTIVE;
        this.autoRenew = autoRenew;
        this.alertLeadDays = alertLeadDays;
        this.notes = notes != null ? notes : "";
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = currencyCode != null && !currencyCode.isBlank()
                ? currencyCode.trim().toUpperCase()
                : "USD";
    }

    public BillingCycle getBillingCycle() {
        return billingCycle;
    }

    public void setBillingCycle(BillingCycle billingCycle) {
        this.billingCycle = billingCycle;
    }

    public Integer getCustomIntervalDays() {
        return customIntervalDays;
    }

    public void setCustomIntervalDays(Integer customIntervalDays) {
        this.customIntervalDays = customIntervalDays;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public LocalDate getTrialEndDate() {
        return trialEndDate;
    }

    public void setTrialEndDate(LocalDate trialEndDate) {
        this.trialEndDate = trialEndDate;
    }

    public LocalDate getNextRenewalDate() {
        return nextRenewalDate;
    }

    public void setNextRenewalDate(LocalDate nextRenewalDate) {
        this.nextRenewalDate = nextRenewalDate;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public SubscriptionStatus getStatus() {
        return status;
    }

    public void setStatus(SubscriptionStatus status) {
        this.status = status;
    }

    public boolean isAutoRenew() {
        return autoRenew;
    }

    public void setAutoRenew(boolean autoRenew) {
        this.autoRenew = autoRenew;
    }

    public int getAlertLeadDays() {
        return alertLeadDays;
    }

    public void setAlertLeadDays(int alertLeadDays) {
        this.alertLeadDays = alertLeadDays;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes != null ? notes : "";
    }

    public Subscription copy() {
        return new Subscription(
                id, name, amount, currencyCode, billingCycle, customIntervalDays,
                startDate, endDate, trialEndDate, nextRenewalDate,
                category, paymentMethod, status, autoRenew, alertLeadDays, notes
        );
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Subscription that)) return false;
        return Objects.equals(id, that.id) && Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name);
    }
}
