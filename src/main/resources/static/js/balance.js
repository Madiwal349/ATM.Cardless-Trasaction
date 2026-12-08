
// ==========================================
// LOAD BALANCE DETAILS
// ==========================================

function loadBalance() {

    const mobile =
        sessionStorage.getItem("mobile");

    const bank =
        sessionStorage.getItem("balanceBank");

    const balance =
        sessionStorage.getItem("availableBalance");

    // Remove temporary balance details

    sessionStorage.removeItem("balanceBank");

    sessionStorage.removeItem("availableBalance");

    // Check login

    if (!mobile) {

        window.location.replace("/index.html");

        return;
    }

    // Validate balance details

    if (!bank ||
        balance === null ||
        balance.trim() === "" ||
        !Number.isFinite(Number(balance))) {

        window.location.replace("/atm.html");

        return;
    }

    // Display bank name

    document.getElementById("bankName")
        .textContent = bank;

    // Display balance in Indian currency

    document.getElementById("balanceAmount")
        .textContent = Number(balance)
        .toLocaleString("en-IN", {

            style: "currency",

            currency: "INR",

            minimumFractionDigits: 2,

            maximumFractionDigits: 2
        });

    // Show balance card

    document.getElementById("balanceCard")
        .hidden = false;
}

// ==========================================
// BACK TO ATM DASHBOARD
// ==========================================

function goBack() {

    window.location.replace("/atm.html");
}

// ==========================================
// CLEAR BALANCE DISPLAY
// ==========================================

window.addEventListener("pagehide", function () {

    document.getElementById("balanceCard")
        .hidden = true;

    document.getElementById("balanceAmount")
        .textContent = "";

    document.getElementById("bankName")
        .textContent = "";
});

window.addEventListener("pageshow", function (event) {

    if (event.persisted) {

        window.location.replace("/atm.html");
    }
});

// ==========================================
// INITIALIZE BALANCE PAGE
// ==========================================

document.addEventListener("DOMContentLoaded", function () {

    document.getElementById("backButton")
        .addEventListener("click", goBack);

    loadBalance();
});
