
let senderMobile = "";
let senderBank = "";
let transferDetails = null;
let processing = false;

// ==========================================
// LOAD TRANSFER PAGE
// ==========================================

function loadTransfer() {

    senderMobile = sessionStorage.getItem("mobile");

    senderBank = sessionStorage.getItem("transferBank");

    if (!senderMobile) {

        window.location.replace("/index.html");

        return;
    }

    if (!senderBank) {

        window.location.replace("/atm.html");

        return;
    }

    document.getElementById("senderBank")
        .textContent = senderBank;
}

// ==========================================
// FORMAT CURRENCY
// ==========================================

function formatCurrency(amount) {

    return Number(amount).toLocaleString("en-IN", {

        style: "currency",

        currency: "INR",

        minimumFractionDigits: 2,

        maximumFractionDigits: 2
    });
}

// ==========================================
// SELECT QUICK AMOUNT
// ==========================================

function selectAmount(amount) {

    document.getElementById("amount").value = amount;
}

// ==========================================
// DISPLAY RESULT
// ==========================================

function showTransferResult(message, success) {

    const result = document.getElementById("result");

    result.textContent = message;

    result.className = success ? "success" : "error";
}

// ==========================================
// VALIDATE TRANSFER DETAILS
// ==========================================

function validateTransfer(event) {

    event.preventDefault();

    if (processing) {
        return;
    }

    showTransferResult("", false);

    const receiverMobile =
        document.getElementById("receiverMobile")
            .value.trim();

    const receiverBank =
        document.getElementById("receiverBank")
            .value.trim();

    const amount =
        document.getElementById("amount")
            .value.trim();

    // Validate receiver mobile number

    if (!/^[6-9][0-9]{9}$/.test(receiverMobile)) {

        showTransferResult(
            "Enter a valid 10-digit mobile number",
            false
        );

        return;
    }

    // Validate receiver bank

    if (!receiverBank) {

        showTransferResult(
            "Enter receiver bank name",
            false
        );

        return;
    }

    // Prevent transfer to same account

    if (receiverMobile === senderMobile &&
        receiverBank.toLowerCase() ===
        senderBank.toLowerCase()) {

        showTransferResult(
            "Cannot transfer money to the same account",
            false
        );

        return;
    }

    // Validate transfer amount

    if (!/^\d+(\.\d{1,2})?$/.test(amount) ||
        !Number.isFinite(Number(amount)) ||
        Number(amount) <= 0) {

        showTransferResult(
            "Enter a valid transfer amount",
            false
        );

        return;
    }

    transferDetails = {

        senderMobile: senderMobile,

        senderBank: senderBank,

        receiverMobile: receiverMobile,

        receiverBank: receiverBank,

        amount: amount
    };

    // Display confirmation details

    document.getElementById("confirmMobile")
        .textContent = receiverMobile;

    document.getElementById("confirmBank")
        .textContent = receiverBank;

    document.getElementById("confirmAmount")
        .textContent = formatCurrency(amount);

    document.getElementById("confirmDialog")
        .showModal();
}

// ==========================================
// CANCEL TRANSFER
// ==========================================

function cancelTransfer() {

    if (processing) {
        return;
    }

    transferDetails = null;

    document.getElementById("confirmDialog")
        .close();
}

// ==========================================
// DISABLE FORM DURING TRANSFER
// ==========================================

function disableTransferForm(disabled) {

    document.querySelectorAll(
        "#transferForm input, #transferForm button"
    ).forEach(element => {

        element.disabled = disabled;
    });
}

// ==========================================
// CONFIRM AND PROCESS MONEY TRANSFER
// ==========================================

async function confirmTransfer() {

    if (!transferDetails || processing) {

        return;
    }

    processing = true;

    const details = { ...transferDetails };

    transferDetails = null;

    const transferButton =
        document.getElementById("transferButton");

    const backButton =
        document.getElementById("backButton");

    document.getElementById("confirmDialog")
        .close();

    disableTransferForm(true);

    backButton.disabled = true;

    transferButton.textContent = "Processing...";

    showTransferResult("", false);

    try {

        const response = await fetch("/api/transfer", {

            method: "POST",

            credentials: "same-origin",

            headers: {

                "Content-Type":
                    "application/x-www-form-urlencoded"
            },

            body: new URLSearchParams({

                senderMobile: details.senderMobile,

                senderBank: details.senderBank,

                receiverMobile: details.receiverMobile,

                receiverBank: details.receiverBank,

                amount: details.amount
            })
        });

        const data = await response.json();

        if (!response.ok || data.success !== true) {

            throw new Error(
                data.message || "Money transfer failed"
            );
        }

        // Display successful transaction details

        showTransferResult(

            "Money Transfer Successful!\n\n" +

            "Transferred Amount: " +

            formatCurrency(details.amount) +

            "\n\nReceiver Mobile: " +

            details.receiverMobile +

            "\nReceiver Bank: " +

            details.receiverBank +

            "\n\nThank you for using Cardless ATM",

            true
        );

        document.getElementById("transferForm")
            .reset();

        transferButton.textContent =
            "Transfer Completed";

    } catch (error) {

        showTransferResult(

            error.message +

            "\n\nCheck transaction history " +

            "before attempting another transfer.",

            false
        );

        transferButton.textContent =
            "Transfer Not Confirmed";

    } finally {

        processing = false;

        backButton.disabled = false;
    }
}

// ==========================================
// BACK TO ATM DASHBOARD
// ==========================================

function goBack() {

    if (processing) {

        return;
    }

    sessionStorage.removeItem("transferBank");

    transferDetails = null;

    window.location.replace("/atm.html");
}

// ==========================================
// INITIALIZE TRANSFER PAGE
// ==========================================

document.addEventListener("DOMContentLoaded", () => {

    loadTransfer();

    // Allow only numbers in mobile field

    document.getElementById("receiverMobile")
        .addEventListener("input", event => {

            event.target.value = event.target.value
                .replace(/[^0-9]/g, "")
                .slice(0, 10);
        });

    // Quick amount buttons

    document.querySelectorAll("[data-amount]")
        .forEach(button => {

            button.addEventListener("click", () => {

                selectAmount(button.dataset.amount);
            });
        });

    // Transfer form

    document.getElementById("transferForm")
        .addEventListener("submit", validateTransfer);

    // Confirm transfer button

    document.getElementById("confirmButton")
        .addEventListener("click", confirmTransfer);

    // Cancel transfer button

    document.getElementById("cancelButton")
        .addEventListener("click", cancelTransfer);

    // Close confirmation using Escape

    document.getElementById("confirmDialog")
        .addEventListener("cancel", () => {

            transferDetails = null;
        });

    // Back button

    document.getElementById("backButton")
        .addEventListener("click", goBack);
});

// ==========================================
// PREVENT REUSING OLD TRANSFER PAGE
// ==========================================

window.addEventListener("pageshow", event => {

    if (event.persisted) {

        window.location.replace("/atm.html");
    }
});
