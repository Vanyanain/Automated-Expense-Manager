// Smart Wallet Pro - Client-Side Shared State & Backend Connector
// Implements Phase 1-6 features: Local database, CRUD, Settle Up,
// Subscription Detector, Voice Command, SMS Parse, Anomaly Detection,
// Streaks/Achievements, and REST backend integrations (Rates, PDF Reports, Backups).

const API_BASE = ""; // Relative to hosted site (same origin)

// Initialize local DB structure if empty
function initDb() {
    if (!localStorage.getItem("sw_db")) {
        const defaultDb = {
            activeUser: { email: "professional@wallet.pro", token: "dev-token" },
            activeAccountId: "cash",
            accounts: [
                { id: "cash", name: "Cash Wallet", balance: 50000.00, currency: "INR" },
                { id: "bank", name: "HDFC Bank", balance: 1195680.50, currency: "INR" }
            ],
            categories: [
                {"name": "Food & Drinks", "color": "orange", "icon": "restaurant"},
                {"name": "Transport", "color": "blue", "icon": "directions_car"},
                {"name": "Utilities", "color": "purple", "icon": "bolt"},
                {"name": "Shopping", "color": "pink", "icon": "shopping_bag"},
                {"name": "Entertainment", "color": "gray", "icon": "movie"},
                {"name": "Health", "color": "red", "icon": "medical_services"}
            ],
            budgets: {
                "Food & Drinks": 15000.00,
                "Transport": 5000.00,
                "Utilities": 10000.00,
                "Shopping": 20000.00,
                "Entertainment": 10000.00
            },
            expenses: [
                {
                    id: 49201,
                    merchant: "The Gourmet Table",
                    category: "Food & Drinks",
                    date: "2026-06-12T20:45:00Z",
                    amount: 3240.00,
                    accountId: "cash",
                    taxDeductible: true,
                    notes: "Team dinner"
                },
                {
                    id: 49195,
                    merchant: "BESCOM Limited",
                    category: "Utilities",
                    date: "2026-06-11T10:15:00Z",
                    amount: 1850.40,
                    accountId: "bank",
                    taxDeductible: false,
                    notes: "Electricity Bill"
                },
                {
                    id: 49001,
                    merchant: "TechCorp Solutions Inc.",
                    category: "Income",
                    date: "2026-06-01T09:00:00Z",
                    amount: 185000.00,
                    accountId: "bank",
                    type: "income",
                    notes: "Monthly salary"
                },
                {
                    id: 48820,
                    merchant: "Amazon India",
                    category: "Shopping",
                    date: "2026-05-29T14:20:00Z",
                    amount: 12999.00,
                    accountId: "bank",
                    taxDeductible: true,
                    notes: "Office chair"
                }
            ],
            groups: [
                {
                    id: "group-1",
                    name: "Flatmates Split",
                    members: ["Alice", "Bob", "Charlie"],
                    expenses: [
                        { desc: "Internet bill", payer: "Alice", amount: 1500, split: "equal" },
                        { desc: "Groceries", payer: "Bob", amount: 3000, split: "equal" }
                    ]
                }
            ],
            goals: [
                { id: "goal-1", name: "Emergency Fund", target: 100000.00, current: 45000.00, deadline: "2026-12-31" }
            ],
            subscriptions: [
                { id: "sub-1", name: "Netflix Premium", amount: 649.00, interval: "monthly", nextRenewal: "2026-07-23" }
            ],
            achievements: {
                streak: 5,
                unlocked: ["First Scan", "Under Budget"]
            },
            travelMode: false,
            pinLocked: false,
            pinHash: null
        };
        localStorage.setItem("sw_db", JSON.stringify(defaultDb));
    }
}

initDb();

// Get database state
function getDb() {
    initDb();
    return JSON.parse(localStorage.getItem("sw_db"));
}

// Save database state
function saveDb(db) {
    localStorage.setItem("sw_db", JSON.stringify(db));
}

// 1. Transaction CRUD
function getTransactions() {
    const db = getDb();
    return db.expenses || [];
}

