
"use strict";

// ======================================
// CPAY - BACKEND CONNECTED FRONTEND
// ======================================

const API = "http://localhost:8080/api";
const TOKEN_KEY = "CPAY_ACCESS_TOKEN";

const $ = id => document.getElementById(id);

let token = sessionStorage.getItem(TOKEN_KEY);
let currentUser = null;
let registration = {};
let balanceVisible = false;

let state = {
    mobileVerified: false,
    emailVerified: false
};

// ======================================
// API REQUEST
// ======================================

async function api(path, options = {}) {
    const headers = {
        "Content-Type": "application/json",
        ...(options.headers || {})
    };

    if (token) {
        headers.Authorization = "Bearer " + token;
    }

    let response;

    try {
        response = await fetch(API + path, {
            ...options,
            headers
        });
    } catch {
        throw new Error("Backend connection failed. Start Spring Boot server.");
    }

    const data = await response.json().catch(() => ({}));

    if (!response.ok) {
        throw new Error(data.message || data.error || "Request failed.");
    }

    return data;
}

function saveToken(value) {
    token = value;

    if (value) {
        sessionStorage.setItem(TOKEN_KEY, value);
    }
}

function clearToken() {
    token = null;
    sessionStorage.removeItem(TOKEN_KEY);
}

// ======================================
// COMMON
// ======================================

function money(amount) {
    return "₹" + Number(amount || 0).toLocaleString("en-IN", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });
}

function notify(message) {
    const box = $("message");

    box.textContent = message;
    box.classList.add("show");

    clearTimeout(notify.timer);

    notify.timer = setTimeout(() => {
        box.classList.remove("show");
    }, 3000);
}

function authMessage(message) {
    $("authMessage").textContent = message;
}

