
let stream = null;

// ==========================================
// OPEN CAMERA
// ==========================================

async function openCamera() {

    try {

        stopCamera();

        stream = await navigator.mediaDevices.getUserMedia({

            video: {
                width: 1280,
                height: 720,
                facingMode: "user"
            },

            audio: false
        });

        const video = document.getElementById("video");

        video.srcObject = stream;

        await video.play();

        return true;

    } catch (error) {

        const msg = document.getElementById("msg");

        if (msg) {
            msg.innerText = "Unable to open camera";
        }

        return false;
    }
}

// ==========================================
// STOP CAMERA
// ==========================================

function stopCamera() {

    if (stream) {

        stream.getTracks().forEach(track => track.stop());

        stream = null;
    }
}

// ==========================================
// START LOGIN
// ==========================================

async function startLogin() {

    const mobile = document.getElementById("mobile")
        .value.trim();

    const msg = document.getElementById("msg");

    if (!/^[6-9][0-9]{9}$/.test(mobile)) {

        msg.innerText = "Enter a valid mobile number";

        return;
    }

    msg.innerText = "";

    const cameraBox = document.getElementById("cameraBox");

    cameraBox.hidden = false;

    cameraBox.classList.remove("hidden");

    cameraBox.style.display = "block";

    await openCamera();
}

// ==========================================
// CAPTURE CAMERA IMAGE
// ==========================================

function frameBlob() {

    return new Promise((resolve, reject) => {

        const video = document.getElementById("video");

        const canvas = document.getElementById("canvas");

        if (!video.videoWidth || !video.videoHeight) {

            reject(new Error("Camera is not ready"));

            return;
        }

        canvas.width = video.videoWidth;

        canvas.height = video.videoHeight;

        canvas.getContext("2d").drawImage(video, 0, 0);

        canvas.toBlob(blob => {

            if (blob) {

                resolve(blob);

            } else {

                reject(new Error("Image capture failed"));
            }

        }, "image/jpeg", 0.9);
    });
}

// ==========================================
// READ SERVER RESPONSE
// ==========================================

async function readResponse(response) {

    const data = await response.json();

    if (!response.ok || data.success === false) {

        throw new Error(
            data.message || "Request failed"
        );
    }

    return data;
}

// ==========================================
// FACE AUTHENTICATION
// ==========================================

async function captureAndLogin() {

    const msg = document.getElementById("msg");

    try {

        msg.innerText = "Verifying your face...";

        const mobile = document.getElementById("mobile")
            .value.trim();

        const blob = await frameBlob();

        const fd = new FormData();

        fd.append("mobile", mobile);

        fd.append("image", blob, "face.jpg");

        const response = await fetch("/api/authenticate", {

            method: "POST",

            credentials: "same-origin",

            body: fd
        });

        const data = await readResponse(response);

        if (data.success === true) {

            sessionStorage.clear();

            sessionStorage.setItem("mobile", mobile);

            sessionStorage.setItem(
                "name",
                data.name || "Customer"
            );

            sessionStorage.setItem(
                "accounts",
                JSON.stringify(data.accounts || [])
            );

            msg.innerText =
                "Face authentication successful";

            stopCamera();

            window.location.href = "/atm.html";

        } else {

            msg.innerText = "Face authentication failed";
        }

    } catch (error) {

        msg.innerText = error.message;
    }
}

// ==========================================
// USER REGISTRATION
// ==========================================

async function enroll() {

    const msg = document.getElementById("msg");

    try {

        const name = document.getElementById("name")
            .value.trim();

        const mobile = document.getElementById("mobile")
            .value.trim();

        const email = document.getElementById("email")
            .value.trim();

        if (!name || !mobile || !email) {

            msg.innerText = "Enter all details";

            return;
        }

        if (!/^[6-9][0-9]{9}$/.test(mobile)) {

            msg.innerText = "Invalid mobile number";

            return;
        }

        const blob = await frameBlob();

        const fd = new FormData();

        fd.append("name", name);

        fd.append("mobile", mobile);

        fd.append("email", email);

        fd.append("image", blob, "face.jpg");

        const response = await fetch("/api/enroll", {

            method: "POST",

            credentials: "same-origin",

            body: fd
        });

        const data = await readResponse(response);

        msg.innerText = data.message;

        if (data.success === true) {

            stopCamera();

            alert("Registration successful");

            window.location.href = "/index.html";
        }

    } catch (error) {

        msg.innerText = error.message;
    }
}

// ==========================================
// GET MOBILE NUMBER
// ==========================================

function mobile() {

    return sessionStorage.getItem("mobile");
}

// ==========================================
// GET SELECTED BANK
// ==========================================

function bank() {

    const bankElement = document.getElementById("bank");

    return bankElement ? bankElement.value : "";
}

// ==========================================
// DISPLAY RESULT
// ==========================================

function showResult(message) {

    const result = document.getElementById("result");

    if (result) {

        result.innerText = message;
    }
}

// ==========================================
// BANK VALIDATION
// ==========================================

