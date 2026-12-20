package uz.osonmarket.payment.hamyon.model;

public enum HamyonPaymentState {
    WAITING,
    RESERVED,
    CREATING,
    PENDING,
    PAID,
    CANCELLED,
    EXPIRED,
    UNKNOWN,
    REVIEW,
    CONFIRMED,
    FAILED,
    LEFT
}