function escapeHTML(value) {
    return String(value ?? "").replace(/[&<>"']/g, char => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    })[char]);
}

function validMobile(mobile) {
    return /^[0-9]{10}$/.test(mobile);
}

function validAmount(amount) {
    const value = String(amount);

    return /^\d+(\.\d{1,2})?$/.test(value) &&
        Number(value) > 0;
}

// Format Java LocalDateTime values
function formatTransactionDate(value) {
    if (!value) return "";

    if (Array.isArray(value)) {
        const [year, month, day, hour = 0, minute = 0, second = 0] = value;

        const date = new Date(
            year, month - 1, day, hour, minute, second
        );

        return date.toLocaleString("en-IN");
    }

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) {
        return String(value);
    }

    return date.toLocaleString("en-IN");
}

// ======================================
// AUTH NAVIGATION
// ======================================

function showRegister() {
    $("loginBox").classList.add("hidden");
    $("registerBox").classList.remove("hidden");
    $("loginSwitch").classList.add("hidden");

    $("registrationSuccess").classList.add("hidden");

    registration = {};

    state = {
        mobileVerified: false,
        emailVerified: false
    };

    $("regMobile").value = "";
    $("mobileOtp").value = "";
    $("regName").value = "";
    $("regEmail").value = "";
    $("regDob").value = "";
    $("regPassword").value = "";
    $("regConfirmPassword").value = "";
    $("emailOtp").value = "";

    goStep(1);
}

function showLogin() {
    $("registerBox").classList.add("hidden");
    $("loginBox").classList.remove("hidden");
    $("loginSwitch").classList.remove("hidden");

    authMessage("");
}

function goStep(step) {
    for (let i = 1; i <= 4; i++) {
        $("step" + i).classList.toggle("hidden", i !== step);
    }

    $("progressBar").style.width = (step / 4 * 100) + "%";
    $("stepLabel").textContent = "Step " + step + " of 4";

    authMessage("");
}

// ======================================
// STEP 1: MOBILE OTP
// ======================================

async function sendMobileOtp() {
    const mobile = $("regMobile").value.trim();

    if (!validMobile(mobile)) {
        return authMessage("Enter valid 10 digit mobile number.");
    }

    try {
        const result = await api("/auth/mobile-otp/send", {
            method: "POST",
            body: JSON.stringify({
                mobile,
                countryCode: "+91"
            })
        });

        registration.mobile = mobile;
        registration.mobileVerificationId = result.verificationId;

        $("mobileDestination").textContent =
            "OTP sent to +91 " + mobile;

        goStep(2);
        notify("Mobile OTP sent.");

    } catch (error) {
        authMessage(error.message);
    }
}

// ======================================
// STEP 2: VERIFY MOBILE
// ======================================

async function verifyMobile() {
    const otp = $("mobileOtp").value.trim();

    if (!/^[0-9]{6}$/.test(otp)) {
        return authMessage("Enter valid 6 digit OTP.");
    }

    try {
        const result = await api("/auth/mobile-otp/verify", {
            method: "POST",
            body: JSON.stringify({
                mobile: registration.mobile,
                verificationId: registration.mobileVerificationId,
                otp
            })
        });

        if (result.verified !== true) {
            throw new Error("Mobile verification failed.");
        }

        state.mobileVerified = true;

        goStep(3);
        notify("Mobile verified.");

    } catch (error) {
        authMessage(error.message);
    }
}

async function resendMobileOtp() {
    if (!registration.mobile) {
        return authMessage("Enter your mobile number first.");
    }

    try {
        const result = await api("/auth/mobile-otp/send", {
            method: "POST",
            body: JSON.stringify({
                mobile: registration.mobile,
                countryCode: "+91"
            })
        });

        registration.mobileVerificationId = result.verificationId;
        $("mobileOtp").value = "";

        notify("New OTP sent.");

    } catch (error) {
        authMessage(error.message);
    }
}

// ======================================
// STEP 3: PERSONAL DETAILS
// ======================================

async function sendEmailOtp() {
    if (!state.mobileVerified) {
        return authMessage("Verify mobile first.");
    }

    const name = $("regName").value.trim();
    const email = $("regEmail").value.trim().toLowerCase();
    const dob = $("regDob").value;
    const password = $("regPassword").value;
    const confirm = $("regConfirmPassword").value;

    if (!name || !email || !password || !confirm) {
        return authMessage("Fill all required details.");
    }

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
        return authMessage("Enter valid email address.");
    }

    if (password.length < 8) {
        return authMessage("Password must be at least 8 characters.");
    }

    if (password !== confirm) {
        return authMessage("Passwords do not match.");
    }

    registration.name = name;
    registration.email = email;
    registration.dob = dob;
    registration.password = password;

    try {
        const result = await api("/auth/email-otp/send", {
            method: "POST",
            body: JSON.stringify({ email })
        });

        registration.emailVerificationId = result.verificationId;

        $("emailDestination").textContent =
            "OTP sent to " + email;

        goStep(4);
        notify("Email OTP sent.");

    } catch (error) {
        authMessage(error.message);
    }
}

// ======================================
// STEP 4: EMAIL OTP AND REGISTER
// ======================================

async function verifyEmail() {
    const otp = $("emailOtp").value.trim();

    if (!/^[0-9]{6}$/.test(otp)) {
        return authMessage("Enter valid email OTP.");
    }

    try {
        const verification = await api("/auth/email-otp/verify", {
            method: "POST",
            body: JSON.stringify({
                email: registration.email,
                verificationId: registration.emailVerificationId,
                otp
            })
        });

        if (verification.verified !== true) {
            throw new Error("Email verification failed.");
        }

        state.emailVerified = true;

        const account = await api("/auth/register", {
            method: "POST",
            body: JSON.stringify({
                name: registration.name,
                mobile: registration.mobile,
                email: registration.email,
                dateOfBirth: registration.dob || null,
                password: registration.password,
                mobileVerified: true,
                emailVerified: true
            })
        });

        if (account.success !== true) {
            throw new Error(account.message || "Registration failed.");
        }

        registration.registrationId = account.registrationId;

        completeRegistration();

    } catch (error) {
        authMessage(error.message);
    }
}

async function resendEmailOtp() {
    if (!registration.email) {
        return authMessage("Enter your email first.");
    }

    try {
        const result = await api("/auth/email-otp/send", {
            method: "POST",
            body: JSON.stringify({
                email: registration.email
            })
        });

        registration.emailVerificationId = result.verificationId;
        $("emailOtp").value = "";

        notify("Email OTP resent.");

    } catch (error) {
        authMessage(error.message);
    }
}

// ======================================
// REGISTRATION SUCCESS
// ======================================

