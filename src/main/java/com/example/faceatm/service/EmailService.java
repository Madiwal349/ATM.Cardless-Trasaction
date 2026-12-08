package com.example.faceatm.service;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class EmailService {

    private static final Logger logger =
            LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    @Value("${notification.email.enabled:true}")
    private boolean emailEnabled;

    public EmailService(JavaMailSender mailSender) {

        this.mailSender = mailSender;
    }

    // ==========================================
    // WITHDRAWAL EMAIL
    // ==========================================

    public void sendWithdrawalEmail(
            String email,
            String name,
            String bankName,
            String accountNumber,
            BigDecimal amount,
            BigDecimal balance) {

        if (!emailEnabled) {
            return;
        }

        if (email == null || email.isBlank()) {

            logger.warn("Customer email is missing");

            return;
        }

        try {

            String dateTime = ZonedDateTime.now(
                    ZoneId.of("Asia/Kolkata"))
                    .format(DateTimeFormatter.ofPattern(
                            "dd-MM-yyyy hh:mm:ss a"));

            String maskedAccount = "XXXX";

            if (accountNumber != null &&
                    accountNumber.length() >= 4) {

                maskedAccount = "XXXXXX"
                        + accountNumber.substring(
                                accountNumber.length() - 4);
            }

            String subject =
                    "ATM Transaction Alert - Withdrawal Successful";

            String message =

                    "Dear " + name + ",\n\n"

                    + "Your cash withdrawal has been "
                    + "completed successfully.\n\n"

                    + "================================\n"

                    + "TRANSACTION DETAILS\n"

                    + "================================\n\n"

                    + "Bank Name: " + bankName + "\n"

                    + "Account Number: " + maskedAccount + "\n"

                    + "Amount Debited: INR "
                    + amount.toPlainString() + "\n"

                    + "Available Balance: INR "
                    + balance.toPlainString() + "\n"

                    + "Date and Time: " + dateTime + " IST\n"

                    + "Transaction Type: WITHDRAWAL\n"

                    + "Status: SUCCESSFUL\n\n"

                    + "================================\n\n"

                    + "If you did not authorize this transaction, "
                    + "please contact your bank immediately.\n\n"

                    + "Thank you for using our ATM services.\n\n"

                    + "Regards,\n"

                    + "ATM Cardless Transaction System";

            SimpleMailMessage mail =
                    new SimpleMailMessage();

            mail.setFrom(senderEmail);

            mail.setTo(email);

            mail.setSubject(subject);

            mail.setText(message);

            mailSender.send(mail);

            logger.info(
                    "WITHDRAWAL EMAIL SENT SUCCESSFULLY");

        } catch (Exception e) {

            logger.error(
                    "WITHDRAWAL EMAIL FAILED", e);
        }
    }
}