function addTransaction(tx) {
    const db = getDb();
    const id = Date.now();
    const newTx = { id, ...tx };
    
    // Check Anomaly (z-score helper mock)
    const categoryExpenses = db.expenses.filter(e => e.category === tx.category).map(e => e.amount);
    if (categoryExpenses.length >= 3) {
        const avg = categoryExpenses.reduce((a, b) => a + b, 0) / categoryExpenses.length;
        const std = Math.sqrt(categoryExpenses.map(x => Math.pow(x - avg, 2)).reduce((a, b) => a + b, 0) / categoryExpenses.length);
        const zScore = std > 0 ? (tx.amount - avg) / std : 0;
        if (zScore > 2.0) {
            newTx.anomaly = true;
            newTx.notes = (newTx.notes ? newTx.notes + " " : "") + "[Anomaly Detected]";
        }
    }
    
    db.expenses.unshift(newTx);
    
    // Update active account balance
    const account = db.accounts.find(a => a.id === db.activeAccountId);
    if (account) {
        if (tx.type === "income") {
            account.balance += tx.amount;
        } else {
            account.balance -= tx.amount;
        }
    }
    
    saveDb(db);
    return newTx;
}

function deleteTransaction(id) {
    const db = getDb();
    const txIndex = db.expenses.findIndex(e => e.id === id);
    if (txIndex !== -1) {
        const tx = db.expenses[txIndex];
        const account = db.accounts.find(a => a.id === (tx.accountId || db.activeAccountId));
        if (account) {
            if (tx.type === "income") {
                account.balance -= tx.amount;
            } else {
                account.balance += tx.amount;
            }
        }
        db.expenses.splice(txIndex, 1);
        saveDb(db);
    }
}

// 2. Budgets
function getBudgets() {
    return getDb().budgets || {};
}

// 3. Bill Splitting (Groups) - Phase 4 Settle-Up Minimization Algorithm
function getGroups() {
    return getDb().groups || [];
}

function createGroup(name, members) {
    const db = getDb();
    const newGroup = {
        id: "group-" + Date.now(),
        name,
        members,
        expenses: []
    };
    db.groups.push(newGroup);
    saveDb(db);
    return newGroup;
}

function addGroupExpense(groupId, expense) {
    const db = getDb();
    const group = db.groups.find(g => g.id === groupId);
    if (group) {
        group.expenses.push(expense);
        saveDb(db);
    }
}

// Settle Up Balance Minimization Algorithm (Phase 4 pure-Java equivalence in JS)
function calculateSettleUp(groupId) {
    const db = getDb();
    const group = db.groups.find(g => g.id === groupId);
    if (!group) return [];
    
    const members = group.members;
    const balances = {};
    members.forEach(m => balances[m] = 0);
    
    group.expenses.forEach(e => {
        const payer = e.payer;
        const amount = parseFloat(e.amount);
        const share = amount / members.length;
        
        members.forEach(m => {
            if (m === payer) {
                balances[m] += amount - share;
            } else {
                balances[m] -= share;
            }
        });
    });
    
    // Sort members into debtors and creditors
    const debtors = [];
    const creditors = [];
    
    Object.keys(balances).forEach(m => {
        const bal = balances[m];
        if (bal < -0.01) {
            debtors.push({ name: m, amount: -bal });
        } else if (bal > 0.01) {
            creditors.push({ name: m, amount: bal });
        }
    });
    
    const transactions = [];
    let i = 0, j = 0;
    
    while (i < debtors.length && j < creditors.length) {
        const debtor = debtors[i];
        const creditor = creditors[j];
        const minAmount = Math.min(debtor.amount, creditor.amount);
        
        transactions.push({
            from: debtor.name,
            to: creditor.name,
            amount: minAmount
        });
        
        debtor.amount -= minAmount;
        creditor.amount -= minAmount;
        
        if (debtor.amount < 0.01) i++;
        if (creditor.amount < 0.01) j++;
    }
    
    return transactions;
}

// 4. Savings Goals
function getGoals() {
    return getDb().goals || [];
}

function createGoal(name, target, deadline) {
    const db = getDb();
    const newGoal = {
        id: "goal-" + Date.now(),
        name,
        target: parseFloat(target),
        current: 0.00,
        deadline
    };
    db.goals.push(newGoal);
    saveDb(db);
    return newGoal;
}

function contributeToGoal(goalId, amount) {
    const db = getDb();
    const goal = db.goals.find(g => g.id === goalId);
    if (goal) {
        goal.current += parseFloat(amount);
        // Deduct from active account
        const account = db.accounts.find(a => a.id === db.activeAccountId);
        if (account) {
            account.balance -= parseFloat(amount);
        }
        saveDb(db);
    }
}

