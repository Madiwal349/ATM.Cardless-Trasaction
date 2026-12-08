
package com.example.faceatm.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.example.faceatm.model.User;
import com.example.faceatm.repository.UserRepository;
import com.example.faceatm.repository.AccountRepository;
import com.example.faceatm.service.FaceRecognitionService;
import com.example.faceatm.service.TransactionService;

import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api")
public class AtmController {

    private final UserRepository users;
    private final AccountRepository accounts;
    private final FaceRecognitionService face;
    private final TransactionService transactions;

    public AtmController(
            UserRepository users,
            AccountRepository accounts,
            FaceRecognitionService face,
            TransactionService transactions) {

        this.users = users;
        this.accounts = accounts;
        this.face = face;
        this.transactions = transactions;
    }

    // =========================================
    // FACE AUTHENTICATION
    // =========================================

    @PostMapping("/authenticate")
    public Map<String, Object> authenticate(
            @RequestParam String mobile,
            @RequestParam MultipartFile image,
            HttpSession session,
            HttpServletRequest request) {

        session.removeAttribute("authenticatedMobile");

        // CLEAR PREVIOUS PIN RESET SESSION

        session.removeAttribute("ATM_PIN_RESET");

        try {

            mobile = mobile.trim();

            if (!mobile.matches("[6-9][0-9]{9}")) {

                return Map.of(
                        "success", false,
                        "message", "Invalid mobile number");
            }

            if (image.isEmpty()) {

                return Map.of(
                        "success", false,
                        "message", "Please capture your face");
            }

            User user = users.findByPhone(mobile)
                    .orElse(null);

            if (user == null) {

                return Map.of(
                        "success", false,
                        "message", "Mobile number not registered");
            }

            System.out.println(
                    "Expected User ID: " + user.getId());

            // VERIFY REGISTERED FACE

            boolean matched = face.authenticate(
                    image.getBytes(),
                    user.getId());

            System.out.println(
                    "Face matched: " + matched);

            if (!matched) {

                return Map.of(
                        "success", false,
                        "message", "Face authentication failed");
            }

            // GET REGISTERED BANK ACCOUNTS

            List<Map<String, Object>> bankAccounts =
                    getAccountList(mobile);

            // CREATE AUTHENTICATED SESSION

            request.changeSessionId();

            session.setAttribute(
                    "authenticatedMobile", mobile);

            String customerName = user.getName();

            if (customerName == null) {

                customerName = "Customer";
            }

            System.out.println("LOGIN SUCCESSFUL");

            return Map.of(

                    "success", true,

                    "message",
                    "Face authentication successful",

                    "name", customerName,

                    "mobile", mobile,

                    "accounts", bankAccounts
            );

        } catch (Exception e) {

            session.removeAttribute("authenticatedMobile");

            session.removeAttribute("ATM_PIN_RESET");

            System.err.println("AUTHENTICATION ERROR:");

            e.printStackTrace();

            return Map.of(

                    "success", false,

                    "message",
                    "Login processing failed. Check Eclipse Console."
            );
        }
    }

    // =========================================
    // USER REGISTRATION
    // =========================================