function completeRegistration() {
    for (let i = 1; i <= 4; i++) {
        $("step" + i).classList.add("hidden");
    }

    $("registrationSuccess").classList.remove("hidden");

    $("progressBar").style.width = "100%";
    $("stepLabel").textContent = "Registration Completed";

    $("loginSwitch").classList.add("hidden");

    notify("Registration successful!");
}

function finishRegistration() {
    registration = {};

    $("registrationSuccess").classList.add("hidden");
    $("registerBox").classList.add("hidden");
    $("loginBox").classList.remove("hidden");
    $("loginSwitch").classList.remove("hidden");

    $("loginEmail").value = "";
    $("loginPassword").value = "";

    notify("Please login.");
}

// ======================================
// LOGIN
// ======================================

async function login(event) {
    event.preventDefault();

    try {
        const result = await api("/auth/login", {
            method: "POST",
            body: JSON.stringify({
                email: $("loginEmail").value.trim().toLowerCase(),
                password: $("loginPassword").value
            })
        });

        if (result.success !== true || !result.user) {
            throw new Error(result.message || "Invalid email or password.");
        }

        if (result.accessToken) {
            saveToken(result.accessToken);
        } else {
            clearToken();
        }

        currentUser = result.user;

        $("auth").classList.add("hidden");
        $("app").classList.remove("hidden");

        $("loginPassword").value = "";

        await openApp();

        notify("Login successful!");

    } catch (error) {
        authMessage(error.message);
    }
}

// ======================================
// OPEN APP
// ======================================

async function openApp() {
    if (!currentUser) return;

    $("headerName").textContent = currentUser.name;
    $("welcomeName").textContent = currentUser.name;

    $("profileName").textContent = currentUser.name;
    $("profileMobile").textContent = currentUser.mobile;
    $("profileEmail").textContent = currentUser.email;

    balanceVisible = false;

    updateBalance();

    await refreshAccountData();

    showPage("dashboard");
}

// ======================================
// REFRESH WALLET
// ======================================

async function refreshAccountData() {
    if (!currentUser || !currentUser.id) return;

    try {
        const result = await api(
            "/wallet/balance?userId=" +
            encodeURIComponent(currentUser.id)
        );

        currentUser.balance = Number(result.balance || 0);

        updateBalance();

    } catch (error) {
        currentUser.balance = Number(currentUser.balance || 0);
        updateBalance();

        console.warn(error.message);
    }

    await loadTransactions();
    await loadOrders();
}

// ======================================
// LOGOUT
// ======================================

function logout() {
    clearToken();

    currentUser = null;
    balanceVisible = false;

    $("app").classList.add("hidden");
    $("auth").classList.remove("hidden");

    showLogin();

    notify("Logged out.");
}

// ======================================
// NAVIGATION
// ======================================

function showPage(page) {
    if (!currentUser) return;

    const section = $(page);

    if (!section || !section.classList.contains("page")) return;

    document.querySelectorAll(".page").forEach(item => {
        item.classList.add("hidden");
    });

    section.classList.remove("hidden");

    document.querySelectorAll("nav button").forEach(button => {
        button.classList.toggle("active", button.dataset.page === page);
    });

    $("mainNav").classList.remove("open");

    if (page === "transactions") loadTransactions();
    if (page === "orders") loadOrders();
    if (page === "profile") generateQRCode();
}

// ======================================
// BALANCE
// ======================================

function updateBalance() {
    if (!currentUser) return;

    const value = money(currentUser.balance);

    $("dashboardBalance").textContent =
        balanceVisible ? value : "••••••";

    $("walletBalance").textContent =
        balanceVisible ? value : "••••••";

    $("dashboardBalanceStatus").textContent =
        balanceVisible ? "Available Balance" : "Balance is hidden";

    $("walletBalanceStatus").textContent =
        balanceVisible ? "Available Balance" : "Balance is hidden";

    $("dashboardShowBalance").textContent =
        balanceVisible ? "Hide Balance" : "Show Balance";

    $("walletShowBalance").textContent =
        balanceVisible ? "Hide Balance" : "Show Balance";
}

