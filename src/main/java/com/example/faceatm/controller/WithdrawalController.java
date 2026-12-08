
package com.example.faceatm.controller;

import java.math.BigDecimal;
import java.util.Map;

import jakarta.servlet.http.HttpSession;

import org.springframework.web.bind.annotation.*;

import com.example.faceatm.service.TransactionService;

@RestController
@RequestMapping("/api/withdrawal")
public class WithdrawalController {

    private final TransactionService transactions;

    private static final String AUTH_KEY =
            "withdrawalAuthorization";

    private static final long EXPIRY_TIME = 120000;

    private record WithdrawalAuthorization(
            String mobile,
            String bank,
            long expiresAt) {
    }

    public WithdrawalController(
            TransactionService transactions) {

        this.transactions = transactions;
    }

    // ==========================================
    // VERIFY ATM PIN
    // ==========================================

    @PostMapping("/authorize")
    public Map<String, Object> authorize(

            @RequestParam String mobile,

            @RequestParam String bank,

            @RequestParam String pin,

            HttpSession session) {

        synchronized (session) {

            session.removeAttribute(AUTH_KEY);

            try {

                checkLogin(session, mobile);

                if (!pin.matches("[0-9]{4}")) {

                    throw new IllegalArgumentException(
                            "Invalid ATM PIN");
                }

                // Verify PIN using TransactionService

                transactions.balance(mobile, bank, pin);

                WithdrawalAuthorization authorization =
                        new WithdrawalAuthorization(
                                mobile,
                                bank,
                                System.currentTimeMillis()
                                        + EXPIRY_TIME);

                session.setAttribute(
                        AUTH_KEY, authorization);

                return Map.of(
                        "success", true,
                        "message",
                        "PIN verification successful");

            } catch (IllegalArgumentException e) {

                return failure(e.getMessage());

            } catch (Exception e) {

                e.printStackTrace();

                return failure("PIN verification failed");
            }
        }
    }

    // ==========================================
    // CHECK WITHDRAWAL AUTHORIZATION
    // ==========================================

    @GetMapping("/status")
    public Map<String, Object> status(
            HttpSession session) {

        synchronized (session) {

            try {

                WithdrawalAuthorization authorization =
                        getAuthorization(session);

                return Map.of(
                        "success", true,
                        "bank", authorization.bank());

            } catch (Exception e) {

                return failure(
                        "Withdrawal authorization expired");
            }
        }
    }

    // ==========================================
    // COMPLETE CASH WITHDRAWAL
    // ==========================================

    @PostMapping("/complete")
    public Map<String, Object> complete(

            @RequestParam BigDecimal amount,

            HttpSession session) {

        synchronized (session) {

            try {

                WithdrawalAuthorization authorization =
                        getAuthorization(session);

                // Allow only one withdrawal per PIN verification

                session.removeAttribute(AUTH_KEY);

                if (amount == null ||
                    amount.compareTo(
                        new BigDecimal("100")) < 0 ||
                    amount.scale() > 2) {

                    return failure(
                            "Invalid withdrawal amount");
                }

                String message =
                        transactions.withdrawAuthorized(

                                authorization.mobile(),

                                authorization.bank(),

                                amount
                        );

                return Map.of(
                        "success", true,
                        "message", message);

            } catch (IllegalArgumentException e) {

                return failure(e.getMessage());

            } catch (Exception e) {

                e.printStackTrace();

                return failure(
                        "Unable to complete withdrawal. "
                        + "Check transaction history.");
            }
        }
    }

    // ==========================================
    // CANCEL WITHDRAWAL
    // ==========================================

    @PostMapping("/cancel")
    public Map<String, Object> cancel(
            HttpSession session) {

        synchronized (session) {

            session.removeAttribute(AUTH_KEY);

            return Map.of(
                    "success", true,
                    "message", "Withdrawal cancelled");
        }
    }

    // ==========================================
    // CHECK USER LOGIN
    // ==========================================

    private void checkLogin(
            HttpSession session,
            String mobile) {

        Object authenticatedMobile =
                session.getAttribute(
                        "authenticatedMobile");

        if (mobile == null ||
                !mobile.equals(authenticatedMobile)) {

            throw new IllegalArgumentException(
                    "Please login again");
        }
    }

    // ==========================================
    // GET PIN AUTHORIZATION
    // ==========================================

    private WithdrawalAuthorization getAuthorization(
            HttpSession session) {

        Object value =
                session.getAttribute(AUTH_KEY);

        if (!(value instanceof
                WithdrawalAuthorization authorization)) {

            throw new IllegalArgumentException(
                    "Please verify your ATM PIN");
        }

        checkLogin(
                session,
                authorization.mobile());

        if (System.currentTimeMillis()
                >= authorization.expiresAt()) {

            session.removeAttribute(AUTH_KEY);

            throw new IllegalArgumentException(
                    "PIN authorization expired");
        }

        return authorization;
    }

    // ==========================================
    // ERROR RESPONSE
    // ==========================================

    private Map<String, Object> failure(
            String message) {

        return Map.of(
                "success", false,
                "message", message == null
                        ? "Request failed"
                        : message);
    }
}