function validateBank() {

    if (!mobile()) {

        window.location.href = "/index.html";

        return false;
    }

    if (!bank()) {

        showResult("Please select your bank");

        return false;
    }

    return true;
}

// ==========================================
// ATM PIN VERIFICATION DIALOG
// ==========================================

function askPin() {

    return new Promise(resolve => {

        const dialog = document.createElement("dialog");

        dialog.innerHTML = `

            <form method="dialog">

                <h2>ATM PIN Verification</h2>

                <p>Enter your 4-digit ATM PIN</p>

                <input
                    id="atmPinInput"
                    type="password"
                    inputmode="numeric"
                    maxlength="4"
                    pattern="[0-9]{4}"
                    placeholder="Enter ATM PIN"
                    autocomplete="off"
                    required
                >

                <br><br>

                <button value="confirm">

                    Continue

                </button>

                <button value="cancel" formnovalidate>

                    Cancel

                </button>

            </form>
        `;

        dialog.style.padding = "30px";

        dialog.style.borderRadius = "18px";

        dialog.style.border = "1px solid #38bdf8";

        dialog.style.background = "#0f172a";

        dialog.style.color = "white";

        dialog.style.textAlign = "center";

        document.body.appendChild(dialog);

        const input = dialog.querySelector("#atmPinInput");

        input.addEventListener("input", () => {

            input.value = input.value
                .replace(/[^0-9]/g, "")
                .slice(0, 4);
        });

        dialog.addEventListener("close", () => {

            const pin = dialog.returnValue === "confirm"

                ? input.value

                : null;

            input.value = "";

            dialog.remove();

            resolve(pin);
        });

        dialog.showModal();

        input.focus();
    });
}

// ==========================================
// BALANCE ENQUIRY - SEPARATE PAGE
// ==========================================

async function balance() {

    if (!validateBank()) {

        return;
    }

    showResult("");

    sessionStorage.removeItem("balanceBank");

    sessionStorage.removeItem("availableBalance");

    const selectedBank = bank();

    const pin = await askPin();

    if (pin === null) {

        return;
    }

    if (!/^[0-9]{4}$/.test(pin)) {

        showResult("Enter a valid 4-digit ATM PIN");

        return;
    }

    try {

        const response = await fetch("/api/balance", {

            method: "POST",

            credentials: "same-origin",

            headers: {

                "Content-Type":
                    "application/x-www-form-urlencoded"
            },

            body: new URLSearchParams({

                mobile: mobile(),

                bank: selectedBank,

                pin: pin
            })
        });

        const data = await readResponse(response);

        if (data.success === true &&
            data.balance != null &&
            Number.isFinite(Number(data.balance))) {

            sessionStorage.setItem(
                "balanceBank",
                selectedBank
            );

            sessionStorage.setItem(
                "availableBalance",
                String(data.balance)
            );

            window.location.href = "/balance.html";

        } else {

            showResult(
                data.message || "Balance enquiry failed"
            );
        }

    } catch (error) {

        showResult(error.message);
    }
}

// ==========================================
// CASH WITHDRAWAL - SEPARATE PAGE
// ==========================================

let withdrawalAuthorizing = false;

async function withdraw() {

    if (!validateBank() || withdrawalAuthorizing) {

        return;
    }

    withdrawalAuthorizing = true;

    showResult("");

    const selectedBank = bank();

    try {

        const pin = await askPin();

        if (pin === null) {

            return;
        }

        if (!/^[0-9]{4}$/.test(pin)) {

            showResult("Enter a valid 4-digit ATM PIN");

            return;
        }

        showResult("Verifying ATM PIN...");

        const response = await fetch(
            "/api/withdrawal/authorize",
            {

                method: "POST",

                credentials: "same-origin",

                headers: {

                    "Content-Type":
                        "application/x-www-form-urlencoded"
                },

                body: new URLSearchParams({

                    mobile: mobile(),

                    bank: selectedBank,

                    pin: pin
                })
            }
        );

        const data = await readResponse(response);

        if (data.success === true) {

            showResult("PIN verification successful");

            window.location.href = "/withdraw.html";

        } else {

            showResult(
                data.message || "PIN verification failed"
            );
        }

    } catch (error) {

        showResult(error.message);

    } finally {

        withdrawalAuthorizing = false;
    }
}

// ==========================================
// MONEY TRANSFER - SEPARATE PAGE
// NEW UPDATED FUNCTION
// ==========================================

function transfer() {

    if (!validateBank()) {

        return;
    }

    showResult("");

    const selectedBank = bank();

    // Store selected sender bank

    sessionStorage.setItem(
        "transferBank",
        selectedBank
    );

    // Open separate Money Transfer page

    window.location.href = "/transfer.html";
}

// ==========================================
// TRANSACTION HISTORY - SEPARATE PAGE
// ==========================================

async function transactionHistory() {

    if (!validateBank()) {

        return;
    }

    showResult("");

    const selectedBank = bank();

    sessionStorage.setItem(
        "historyBank",
        selectedBank
    );

    window.location.href = "/history.html";
}

// ==========================================
// RELEASE CAMERA
// ==========================================

window.addEventListener("pagehide", stopCamera);