function toggleBalance() {
    if (balanceVisible) {
        balanceVisible = false;
        updateBalance();
        return;
    }

    $("checkPin").value = "";
    $("balanceMessage").textContent = "";

    if ($("wallet").classList.contains("hidden")) {
        showPage("wallet");
    }

    $("checkPin").focus();
}

async function checkBalance() {
    const pin = $("checkPin").value;

    if (!/^[0-9]{4}$/.test(pin)) {
        return notify("Enter your 4-digit CPay PIN.");
    }

    try {
        const result = await api("/wallet/balance/verify", {
            method: "POST",
            body: JSON.stringify({
                userId: String(currentUser.id),
                pin
            })
        });

        if (!result.verified) {
            throw new Error("Incorrect PIN.");
        }

        currentUser.balance = Number(result.balance || 0);

        balanceVisible = true;
        updateBalance();

        $("balanceMessage").textContent =
            "Available Balance: " + money(currentUser.balance);

        $("checkPin").value = "";

    } catch (error) {
        $("balanceMessage").textContent = error.message;
        notify(error.message);
    }
}

// ======================================
// ADD MONEY - CPAY DEMO WALLET ONLY
// ======================================

async function addMoney() {
    const amount = Number($("addAmount").value);

    if (!validAmount(amount) || amount > 50000) {
        return notify("Enter a valid amount up to ₹50,000.");
    }

    try {
        const result = await api("/wallet/demo-top-up", {
            method: "POST",
            body: JSON.stringify({
                userId: currentUser.id,
                amount,
                description: "CPay Demo Wallet Top-up"
            })
        });

        if (result.success !== true) {
            throw new Error(result.message || "Top-up failed.");
        }

        currentUser.balance = Number(
            result.balance ?? currentUser.balance + amount
        );

        $("addAmount").value = "";

        updateBalance();
        await loadTransactions();

        notify("Demo amount added to CPay wallet.");

    } catch (error) {
        notify(error.message);
    }
}

// ======================================
// SEND MONEY - INTERNAL CPAY TRANSFER
// ======================================

async function sendMoney() {
    const receiverId = Number($("receiverUpi").value);
    const receiverName = $("receiverName").value.trim();
    const amount = Number($("sendAmount").value);

    if (!Number.isInteger(receiverId) || receiverId <= 0) {
        return notify("Enter a valid Receiver CPay User ID.");
    }

    if (receiverId === Number(currentUser.id)) {
        return notify("You cannot transfer money to yourself.");
    }

    if (!validAmount(amount)) {
        return notify("Enter a valid amount with up to 2 decimal places.");
    }

    try {
        const result = await api("/transactions/transfer", {
            method: "POST",
            body: JSON.stringify({
                senderId: Number(currentUser.id),
                receiverId,
                amount,
                description: receiverName
                    ? "CPay Wallet Transfer to " + receiverName
                    : "CPay Wallet Transfer"
            })
        });

        if (!result || !result.id) {
            throw new Error("Transfer response was not valid.");
        }

        $("receiverUpi").value = "";
        $("receiverName").value = "";
        $("sendAmount").value = "";

        await refreshAccountData();

        notify("CPay wallet transfer successful.");

    } catch (error) {
        notify(error.message);
    }
}

// ======================================
// TRANSACTIONS
// ======================================

async function loadTransactions() {
    if (!currentUser) return;

    try {
        const result = await api(
            "/transactions/" + encodeURIComponent(currentUser.id)
        );

        const transactions = Array.isArray(result)
            ? result
            : (result.transactions || []);

        renderTransactions(transactions);

    } catch (error) {
        $("transactionList").innerHTML =
            '<div class="empty">Unable to load transactions.</div>';

        $("recentTransactions").innerHTML =
            '<div class="empty">Unable to load recent transactions.</div>';
    }
}

function isCreditTransaction(tx) {
    return Number(tx.receiverId) === Number(currentUser.id);
}