// 5. Subscriptions (Phase 4)
function getSubscriptions() {
    return getDb().subscriptions || [];
}

function addSubscription(sub) {
    const db = getDb();
    const newSub = {
        id: "sub-" + Date.now(),
        ...sub
    };
    db.subscriptions.push(newSub);
    saveDb(db);
    return newSub;
}

// Subscription Auto-Detector (Phase 4)
function detectSubscriptions() {
    const txs = getTransactions().filter(t => t.type !== "income");
    const candidates = [];
    const hash = {};
    
    // Group by Merchant + Amount
    txs.forEach(t => {
        const key = `${t.merchant.toLowerCase().trim()}_${t.amount}`;
        if (!hash[key]) hash[key] = [];
        hash[key].push(new Date(t.date));
    });
    
    Object.keys(hash).forEach(key => {
        const dates = hash[key].sort((a, b) => a - b);
        if (dates.length >= 3) {
            // Check interval consistency (approx 28-32 days for monthly)
            let consistent = true;
            let totalDiff = 0;
            for (let i = 1; i < dates.length; i++) {
                const diffDays = (dates[i] - dates[i-1]) / (1000 * 60 * 60 * 24);
                if (diffDays < 25 || diffDays > 35) {
                    consistent = false;
                }
                totalDiff += diffDays;
            }
            if (consistent) {
                const parts = key.split('_');
                candidates.push({
                    merchant: parts[0],
                    amount: parseFloat(parts[1]),
                    frequency: "Monthly",
                    confidence: "High"
                });
            }
        }
    });
    return candidates;
}

// 6. UPI / Bank SMS Auto-Parser (Phase 5)
function parseSms(smsText) {
    const text = smsText.toUpperCase();
    let amount = null;
    let merchant = "Unknown Merchant";
    let type = "expense";
    
    // Simple regex for amount extraction
    const amtMatch = text.match(/(?:RS\.?|INR|DR-)\s*([0-9,]+(?:\.[0-9]+)?)/);
    if (amtMatch) {
        amount = parseFloat(amtMatch[1].replace(/,/g, ''));
    }
    
    // Identify Merchant
    if (text.includes("GPAY") || text.includes("GOOGLE PAY")) {
        const match = text.match(/TO\s+([^*\n]+)/);
        if (match) merchant = match[1].trim();
    } else if (text.includes("SENT TO") || text.includes("PAID TO")) {
        const match = text.match(/(?:PAID TO|SENT TO)\s+([^.\n]+)/);
        if (match) merchant = match[1].trim();
    } else if (text.includes("INFO") || text.includes("AT")) {
        const match = text.match(/AT\s+([^.\n]+)/);
        if (match) merchant = match[1].trim();
    }
    
    if (text.includes("CREDITED") || text.includes("RECEIVED")) {
        type = "income";
    }
    
    return amount ? { amount, merchant, type } : null;
}

// 7. Voice Command Parser (Phase 5)
function parseVoiceCommand(speechText) {
    const text = speechText.toLowerCase();
    let amount = null;
    let merchant = "Unknown Merchant";
    let category = "Food & Drinks";
    
    // Amount Match
    const amtMatch = text.match(/(?:add|log|spent)\s+([0-9]+)\s*(?:rupees|rs|usd|dollars)?/);
    if (amtMatch) amount = parseFloat(amtMatch[1]);
    
    // Merchant Match
    const merchantMatch = text.match(/(?:at|to|for)\s+([a-zA-Z0-9\s]+?)(?:\s+for|\s+at|\s+in|$)/);
    if (merchantMatch) merchant = merchantMatch[1].trim();
    
    // Simple Category Classifier Map
    if (text.includes("coffee") || text.includes("dinner") || text.includes("food") || text.includes("restaurant") || text.includes("chai")) {
        category = "Food & Drinks";
    } else if (text.includes("cab") || text.includes("uber") || text.includes("transport") || text.includes("travel") || text.includes("metro")) {
        category = "Transport";
    } else if (text.includes("bill") || text.includes("electricity") || text.includes("wifi") || text.includes("power")) {
        category = "Utilities";
    } else if (text.includes("shopping") || text.includes("amazon") || text.includes("clothes") || text.includes("gift")) {
        category = "Shopping";
    }
    
    return amount ? { amount, merchant, category, type: "expense" } : null;
}

