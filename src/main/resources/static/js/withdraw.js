
// ==========================================
// LOAD WITHDRAWAL PAGE
// ==========================================

async function loadWithdrawal() {

    if (!sessionStorage.getItem("mobile")) {

        window.location.replace("/index.html");

        return;
    }

    try {

        const response = await fetch(
            "/api/withdrawal/status",
            {
                credentials: "same-origin",
                cache: "no-store"
            }
        );

        const data = await response.json();

        if (!response.ok || data.success !== true) {

            window.location.replace("/atm.html");

            return;
        }

        document.getElementById("bankName")
            .textContent = data.bank;

        document.getElementById("withdrawCard")
            .hidden = false;

    } catch (error) {

        window.location.replace("/atm.html");
    }
}

// ==========================================
// SELECT QUICK AMOUNT
// ==========================================

function selectAmount(amount) {

    document.getElementById("amount").value = amount;
}

// ==========================================
// DISPLAY WITHDRAWAL RESULT
// ==========================================

function showWithdrawalResult(message, success) {

    const result = document.getElementById("result");

    result.textContent = message;

    result.className = success ? "success" : "error";
}

// ==========================================
// WITHDRAW CASH
// ==========================================

async function submitWithdrawal(event) {

    event.preventDefault();

    const input = document.getElementById("amount");

    const amount = input.value.trim();

    const button =
        document.getElementById("withdrawButton");

    const backButton =
        document.getElementById("backButton");

    if (button.disabled) {
        return;
    }

    // Validate withdrawal amount

    if (!/^\d+(\.\d{1,2})?$/.test(amount) ||
        !Number.isFinite(Number(amount)) ||
        Number(amount) < 100) {

        showWithdrawalResult(
            "Minimum withdrawal amount is ₹100",
            false
        );

        return;
    }

    // Prevent duplicate withdrawals

    button.disabled = true;

    backButton.disabled = true;

    button.textContent = "Processing...";

    input.disabled = true;

    document.querySelectorAll("[data-amount]")
        .forEach(btn => btn.disabled = true);

    showWithdrawalResult("", false);

    try {

        const response = await fetch(
            "/api/withdrawal/complete",
            {

                method: "POST",

                credentials: "same-origin",

                headers: {

                    "Content-Type":
                        "application/x-www-form-urlencoded"
                },

                body: new URLSearchParams({

                    amount: amount
                })
            }
        );

        const data = await response.json();

        if (!response.ok || data.success !== true) {

            throw new Error(
                data.message || "Withdrawal failed"
            );
        }

        // Format amount in Indian currency

        const formattedAmount =
            Number(amount).toLocaleString("en-IN", {

                style: "currency",

                currency: "INR",

                minimumFractionDigits: 2,

                maximumFractionDigits: 2
            });

        // Display success message

        showWithdrawalResult(

            "Withdrawal Successful!\n\n" +

            "Amount Withdrawn: " + formattedAmount +

            "\n\nThank you for using Cardless ATM",

            true
        );

        input.value = "";

        button.textContent = "Withdrawal Completed";

    } catch (error) {

        showWithdrawalResult(

            error.message +

            "\n\nReturn to the dashboard and check " +

            "transaction history before retrying.",

            false
        );

        button.textContent = "Withdrawal Not Confirmed";

    } finally {

        backButton.disabled = false;
    }
}

// ==========================================
// BACK TO ATM DASHBOARD
// ==========================================

async function goBack() {

    const backButton =
        document.getElementById("backButton");

    if (backButton.disabled) {
        return;
    }

    backButton.disabled = true;

    try {

        await fetch("/api/withdrawal/cancel", {

            method: "POST",

            credentials: "same-origin"
        });

    } finally {

        window.location.replace("/atm.html");
    }
}

// ==========================================
// INITIALIZE WITHDRAWAL PAGE
// ==========================================

document.addEventListener("DOMContentLoaded", () => {

    loadWithdrawal();

    // Quick amount buttons

    document.querySelectorAll("[data-amount]")
        .forEach(button => {

            button.addEventListener("click", () => {

                selectAmount(button.dataset.amount);
            });
        });

    // Withdraw button

    document.getElementById("withdrawForm")
        .addEventListener("submit", submitWithdrawal);

    // Back button

    document.getElementById("backButton")
        .addEventListener("click", goBack);
});

// ==========================================
// CLEAR PAGE WHEN LEAVING
// ==========================================

window.addEventListener("pagehide", () => {

    document.getElementById("withdrawCard")
        .hidden = true;
});

// ==========================================
// PREVENT REUSING OLD WITHDRAWAL PAGE
// ==========================================

window.addEventListener("pageshow", event => {

    if (event.persisted) {

        window.location.replace("/atm.html");
    }
});