    @PostMapping("/enroll")
    public Map<String, Object> enroll(
            @RequestParam String name,
            @RequestParam String mobile,
            @RequestParam String email,
            @RequestParam MultipartFile image) {

        try {

            name = name.trim();
            mobile = mobile.trim();
            email = email.trim();

            if (name.isEmpty()) {

                return Map.of(
                        "success", false,
                        "message", "Enter your name");
            }

            if (!mobile.matches("[6-9][0-9]{9}")) {

                return Map.of(
                        "success", false,
                        "message", "Invalid mobile number");
            }

            if (!email.matches(
                    "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

                return Map.of(
                        "success", false,
                        "message", "Invalid email address");
            }

            if (users.findByPhone(mobile).isPresent()) {

                return Map.of(
                        "success", false,
                        "message",
                        "Mobile number already registered");
            }

            if (image.isEmpty()) {

                return Map.of(
                        "success", false,
                        "message", "Please capture your face");
            }

            if (!face.isFacePresent(image.getBytes())) {

                return Map.of(
                        "success", false,
                        "message", "No clear face detected");
            }

            User user = new User();

            user.setName(name);
            user.setPhone(mobile);
            user.setEmail(email);

            user = users.save(user);

            face.trainUser(
                    user.getId(),
                    image.getBytes());

            return Map.of(
                    "success", true,
                    "message", "Registration successful");

        } catch (Exception e) {

            System.err.println("REGISTRATION ERROR:");

            e.printStackTrace();

            return Map.of(
                    "success", false,
                    "message", "Registration failed");
        }
    }

    // =========================================
    // SESSION VERIFICATION
    // =========================================

    private void checkSession(
            String mobile,
            HttpSession session) {

        String authenticatedMobile =
                (String) session.getAttribute(
                        "authenticatedMobile");

        if (authenticatedMobile == null ||
                !authenticatedMobile.equals(mobile)) {

            throw new IllegalArgumentException(
                    "Session expired. Please login again");
        }
    }

    // =========================================
    // GET BANK ACCOUNT LIST
    // =========================================

    private List<Map<String, Object>> getAccountList(
            String mobile) {

        return accounts.findByUserPhone(mobile)
                .stream()
                .map(account -> Map.<String, Object>of(

                        "bankName",

                        account.getBankName() == null
                                ? ""
                                : account.getBankName(),

                        "accountNumber",

                        account.getAccountNumber() == null
                                ? ""
                                : account.getAccountNumber()

                ))
                .toList();
    }

    // =========================================
    // DISPLAY REGISTERED BANK ACCOUNTS
    // =========================================

    @GetMapping("/accounts")
    public List<Map<String, Object>> getAccounts(
            @RequestParam String mobile,
            HttpSession session) {

        checkSession(mobile, session);

        return getAccountList(mobile);
    }

    // =========================================
    // BALANCE ENQUIRY WITH ATM PIN
    // =========================================

    @PostMapping("/balance")
    public Map<String, Object> balance(
            @RequestParam String mobile,
            @RequestParam String bank,
            @RequestParam String pin,
            HttpSession session) {

        checkSession(mobile, session);

        if (!pin.matches("[0-9]{4}")) {

            return Map.of(
                    "success", false,
                    "message", "Enter a valid 4-digit ATM PIN");
        }

        BigDecimal amount = transactions.balance(
                mobile,
                bank,
                pin);

        return Map.of(

                "success", true,

                "message", "PIN verification successful",

                "balance", amount
        );
    }

    // =========================================
    // CASH WITHDRAWAL
    // =========================================

    @PostMapping("/withdraw")
    public Map<String, Object> withdraw(
            @RequestParam String mobile,
            @RequestParam String bank,
            @RequestParam String pin,
            @RequestParam BigDecimal amount,
            HttpSession session) {

        checkSession(mobile, session);

        String message = transactions.withdraw(
                mobile,
                bank,
                pin,
                amount);

        return Map.of(
                "success", true,
                "message", message);
    }

    // =========================================
    // MONEY TRANSFER
    // =========================================

    @PostMapping("/transfer")
    public Map<String, Object> transfer(
            @RequestParam String senderMobile,
            @RequestParam String senderBank,
            @RequestParam String receiverMobile,
            @RequestParam String receiverBank,
            @RequestParam BigDecimal amount,
            HttpSession session) {

        checkSession(senderMobile, session);

        String message = transactions.transfer(

                senderMobile,

                senderBank,

                receiverMobile,

                receiverBank,

                amount
        );

        return Map.of(
                "success", true,
                "message", message);
    }

    // =========================================
    // TRANSACTION HISTORY
    // =========================================

    @GetMapping("/history")
    public List<Map<String, Object>> history(
            @RequestParam String mobile,
            @RequestParam String bank,
            HttpSession session) {

        checkSession(mobile, session);

        return transactions.history(mobile, bank)
                .stream()
                .map(transaction -> Map.<String, Object>of(

                        "type",
                        transaction.getType(),

                        "amount",
                        transaction.getAmount(),

                        "transactionTime",

                        transaction.getTransactionTime() == null
                                ? ""
                                : transaction.getTransactionTime()

                ))
                .toList();
    }

    // =========================================
    // LOGOUT
    // =========================================

    @PostMapping("/logout")
    public Map<String, Object> logout(
            HttpSession session) {

        session.invalidate();

        return Map.of(
                "success", true,
                "message", "Logout successful");
    }

    // =========================================
    // ERROR HANDLING
    // =========================================

    @ExceptionHandler(IllegalArgumentException.class)
    public Map<String, Object> handleError(
            IllegalArgumentException e) {

        return Map.of(

                "success", false,

                "message",
                e.getMessage() == null
                        ? "Invalid request"
                        : e.getMessage()
        );
    }
}