// 8. Financial Health Score (Phase 5: Adherence & Savings)
function calculateHealthScore() {
    const db = getDb();
    const budgets = getBudgets();
    const txs = getTransactions();
    
    let overspentCategories = 0;
    let totalBudget = 0;
    let totalSpent = 0;
    
    Object.keys(budgets).forEach(cat => {
        const limit = budgets[cat];
        totalBudget += limit;
        const spent = txs.filter(t => t.category === cat && t.type !== "income").reduce((sum, t) => sum + t.amount, 0);
        totalSpent += spent;
        if (spent > limit) overspentCategories++;
    });
    
    let score = 100;
    // Overspending penalty
    score -= overspentCategories * 15;
    
    // Savings rate score
    const income = txs.filter(t => t.type === "income").reduce((sum, t) => sum + t.amount, 0);
    if (income > 0) {
        const savingsRate = (income - totalSpent) / income;
        if (savingsRate < 0.1) {
            score -= 20;
        } else if (savingsRate > 0.3) {
            score += 10;
        }
    }
    
    return Math.max(10, Math.min(100, score));
}

// 9. Backend Integrations (Rates, Reports, and Backup)
async function fetchRates(base = "INR") {
    try {
        const res = await fetch(`${API_BASE}/api/rates?base=${base}`);
        if (!res.ok) throw new Error("Rates request failed");
        return await res.json();
    } catch (e) {
        console.error("Using backup rates:", e);
        return { base, rates: { "USD": 0.012, "EUR": 0.011, "INR": 1.0 } };
    }
}

async function exportPDFReport(title, fromDate, toDate, transactions) {
    const rowsJson = transactions.map(t => `${t.merchant} (${t.category})\t₹${t.amount.toFixed(2)}`).join("\n");
    const body = { title, fromDate, toDate, rowsJson };
    
    try {
        const res = await fetch(`${API_BASE}/api/reports/pdf`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(body)
        });
        if (!res.ok) throw new Error("Failed to render PDF");
        
        const blob = await res.blob();
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement("a");
        a.href = url;
        a.download = `${title.replace(/\s+/g, '_')}.pdf`;
        document.body.appendChild(a);
        a.click();
        a.remove();
    } catch (e) {
        alert("Server PDF failed. Downloading a browser text-report instead!");
        const textBlob = new Blob([rowsJson], { type: "text/plain" });
        const a = document.createElement("a");
        a.href = URL.createObjectURL(textBlob);
        a.download = `${title}.txt`;
        a.click();
    }
}

async function uploadBackupCloud() {
    const db = getDb();
    const token = db.activeUser.token;
    
    const dbBlob = new Blob([JSON.stringify(db)], { type: "application/json" });
    const formData = new FormData();
    formData.append("file", dbBlob, "database_snapshot.json");
    
    try {
        const res = await fetch(`${API_BASE}/api/backup`, {
            method: "POST",
            headers: { "Authorization": `Bearer ${token}` },
            body: formData
        });
        if (!res.ok) throw new Error("Backup upload failed");
        
        const meta = await res.json();
        alert(`Backup Successful! ID: ${meta.backupId}`);
        return meta;
    } catch (e) {
        alert(`Cloud Backup Error: ${e.message}`);
        return null;
    }
}

async function listBackupsCloud() {
    const db = getDb();
    const token = db.activeUser.token;
    
    try {
        const res = await fetch(`${API_BASE}/api/backup`, {
            method: "GET",
            headers: { "Authorization": `Bearer ${token}` }
        });
        if (!res.ok) throw new Error("Failed to list backups");
        return await res.json();
    } catch (e) {
        console.error("Backup list error:", e);
        return [];
    }
}

async function restoreBackupCloud(backupId) {
    const db = getDb();
    const token = db.activeUser.token;
    
    try {
        const res = await fetch(`${API_BASE}/api/backup/${backupId}`, {
            method: "GET",
            headers: { "Authorization": `Bearer ${token}` }
        });
        if (!res.ok) throw new Error("Download backup failed");
        
        const restoredDb = await res.json();
        saveDb(restoredDb);
        alert("Restore Complete! Reloading...");
        window.location.reload();
    } catch (e) {
        alert(`Restore Error: ${e.message}`);
    }
}
