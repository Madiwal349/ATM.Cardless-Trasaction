
// ==========================================
// FORMAT INDIAN CURRENCY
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
// DISPLAY MESSAGE
// ==========================================

function showMessage(message, isError = false) {

    const element = document.getElementById("message");

    element.textContent = message;

    element.className = isError ? "error" : "";
}

// ==========================================
// LOAD TRANSACTION HISTORY
// ==========================================

async function loadHistory() {

    const mobile = sessionStorage.getItem("mobile");

    const bank = sessionStorage.getItem("historyBank");

    if (!mobile) {

        window.location.replace("/index.html");

        return;
    }

    if (!bank) {

        window.location.replace("/atm.html");

        return;
    }

    document.getElementById("bankName")
        .textContent = bank;

    showMessage("Loading transactions...");

    try {

        const params = new URLSearchParams({

            mobile: mobile,

            bank: bank
        });

        const response = await fetch(

            "/api/history?" + params.toString(),

            {
                method: "GET",

                credentials: "same-origin",

                cache: "no-store"
            }
        );

        const data = await response.json();

        if (!response.ok || data.success === false) {

            throw new Error(

                data.message ||
                "Unable to load transaction history"
            );
        }

        if (!Array.isArray(data)) {

            throw new Error("Invalid transaction data");
        }

        displayTransactions(data);

    } catch (error) {

        showMessage(error.message, true);
    }
}

// ==========================================
// DISPLAY TRANSACTIONS
// ==========================================

function displayTransactions(transactions) {

    const tbody = document.getElementById("historyBody");

    tbody.replaceChildren();

    let totalDebited = 0;

    let totalCredited = 0;

    document.getElementById("totalTransactions")
        .textContent = transactions.length;

    if (transactions.length === 0) {

        document.getElementById("totalDebited")
            .textContent = formatCurrency(0);

        document.getElementById("totalCredited")
            .textContent = formatCurrency(0);

        showMessage("No transactions found");

        return;
    }

    // Display latest transactions first

    transactions.sort((a, b) => {

        return new Date(b.transactionTime || 0) -
               new Date(a.transactionTime || 0);
    });

    transactions.forEach((transaction, index) => {

        const amount = Number(transaction.amount);

        const type = String(transaction.type || "UNKNOWN")
            .trim()
            .toUpperCase();

        const isCredit = [

            "CREDIT",
            "CREDITED",
            "DEPOSIT",
            "TRANSFER_CREDIT"

        ].includes(type);

        const isDebit = [

            "DEBIT",
            "DEBITED",
            "WITHDRAW",
            "WITHDRAWAL",
            "TRANSFER_DEBIT"

        ].includes(type);

        // Calculate transaction totals

        if (Number.isFinite(amount)) {

            if (isCredit) {

                totalCredited += amount;

            } else if (isDebit) {

                totalDebited += amount;
            }
        }

        // Format date and time

        const date = new Date(transaction.transactionTime);

        let formattedDate = "-";

        let formattedTime = "-";

        if (transaction.transactionTime &&
            !Number.isNaN(date.getTime())) {

            formattedDate = date.toLocaleDateString(
                "en-IN",
                {
                    day: "2-digit",
                    month: "short",
                    year: "numeric"
                }
            );

            formattedTime = date.toLocaleTimeString(
                "en-IN",
                {
                    hour: "2-digit",
                    minute: "2-digit",
                    second: "2-digit",
                    hour12: true
                }
            );
        }

        // Create transaction row

        const row = document.createElement("tr");

        // Serial Number

        const serialCell = document.createElement("td");

        serialCell.textContent = index + 1;

        // Date

        const dateCell = document.createElement("td");

        dateCell.textContent = formattedDate;

        // Time

        const timeCell = document.createElement("td");

        timeCell.textContent = formattedTime;

        // Transaction Type

        const typeCell = document.createElement("td");

        const typeLabel = document.createElement("span");

        typeLabel.textContent = type.replace(/_/g, " ");

        typeLabel.className = isCredit
            ? "credit-badge"
            : isDebit ? "debit-badge" : "";

        typeCell.appendChild(typeLabel);

        // Transaction Amount

        const amountCell = document.createElement("td");

        const sign = isCredit ? "+" : isDebit ? "-" : "";

        amountCell.textContent = Number.isFinite(amount)

            ? sign + formatCurrency(amount)

            : "-";

        amountCell.className = isCredit
            ? "credit"
            : isDebit ? "debit" : "";

        // Add columns to row

        row.appendChild(serialCell);

        row.appendChild(dateCell);

        row.appendChild(timeCell);

        row.appendChild(typeCell);

        row.appendChild(amountCell);

        tbody.appendChild(row);
    });

    // Update transaction summary

    document.getElementById("totalDebited")
        .textContent = formatCurrency(totalDebited);

    document.getElementById("totalCredited")
        .textContent = formatCurrency(totalCredited);

    showMessage(
        transactions.length + " transactions found"
    );
}

// ==========================================
// BACK TO ATM DASHBOARD
// ==========================================

function goBack() {

    sessionStorage.removeItem("historyBank");

    window.location.replace("/atm.html");
}

// ==========================================
// INITIALIZE HISTORY PAGE
// ==========================================

document.addEventListener("DOMContentLoaded", () => {

    document.getElementById("backButton")
        .addEventListener("click", goBack);

    loadHistory();
});

// ==========================================
// CLEAR OLD TRANSACTION DATA
// ==========================================

window.addEventListener("pagehide", () => {

    document.getElementById("historyBody")
        .replaceChildren();

    document.getElementById("totalTransactions")
        .textContent = "0";

    document.getElementById("totalDebited")
        .textContent = formatCurrency(0);

    document.getElementById("totalCredited")
        .textContent = formatCurrency(0);
});

window.addEventListener("pageshow", event => {

    if (event.persisted) {

        loadHistory();
    }
});
