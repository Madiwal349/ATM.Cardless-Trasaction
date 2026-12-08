package com.example.faceatm.service;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.faceatm.model.Account;
import com.example.faceatm.repository.AccountRepository;

import jakarta.servlet.http.HttpSession;

@Service
public class PinResetService {

    private final AccountRepository accounts;
    private final JavaMailSender mailSender;

    private final SecureRandom random = new SecureRandom();

    private static final String RESET_KEY = "ATM_PIN_RESET";

    @Value("${spring.mail.username}")
    private String senderEmail;

    public PinResetService(
            AccountRepository accounts,
            JavaMailSender mailSender) {

        this.accounts = accounts;
        this.mailSender = mailSender;
    }

    private static class ResetData {

        Long accountId;
        String mobile;
        String email;
        String newPin;
        String otp;
        long expiresAt;
        int attempts;
    }

    private String getMobile(HttpSession session) {

        String mobile = (String) session.getAttribute(
                "authenticatedMobile");

        if (mobile == null) {

            throw new IllegalArgumentException(
                    "Please complete face authentication first");
        }

        return mobile;
    }

    // SEND OTP TO REGISTERED EMAIL

    @Transactional(readOnly = true)
    public void sendOtp(
            String name,
            String accountNumber,
            String bank,
            String newPin,
            String confirmPin,
            HttpSession session) {

        synchronized (session) {

            String mobile = getMobile(session);

            if (name == null || name.isBlank()
                    || accountNumber == null
                    || accountNumber.isBlank()
                    || bank == null || bank.isBlank()) {

                throw new IllegalArgumentException(
                        "Please enter all account details");
            }

            if (newPin == null
                    || !newPin.matches("[0-9]{4}")) {

                throw new IllegalArgumentException(
                        "PIN must contain exactly 4 digits");
            }

            if (!newPin.equals(confirmPin)) {

                throw new IllegalArgumentException(
                        "New PIN and Confirm PIN do not match");
            }

            Account account = accounts
                    .findByUserPhoneAndBankName(mobile, bank)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Bank account not found"));

            if (!account.getAccountNumber()
                    .equals(accountNumber.trim())
                    || !account.getUser().getName()
                    .trim().equalsIgnoreCase(name.trim())) {

                throw new IllegalArgumentException(
                        "Account holder details do not match");
            }

            String email = account.getUser().getEmail();

            if (email == null || email.isBlank()) {

                throw new IllegalArgumentException(
                        "Registered email not available");
            }

            long now = System.currentTimeMillis();

            Long lastSent = (Long) session.getAttribute(
                    "PIN_OTP_LAST_SENT");

            if (lastSent != null
                    && now - lastSent < 60000) {

                throw new IllegalArgumentException(
                        "Please wait 60 seconds before requesting another OTP");
            }

            String otp = String.format(
                    Locale.ROOT,
                    "%06d",
                    random.nextInt(1000000));

            ResetData data = new ResetData();

            data.accountId = account.getId();
            data.mobile = mobile;
            data.email = email;
            data.newPin = newPin;
            data.otp = otp;
            data.expiresAt = now + 300000;
            data.attempts = 0;

            session.removeAttribute(RESET_KEY);

            session.setAttribute(
                    "PIN_OTP_LAST_SENT", now);

            SimpleMailMessage mail =
                    new SimpleMailMessage();

            mail.setFrom(senderEmail);

            mail.setTo(email);

            mail.setSubject(
                    "SecureBank - ATM PIN Reset OTP");

            mail.setText(

                    "Dear " + account.getUser().getName()
                    + ",\n\n"

                    + "You have requested to reset your ATM PIN.\n\n"

                    + "Your verification OTP is: "
                    + otp + "\n\n"

                    + "This OTP is valid for 5 minutes.\n"

                    + "Do not share this OTP with anyone.\n\n"

                    + "If you did not request a PIN reset, "
                    + "please ignore this email.\n\n"

                    + "Regards,\n"

                    + "SecureBank ATM System"
            );

            mailSender.send(mail);

            session.setAttribute(RESET_KEY, data);
        }
    }

    // VERIFY OTP AND UPDATE PIN

    @Transactional
    public void verifyOtp(
            String otp,
            HttpSession session) {

        synchronized (session) {

            String mobile = getMobile(session);

            ResetData data = (ResetData)
                    session.getAttribute(RESET_KEY);

            if (data == null) {

                throw new IllegalArgumentException(
                        "Please request a new OTP");
            }

            if (!Objects.equals(data.mobile, mobile)) {

                session.removeAttribute(RESET_KEY);

                throw new IllegalArgumentException(
                        "Invalid reset session");
            }

            if (System.currentTimeMillis()
                    >= data.expiresAt) {

                session.removeAttribute(RESET_KEY);

                throw new IllegalArgumentException(
                        "OTP expired. Request a new OTP");
            }

            if (data.attempts >= 5) {

                session.removeAttribute(RESET_KEY);

                throw new IllegalArgumentException(
                        "Maximum OTP attempts exceeded");
            }

            if (!data.otp.equals(otp)) {

                data.attempts++;

                if (data.attempts >= 5) {

                    session.removeAttribute(RESET_KEY);
                }

                throw new IllegalArgumentException(
                        "Incorrect OTP");
            }

            Account account = accounts
                    .findById(data.accountId)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Account not found"));

            if (!mobile.equals(
                    account.getUser().getPhone())
                    || !Objects.equals(
                            data.email,
                            account.getUser().getEmail())) {

                session.removeAttribute(RESET_KEY);

                throw new IllegalArgumentException(
                        "Account verification failed");
            }

            // REMOVE OTP AFTER VERIFICATION

            session.removeAttribute(RESET_KEY);

            // UPDATE ATM PIN

            account.setPin(data.newPin);

            accounts.saveAndFlush(account);
        }
    }
}