function renderTransactions(transactions = []) {
    const search = $("searchTx").value.toLowerCase();

    const filtered = transactions.filter(tx => {
        const text = [
            tx.description,
            tx.transactionId,
            tx.id,
            tx.transactionType,
            tx.status,
            tx.senderId,
            tx.receiverId
        ].join(" ").toLowerCase();

        return text.includes(search);
    });

    $("transactionList").innerHTML = filtered.length
        ? filtered.map(tx => {
            const credit = isCreditTransaction(tx);
            const sign = credit ? "+" : "-";
            const date = formatTransactionDate(tx.createdAt || tx.date);

            return `
                <div class="transaction-item">
                    <div class="transaction-details">
                        <strong>${escapeHTML(tx.description || "CPay Transaction")}</strong>

                        <p>${escapeHTML(date)}</p>

                        <small class="transaction-id">
                            Transaction ID: ${escapeHTML(tx.transactionId || tx.id || "N/A")}
                        </small>

                        <p class="transaction-status">
                            Type: ${escapeHTML(tx.transactionType || "CPAY_TRANSACTION")}
                        </p>

                        <p class="transaction-status">
                            Status: ${escapeHTML(tx.status || "SUCCESS")}
                        </p>

                        ${tx.senderId != null ? `
                            <small>Sender ID: ${escapeHTML(tx.senderId)}</small>
                        ` : `
                            <small>Sender: CPay Demo Wallet</small>
                        `}

                        ${tx.receiverId != null ? `
                            <small>Receiver ID: ${escapeHTML(tx.receiverId)}</small>
                        ` : ""}
                    </div>

                    <strong class="${credit ? "credit" : "debit"}">
                        ${sign}${money(tx.amount)}
                    </strong>
                </div>
            `;
        }).join("")
        : '<div class="empty">No transactions found.</div>';

    $("recentTransactions").innerHTML =
        transactions.slice(0, 5).map(tx => {
            const credit = isCreditTransaction(tx);
            const date = formatTransactionDate(tx.createdAt || tx.date);

            return `
                <div class="transaction-item">
                    <div>
                        <strong>${escapeHTML(tx.description || "CPay Transaction")}</strong>
                        <p>${escapeHTML(date)}</p>
                    </div>

                    <strong class="${credit ? "credit" : "debit"}">
                        ${credit ? "+" : "-"}${money(tx.amount)}
                    </strong>
                </div>
            `;
        }).join("")
        || '<div class="empty">No recent transactions.</div>';
}

// ======================================
// ORDERS - ORDER REQUEST ONLY
// ======================================

async function payOrder() {
    const merchant = $("merchant").value;
    const description = $("orderDescription").value.trim();
    const amount = Number($("orderAmount").value);

    if (!description || !validAmount(amount)) {
        return notify("Enter valid order details.");
    }

    try {
        const result = await api("/orders", {
            method: "POST",
            body: JSON.stringify({
                merchant,
                description,
                amount,
                userId: currentUser.id
            })
        });

        if (!result || !result.orderId) {
            throw new Error(result.message || "Order request failed.");
        }

        $("orderDescription").value = "";
        $("orderAmount").value = "";

        await loadOrders();

        notify("Order request submitted. No wallet payment was made.");

    } catch (error) {
        notify(error.message);
    }
}

async function loadOrders() {
    if (!currentUser) return;

    try {
        const result = await api("/orders");
        const orders = result.orders || [];

        $("orderHistory").innerHTML = orders.length
            ? orders.map(order => `
                <div class="transaction-item">
                    <div>
                        <strong>${escapeHTML(order.merchant)}</strong>
                        <p>${escapeHTML(order.description)}</p>
                        <small>${escapeHTML(order.orderId)}</small>
                        <p>${escapeHTML(order.status || "")}</p>
                    </div>

                    <strong>${money(order.amount)}</strong>
                </div>
            `).join("")
            : '<div class="empty">No orders available.</div>';

    } catch (error) {
        $("orderHistory").innerHTML =
            '<div class="empty">Unable to load orders.</div>';
    }
}

// ======================================
// SET SECURITY PIN
// ======================================

