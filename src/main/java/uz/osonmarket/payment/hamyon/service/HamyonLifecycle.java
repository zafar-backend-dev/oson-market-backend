package uz.osonmarket.payment.hamyon.service;

import uz.osonmarket.payment.hamyon.model.HamyonPaymentState;

public final class HamyonLifecycle {

    private HamyonLifecycle() {}

    public static boolean canTransition(
            HamyonPaymentState from,
            HamyonPaymentState to) {

        if (from == null || to == null) {
            return false;
        }

        if (from == to) {
            return true;
        }

        return switch (from) {
            case WAITING ->
                    to == HamyonPaymentState.RESERVED
                    || to == HamyonPaymentState.LEFT
                    || to == HamyonPaymentState.FAILED;

            case RESERVED ->
                    to == HamyonPaymentState.CREATING
                    || to == HamyonPaymentState.LEFT
                    || to == HamyonPaymentState.EXPIRED;

            case CREATING ->
                    to == HamyonPaymentState.PENDING
                    || to == HamyonPaymentState.UNKNOWN
                    || to == HamyonPaymentState.REVIEW;

            case PENDING ->
                    to == HamyonPaymentState.PAID
                    || to == HamyonPaymentState.CANCELLED
                    || to == HamyonPaymentState.EXPIRED
                    || to == HamyonPaymentState.REVIEW;

            case EXPIRED, UNKNOWN ->
                    to == HamyonPaymentState.PENDING
                    || to == HamyonPaymentState.PAID
                    || to == HamyonPaymentState.CANCELLED
                    || to == HamyonPaymentState.REVIEW;

            case PAID ->
                    to == HamyonPaymentState.CONFIRMED
                    || to == HamyonPaymentState.REVIEW;

            case REVIEW ->
                    to == HamyonPaymentState.PAID
                    || to == HamyonPaymentState.CANCELLED;

            case CANCELLED ->
                    to == HamyonPaymentState.REVIEW;

            case CONFIRMED, FAILED, LEFT -> false;
        };
    }

    public static void requireTransition(
            HamyonPaymentState from,
            HamyonPaymentState to) {

        if (!canTransition(from, to)) {
            throw new IllegalStateException(
                    "Invalid Hamyon transition: "
                            + from + " -> " + to);
        }
    }

    public static boolean terminal(
            HamyonPaymentState state) {

        return state == HamyonPaymentState.CONFIRMED
                || state == HamyonPaymentState.CANCELLED
                || state == HamyonPaymentState.FAILED
                || state == HamyonPaymentState.LEFT;
    }

    public static boolean canDisplayInstructions(
            HamyonPaymentState state) {

        return state == HamyonPaymentState.PENDING;
    }

    public static boolean canLeaveQueue(
            HamyonPaymentState state) {

        return state == HamyonPaymentState.WAITING
                || state == HamyonPaymentState.RESERVED;
    }
}