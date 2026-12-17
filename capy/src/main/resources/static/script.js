
"use strict";

// ======================================
// CPAY - JWT BACKEND CONNECTED FRONTEND
// DIRECT REGISTRATION AND LOGIN
// NO OTP VERIFICATION
// ======================================

const API = "http://localhost:8080/api";
const TOKEN_KEY = "CPAY_ACCESS_TOKEN";

const $ = id => document.getElementById(id);

let token = sessionStorage.getItem(TOKEN_KEY);
let currentUser = null;
let balanceVisible = false;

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
        throw new Error(
            "Backend connection failed. Start Spring Boot server."
        );
    }

    const data = await response.json().catch(() => ({}));

    if (!response.ok) {
        throw new Error(
            data.message || data.error || "Request failed."
        );
    }

    return data;
}

function saveToken(value) {
    token = value;

    if (value) {
        sessionStorage.setItem(TOKEN_KEY, value);
    } else {
        sessionStorage.removeItem(TOKEN_KEY);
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

    if (!box) return;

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

    return /^\d+(\.\d{1,2})?$/.test(value)
        && Number(value) > 0;
}

function formatTransactionDate(value) {
    if (!value) return "";

    if (Array.isArray(value)) {
        const [
            year, month, day,
            hour = 0, minute = 0, second = 0
        ] = value;

        return new Date(
            year, month - 1, day, hour, minute, second
        ).toLocaleString("en-IN");
    }

    const date = new Date(value);

    return Number.isNaN(date.getTime())
        ? String(value)
        : date.toLocaleString("en-IN");
}

// ======================================
// AUTH NAVIGATION
// ======================================

function showRegister() {
    $("loginBox").classList.add("hidden");
    $("registerBox").classList.remove("hidden");

    $("registrationSuccess").classList.add("hidden");

    $("regName").value = "";
    $("regMobile").value = "";
    $("regEmail").value = "";
    $("regDob").value = "";
    $("regPassword").value = "";
    $("regConfirmPassword").value = "";

    $("registerBtn").classList.remove("hidden");

    authMessage("");
}

function showLogin() {
    $("registerBox").classList.add("hidden");
    $("loginBox").classList.remove("hidden");

    $("registrationSuccess").classList.add("hidden");

    authMessage("");
}

// ======================================
// DIRECT REGISTRATION - NO OTP
// ======================================

async function registerAccount() {

    const name = $("regName").value.trim();
    const mobile = $("regMobile").value.trim();
    const email = $("regEmail").value.trim().toLowerCase();
    const dob = $("regDob").value;
    const password = $("regPassword").value;
    const confirm = $("regConfirmPassword").value;

    if (!name || !mobile || !email || !password || !confirm) {
        return authMessage("Please fill all required details.");
    }

    if (!validMobile(mobile)) {
        return authMessage("Enter valid 10 digit mobile number.");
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

    const button = $("registerBtn");

    button.disabled = true;
    button.textContent = "Creating Account...";

    try {
        const account = await api("/auth/register", {
            method: "POST",
            body: JSON.stringify({
                fullName: name,
                phone: mobile,
                email: email,
                dateOfBirth: dob || null,
                password: password
            })
        });

        if (!account.token || !account.userId) {
            throw new Error(
                account.message || "Registration response is incomplete."
            );
        }

        $("registrationSuccess").classList.remove("hidden");
        $("registerBtn").classList.add("hidden");

        authMessage("");
        notify("CPay registration successful!");

    } catch (error) {
        authMessage(error.message);
    } finally {
        button.disabled = false;
        button.textContent = "Create CPay Account";
    }
}

// ======================================
// REGISTRATION SUCCESS
// ======================================

function finishRegistration() {

    $("registrationSuccess").classList.add("hidden");
    $("registerBox").classList.add("hidden");
    $("loginBox").classList.remove("hidden");

    $("loginEmail").value = $("regEmail").value;
    $("loginPassword").value = "";

    authMessage("Account created. Please login.");

    notify("Please login with your email and password.");
}

// ======================================
// DIRECT LOGIN - EMAIL AND PASSWORD
// ======================================

async function login(event) {
    event.preventDefault();

    authMessage("");

    const email = $("loginEmail").value.trim().toLowerCase();
    const password = $("loginPassword").value;

    if (!email || !password) {
        return authMessage("Enter email and password.");
    }

    const button = $("loginForm").querySelector(
        'button[type="submit"]'
    );

    button.disabled = true;
    button.textContent = "Logging in...";

    try {
        const result = await api("/auth/login", {
            method: "POST",
            body: JSON.stringify({
                email,
                password
            })
        });

        // Backend AuthResponse fields:
        // message, token, userId, fullName, email

        if (!result.token || !result.userId) {
            throw new Error(
                result.message || "Invalid login response."
            );
        }

        saveToken(result.token);

        currentUser = {
            id: result.userId,
            name: result.fullName || "",
            mobile: "",
            email: result.email || email,
            balance: 0
        };

        $("auth").classList.add("hidden");
        $("app").classList.remove("hidden");

        await openApp();

        notify("Login successful!");

    } catch (error) {
        clearToken();
        currentUser = null;
        authMessage(error.message);
    } finally {
        button.disabled = false;
        button.textContent = "Login Securely";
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
    $("profileMobile").textContent =
        currentUser.mobile || "Not available";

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

    if (!currentUser) return;

    try {
        // JWT identifies the logged-in user.
        // No userId is required.

        const result = await api("/wallet/balance");

        currentUser.balance = Number(result.balance || 0);
        updateBalance();

    } catch (error) {
        console.warn("Wallet loading failed:", error.message);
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

    $("loginEmail").value = "";
    $("loginPassword").value = "";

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
        button.classList.toggle(
            "active",
            button.dataset.page === page
        );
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
            body: JSON.stringify({ pin })
        });

        if (!result.verified) {
            throw new Error(result.message || "Incorrect PIN.");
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
// ADD MONEY - INTERNAL DEMO WALLET ONLY
// ======================================

async function addMoney() {

    const amountText = $("addAmount").value;

    if (!validAmount(amountText) || Number(amountText) > 50000) {
        return notify("Enter a valid amount up to ₹50,000.");
    }

    try {
        const result = await api("/wallet/demo-top-up", {
            method: "POST",
            body: JSON.stringify({
                amount: amountText,
                description: "CPay Demo Wallet Top-up"
            })
        });

        if (result.success !== true) {
            throw new Error(result.message || "Top-up failed.");
        }

        currentUser.balance = Number(
            result.balance ?? currentUser.balance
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
    const amountText = $("sendAmount").value;

    if (!Number.isInteger(receiverId) || receiverId <= 0) {
        return notify("Enter a valid Receiver CPay User ID.");
    }

    if (receiverId === Number(currentUser.id)) {
        return notify("You cannot transfer money to yourself.");
    }

    if (!validAmount(amountText)) {
        return notify(
            "Enter a valid amount with up to 2 decimal places."
        );
    }

    try {
        const result = await api("/transactions/transfer", {
            method: "POST",
            body: JSON.stringify({
                receiverId,
                amount: amountText,
                description: receiverName
                    ? "CPay Wallet Transfer to " + receiverName
                    : "CPay Wallet Transfer"
            })
        });

        if (!result || (!result.id && !result.transactionId)) {
            throw new Error(
                result.message || "Transfer response was not valid."
            );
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
        // JWT identifies the logged-in user.

        const result = await api("/transactions");

        const transactions = Array.isArray(result)
            ? result
            : (result.transactions || []);

        renderTransactions(transactions);

    } catch (error) {
        $("transactionList").innerHTML =
            '<div class="empty">Unable to load transactions.</div>';

        $("recentTransactions").innerHTML =
            '<div class="empty">Unable to load recent transactions.</div>';

        console.warn("Transactions loading failed:", error.message);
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
            const date = formatTransactionDate(
                tx.createdAt || tx.date
            );

            return `
                <div class="transaction-item">
                    <div class="transaction-details">
                        <strong>${escapeHTML(
                tx.description || "CPay Transaction"
            )}</strong>

                        <p>${escapeHTML(date)}</p>

                        <small class="transaction-id">
                            Transaction ID:
                            ${escapeHTML(tx.transactionId || tx.id || "N/A")}
                        </small>

                        <p class="transaction-status">
                            Type:
                            ${escapeHTML(
                tx.transactionType || "CPAY_TRANSACTION"
            )}
                        </p>

                        <p class="transaction-status">
                            Status:
                            ${escapeHTML(tx.status || "SUCCESS")}
                        </p>

                        ${tx.senderId != null
                ? `<small>Sender ID: ${escapeHTML(tx.senderId)}</small>`
                : `<small>Sender: CPay Demo Wallet</small>`}

                        ${tx.receiverId != null
                ? `<small>Receiver ID: ${escapeHTML(tx.receiverId)}</small>`
                : ""}
                    </div>

                    <strong class="${credit ? "credit" : "debit"}">
                        ${credit ? "+" : "-"}${money(tx.amount)}
                    </strong>
                </div>
            `;
        }).join("")
        : '<div class="empty">No transactions found.</div>';

    $("recentTransactions").innerHTML =
        transactions.slice(0, 5).map(tx => {

            const credit = isCreditTransaction(tx);
            const date = formatTransactionDate(
                tx.createdAt || tx.date
            );

            return `
                <div class="transaction-item">
                    <div>
                        <strong>${escapeHTML(
                tx.description || "CPay Transaction"
            )}</strong>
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
// ORDERS
// ======================================

async function payOrder() {

    const merchant = $("merchant").value;
    const description = $("orderDescription").value.trim();
    const amountText = $("orderAmount").value;

    if (!description || !validAmount(amountText)) {
        return notify("Enter valid order details.");
    }

    try {
        const result = await api("/orders", {
            method: "POST",
            body: JSON.stringify({
                merchant,
                description,
                amount: amountText
            })
        });

        if (!result || !result.orderId) {
            throw new Error(
                result.message || "Order request failed."
            );
        }

        $("orderDescription").value = "";
        $("orderAmount").value = "";

        await loadOrders();

        notify(
            "Order request submitted. No wallet payment was made."
        );

    } catch (error) {
        notify(error.message);
    }
}

async function loadOrders() {

    if (!currentUser) return;

    try {
        // JWT identifies the logged-in user.

        const result = await api("/orders");

        const orders = Array.isArray(result)
            ? result
            : (Array.isArray(result.orders) ? result.orders : []);

        $("orderHistory").innerHTML = orders.length
            ? orders.map(order => `
                <div class="transaction-item">
                    <div>
                        <strong>${escapeHTML(order.merchant)}</strong>
                        <p>${escapeHTML(order.description)}</p>
                        <small>${escapeHTML(order.orderId)}</small>
                        <p>${escapeHTML(order.status || "PENDING")}</p>
                        <small>${escapeHTML(
                formatTransactionDate(order.createdAt)
            )}</small>
                    </div>

                    <strong>${money(order.amount)}</strong>
                </div>
            `).join("")
            : '<div class="empty">No orders available.</div>';

    } catch (error) {
        $("orderHistory").innerHTML =
            '<div class="empty">Unable to load orders.</div>';

        console.warn("Orders loading failed:", error.message);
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
                pin,
                confirmPin
            })
        });

        if (result.success !== true) {
            throw new Error(
                result.message || "PIN setup failed."
            );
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
                currentPin,
                newPin
            })
        });

        if (result.success !== true) {
            throw new Error(
                result.message || "PIN update failed."
            );
        }

        $("oldPin").value = "";
        $("newPin").value = "";

        $("pinStatus").textContent =
            "PIN updated successfully.";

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
            email: currentUser.email
        }),
        width: 180,
        height: 180
    });

    $("qrUserName").textContent = currentUser.name;
    $("qrMobile").textContent =
        currentUser.mobile || "Not available";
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

    $("registerBtn").addEventListener("click", registerAccount);

    $("finishRegistrationBtn").addEventListener(
        "click",
        finishRegistration
    );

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

    $("dashboardShowBalance").addEventListener(
        "click", toggleBalance
    );

    $("walletShowBalance").addEventListener(
        "click", toggleBalance
    );

    $("checkBalanceBtn").addEventListener(
        "click", checkBalance
    );

    $("addMoneyBtn").addEventListener("click", addMoney);
    $("sendMoneyBtn").addEventListener("click", sendMoney);
    $("payOrderBtn").addEventListener("click", payOrder);

    $("setupPinBtn").addEventListener("click", setupPin);
    $("changePinBtn").addEventListener("click", changePin);

    $("searchTx").addEventListener("input", loadTransactions);
}

document.addEventListener("DOMContentLoaded", initializeApp);
