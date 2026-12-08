package com.example.faceatm.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.*;
import org.springframework.mail.MailException;

import com.example.faceatm.service.PinResetService;

import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/pin")
public class PinResetController {

    private final PinResetService pinResetService;

    public PinResetController(
            PinResetService pinResetService) {

        this.pinResetService = pinResetService;
    }

    // SEND OTP

    @PostMapping("/send-otp")
    public Map<String, Object> sendOtp(

            @RequestParam String name,

            @RequestParam String accountNumber,

            @RequestParam String bank,

            @RequestParam String newPin,

            @RequestParam String confirmPin,

            HttpSession session) {

        try {

            pinResetService.sendOtp(
                    name,
                    accountNumber,
                    bank,
                    newPin,
                    confirmPin,
                    session);

            return Map.of(

                    "success", true,

                    "message",
                    "OTP sent to your registered email"
            );

        } catch (IllegalArgumentException e) {

            return Map.of(

                    "success", false,

                    "message", e.getMessage()
            );

        } catch (MailException e) {

            return Map.of(

                    "success", false,

                    "message",
                    "Unable to send OTP. Please try again"
            );

        } catch (Exception e) {

            return Map.of(

                    "success", false,

                    "message",
                    "Unable to process PIN reset"
            );
        }
    }

    // VERIFY OTP AND SET PIN

    @PostMapping("/verify-otp")
    public Map<String, Object> verifyOtp(

            @RequestParam String otp,

            HttpSession session) {

        try {

            pinResetService.verifyOtp(
                    otp, session);

            session.invalidate();

            return Map.of(

                    "success", true,

                    "message",
                    "ATM PIN set successfully"
            );

        } catch (IllegalArgumentException e) {

            return Map.of(

                    "success", false,

                    "message", e.getMessage()
            );

        } catch (Exception e) {

            return Map.of(

                    "success", false,

                    "message",
                    "Unable to update ATM PIN"
            );
        }
    }
}