async function setupPin() {
    const pin = $("setupPin").value.trim();
    const confirmPin = $("confirmSetupPin").value.trim();

    if (!/^[0-9]{4}$/.test(pin) ||
        !/^[0-9]{4}$/.test(confirmPin)) {
        $("setupPinStatus").textContent =
            "PIN must contain exactly 4 digits.";

        return notify("Enter a valid 4-digit PIN.");
    }

    if (pin !== confirmPin) {
        $("setupPinStatus").textContent =
            "PIN and confirmation PIN do not match.";

        return notify("PINs do not match.");
    }

    try {
        const result = await api("/users/security-pin/setup", {
            method: "POST",
            body: JSON.stringify({
                userId: String(currentUser.id),
                pin,
                confirmPin
            })
        });

        if (result.success !== true) {
            throw new Error(result.message || "PIN setup failed.");
        }

        $("setupPin").value = "";
        $("confirmSetupPin").value = "";

        $("setupPinStatus").textContent =
            "CPay Security PIN created successfully.";

        notify("Your CPay Security PIN is ready.");

    } catch (error) {
        $("setupPinStatus").textContent = error.message;
        notify(error.message);
    }
}

// ======================================
// CHANGE SECURITY PIN
// ======================================

async function changePin() {
    const currentPin = $("oldPin").value;
    const newPin = $("newPin").value;

    if (!/^[0-9]{4}$/.test(currentPin) ||
        !/^[0-9]{4}$/.test(newPin)) {
        return notify("PIN must contain exactly 4 digits.");
    }

    if (currentPin === newPin) {
        return notify("Choose a different PIN.");
    }

    try {
        const result = await api("/users/security-pin", {
            method: "PUT",
            body: JSON.stringify({
                userId: String(currentUser.id),
                currentPin,
                newPin
            })
        });

        if (result.success !== true) {
            throw new Error(result.message || "PIN update failed.");
        }

        $("oldPin").value = "";
        $("newPin").value = "";

        $("pinStatus").textContent = "PIN updated successfully.";

        notify("CPay security PIN changed.");

    } catch (error) {
        $("pinStatus").textContent = error.message;
        notify(error.message);
    }
}

// ======================================
// QR CODE
// ======================================

function generateQRCode() {
    if (!currentUser) return;

    $("qrCode").innerHTML = "";

    if (typeof QRCode === "undefined") {
        $("qrCode").textContent = "QR library unavailable.";
        return;
    }

    new QRCode($("qrCode"), {
        text: JSON.stringify({
            app: "CPay",
            userId: currentUser.id,
            mobile: currentUser.mobile
        }),
        width: 180,
        height: 180
    });

    $("qrUserName").textContent = currentUser.name;
    $("qrMobile").textContent = currentUser.mobile;
}

// ======================================
// EVENT LISTENERS
// ======================================

function initializeApp() {

    $("showRegisterLink").addEventListener("click", event => {
        event.preventDefault();
        showRegister();
    });

    $("showLoginLink").addEventListener("click", event => {
        event.preventDefault();
        showLogin();
    });

    $("loginForm").addEventListener("submit", login);

    $("sendMobileOtpBtn").addEventListener("click", sendMobileOtp);
    $("verifyMobileBtn").addEventListener("click", verifyMobile);
    $("resendMobileBtn").addEventListener("click", resendMobileOtp);

    $("sendEmailOtpBtn").addEventListener("click", sendEmailOtp);
    $("verifyEmailBtn").addEventListener("click", verifyEmail);
    $("resendEmailBtn").addEventListener("click", resendEmailOtp);

    $("finishRegistrationBtn").addEventListener("click", finishRegistration);

    $("logoutBtn").addEventListener("click", logout);

    $("menuToggle").addEventListener("click", () => {
        $("mainNav").classList.toggle("open");
    });

    document.querySelectorAll("nav [data-page]").forEach(button => {
        button.addEventListener("click", () => {
            showPage(button.dataset.page);
        });
    });

    document.querySelectorAll("[data-go]").forEach(button => {
        button.addEventListener("click", () => {
            showPage(button.dataset.go);
        });
    });

    $("dashboardShowBalance").addEventListener("click", toggleBalance);
    $("walletShowBalance").addEventListener("click", toggleBalance);
    $("checkBalanceBtn").addEventListener("click", checkBalance);

    $("addMoneyBtn").addEventListener("click", addMoney);
    $("sendMoneyBtn").addEventListener("click", sendMoney);
    $("payOrderBtn").addEventListener("click", payOrder);

    $("setupPinBtn").addEventListener("click", setupPin);
    $("changePinBtn").addEventListener("click", changePin);

    $("searchTx").addEventListener("input", loadTransactions);
}

document.addEventListener("DOMContentLoaded", initializeApp);
