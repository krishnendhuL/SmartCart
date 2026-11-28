# SmartCart — Desktop Shopping Application

A college microproject desktop e-commerce application built with **Java Swing**, **Java AWT**, **JDBC**, and **MySQL**.

---

## 🎯 Key Differentiating Features
1. **Budget Guardian** — Warns the user when their cart total approaches or exceeds their shopping budget in Indian Rupees (₹).
2. **Smart Alternative Finder** — Suggests cheaper, in-stock alternatives from MySQL when the budget is exceeded.
3. **Duplicate Purchase Detector** — Alerts the user when an item is already present in the cart, preventing duplicate rows while allowing quantity increases.
4. **Price Transparency Checker** — Explicitly details base price, product discounts, coupon codes, taxes, delivery charges, and final payable amount.

---

## 🏗️ Project Architecture & Directory Structure

```text
SmartCart/
├── database/
│   └── smartcart.sql                 # MySQL schema & realistic sample seed data
├── lib/
│   └── mysql-connector-j-8.3.0.jar   # Official MySQL JDBC Driver
├── bin/                              # Compiled .class binaries
├── src/
│   └── com/smartcart/
│       ├── Main.java                 # Entry point (macOS Look & Feel, startup diagnostics)
│       ├── config/
│       │   └── DatabaseConnection.java # Connection factory (env var credential resolution)
│       ├── model/
│       │   ├── Category.java         # Category POJO
│       │   ├── Product.java          # Product POJO (Indian Rupee ₹ formatting, pricing, stock)
│       │   └── CartItem.java         # Cart item model (product link, unit price, line total)
│       ├── dao/
│       │   ├── ProductDAO.java       # Product queries, search & cheaper alternatives via PreparedStatements
│       │   ├── CartDAO.java          # Cart persistence, updates, line totals & stock checks
│       │   └── UserDAO.java          # User budget persistence in MySQL 'users' table
│       ├── service/
│       │   └── BudgetGuardianService.java # Business logic: thresholds, warnings, validation & alternatives
│       ├── util/
│       │   ├── SessionManager.java   # Active user session (John Student, ID 2, budget ₹150.00)
│       │   └── UITheme.java          # Indian Rupee (₹) formatting, colors & fonts for Retina displays
│       └── view/
│           ├── ProductCardPanel.java # Product card with stock badges & "Add to Cart" button
│           ├── ProductCatalogueFrame.java # Main shopping window with search, filters & cart badge
│           ├── CartDialog.java       # Shopping Cart window with line items & alternative cards
│           └── BudgetGuardianPanel.java # Visual budget dashboard with metrics & dynamic progress bar
├── compile.sh                        # One-click build script for macOS
├── run.sh                            # One-click launch script for macOS
└── README.md
```

---

## 🛠️ Stage 1: Database Setup Guide (macOS & MySQL Workbench)

### Prerequisites
1. **MySQL Server** installed and running.
   - If installed via Homebrew:
     ```bash
     brew services start mysql
     ```
   - If installed via official DMG package:
     Open **System Settings** $\rightarrow$ scroll to **MySQL** at the bottom $\rightarrow$ click **Start MySQL Server**.
2. **MySQL Workbench** installed (from [dev.mysql.com/downloads/workbench](https://dev.mysql.com/downloads/workbench/)).

### Step 1: Open MySQL Workbench and Connect
1. Launch **MySQL Workbench** (`Cmd + Space` $\rightarrow$ search `MySQL Workbench`).
2. Click on your local connection (**Local Instance 3306**, Host: `127.0.0.1`, Port: `3306`, User: `root`).
3. Enter your MySQL root password when prompted.

### Step 2: Open and Run the Database Script
1. Press `Cmd + O` (or **File** $\rightarrow$ **Open SQL Script...**).
2. Open `database/smartcart.sql` from the `SmartCart` folder.
3. Click the **Execute (Lightning Bolt ⚡️)** icon on the toolbar (or press `Cmd + Shift + Enter`).
4. Ensure the **Action Output** shows green checkmarks.

### Step 3: Verify Tables and Seed Data
In a query tab (`Cmd + T`), run:
```sql
USE smartcart_db;
SELECT id, name, price, discount_percent, stock_quantity FROM products;
SELECT * FROM users;
SELECT * FROM cart_items;
```

---

## 🚀 Compiling & Running on macOS (Apple Silicon)

### Step 1: Set the MySQL Password Environment Variable
To ensure database credentials are never hardcoded into source code, SmartCart reads the password from the `SMARTCART_DB_PASSWORD` environment variable.

Open your **Terminal** and export your MySQL root password (replace `your_root_password` with your actual password):

```bash
export SMARTCART_DB_PASSWORD="your_root_password"
```

*(If your local MySQL root user has no password set, you can leave it blank and proceed).*

### Step 2: Compile the Application
Ensure you are in the `SmartCart` root directory:

```bash
cd ~/Documents/SmartCart
./compile.sh
```

**Alternative manual `javac` command:**
```bash
mkdir -p bin
javac -d bin -cp "lib/*" \
    src/com/smartcart/*.java \
    src/com/smartcart/config/*.java \
    src/com/smartcart/model/*.java \
    src/com/smartcart/dao/*.java \
    src/com/smartcart/service/*.java \
    src/com/smartcart/util/*.java \
    src/com/smartcart/view/*.java
```

### Step 3: Run the Application
Execute the runner script:

```bash
./run.sh
```

**Alternative manual `java` command:**
```bash
java -cp "bin:lib/*" com.smartcart.Main
```

---

## 🛡️ How to Test the Budget Guardian & Smart Alternatives

The **Budget Guardian** monitors your shopping spending in real time using Indian Rupees (₹), issues proactive warnings, and suggests cheaper alternatives when you overspend.

### 1. Visual Dashboard Overview
* Click the **"🛒 Cart (2) • ₹88.68"** button in the top navigation bar.
* At the top of the shopping cart window, observe the **🛡️ Budget Guardian** dashboard:
  - **TOTAL BUDGET**: `₹150.00` (pre-seeded from MySQL `users.monthly_budget`)
  - **CART SUBTOTAL**: `₹88.68`
  - **REMAINING BUDGET**: `₹61.32`
  - **BUDGET USED**: `59.1%`
  - **Dynamic Progress Bar**: Filled to `59.1%` in **Emerald Green**.
  - **Status Pill Badge**: `🟢 Within Budget`
  - **Status Banner**: *"🟢 Safe Spending: You have used 59.1% of your budget (₹61.32 remaining)."*

### 2. Updating the Budget (with Input Validation)
* Click the **"✏️ Edit"** button in the **TOTAL BUDGET** card.
* **Test Invalid Non-Numeric Input**:
  - Enter `"abc"` and click OK.
  - Notice the alert: *"Invalid format. Please enter a valid numerical amount (e.g., 250.00)."*
* **Test Negative Amount**:
  - Enter `"-50"` and click OK.
  - Notice the alert: *"Budget cannot be negative. Please enter an amount greater than or equal to ₹0."*
* **Test Valid Update**:
  - Enter `"200"` (or `"₹200.00"`) and click OK.
  - Notice all metrics recalculate instantly:
    - Budget becomes `₹200.00`
    - Remaining budget updates to `₹111.32`
    - Percentage updates to `44.3%`
  - This change is immediately saved to the MySQL `users` table via `UserDAO`.

### 3. Testing the 80% Threshold Warning
* Click **"✏️ Edit"** and set the budget to `100` (`₹100.00`).
* Since the cart subtotal is `₹88.68`:
  - **Budget Used**: `88.7%`
  - **Progress Bar**: Changes to **Warning Amber**.
  - **Status Pill Badge**: Changes to **`⚠️ Approaching Limit`** in amber.
  - **Alert Banner**: Displays:
    > *"⚠️ Budget Warning: You have used 88.7% of your budget! Only ₹11.32 remaining."*

### 4. Testing the Overspending Alert & Smart Alternative Finder
* Click **"✏️ Edit"** and set the budget to `70` (`₹70.00`).
* Since `₹88.68 > ₹70.00`:
  - **Metric 3**: Label switches to **`EXCEEDED BY`** showing `₹18.68` in bold red.
  - **Progress Bar**: Turns **Bright Red** (100% full).
  - **Status Pill Badge**: Switches to **`🚨 Over Budget`** in red.
  - **Alert Banner**: Displays:
    > *"🚨 Overspending Alert: Your cart subtotal (₹88.68) exceeds your budget (₹70.00) by ₹18.68! Consider the cheaper alternatives below."*
* **Smart Alternative Recommendations Activate**:
  - A dedicated recommendation card appears right below the Budget Guardian dashboard:
    > *"💡 Smart Alternative Finder — Cheaper Options to Stay Within Budget"*
  - Displays cheaper in-stock alternatives from MySQL for the items in your cart (e.g., `JBL Tune 510BT Wireless` or `Sony MDR-ZX110 Wired Stereo Headphones` as cheaper alternatives to `Anker Soundcore Life Q30`).
  - Displays product name, category, in-stock availability, price, and the exact savings:
    > *"Save ₹53.00!"*

### 5. Adding a Suggested Alternative to the Cart
* Click the blue **"+ Add Alternative"** button on the suggested cheaper item.
* Notice:
  - The alternative item is added to the cart in MySQL.
  - An informative dialog confirms: *"Added '...' to your cart! Cart subtotal and budget updated."*
  - The cart reloads immediately with the new item, updating the subtotal and budget metrics.

### 6. Immediate Real-Time Updates on Quantity Changes
* Click **`[+]`** or **`[−]`** on any cart item:
  - The subtotal recalculates instantly.
  - The Budget Guardian progress bar, remaining budget, %, and status banners update in real time without reloading the dialog.
* Click **`[✕]`** to remove an expensive item:
  - The subtotal drops back below the budget limit.
  - The overspending alert immediately transitions back to the green **"Within Budget"** safe state!

### 7. Persistence Across App Restarts
* Change your budget to `350.00`.
* Close the application completely.
* Relaunch with `./run.sh`.
* Open the cart:
  - The Budget Guardian immediately displays `TOTAL BUDGET: ₹350.00` loaded directly from the MySQL database!

---

## 🛒 How to Test the Shopping Cart Feature
1. **Persistent Cart on Startup**: Automatically loads customer session (**John Student**, `user_id = 2`) with items pre-seeded in MySQL `cart_items`.
2. **Adding Products**: Click **"🛒 Add to Cart"** on any product card in the catalogue.
3. **Out-of-Stock Check**: `Dell UltraSharp 4K Monitor` ($0$ stock) shows disabled button labeled `"Out of Stock"`.
4. **Duplicate Purchase Detector**: Adding an item already in the cart prompts to increment quantity instead of creating duplicate database rows.
5. **Adjusting Quantities**: Use `[+]` and `[−]` buttons with stock boundary enforcement.
6. **Removing Items & Clear Cart**: Dedicated `[✕]` and "Clear Cart" buttons with user confirmation.

---

## 🔍 How to Test the Product Catalogue
1. **Search by Keyword**: Type `"Headphones"` in the search box and click **Search** (or press `Enter`). Only headphones will display.
2. **Category Filter**: Select `"Computers & Accessories"` from the dropdown to view only computer gear.
3. **Reset Filter**: Click **Reset** to restore the full product catalog.
4. **Database Diagnostics**: If MySQL is stopped or the password is wrong, the catalogue displays a troubleshooting card with steps to resolve.

---

## 🎓 College Viva Talking Points
* **How is the Budget Guardian architected?**
  Following the **3-Tier Architecture**, business logic calculations (threshold checks, percentages, overspent amounts, and input validation) are encapsulated in `BudgetGuardianService.java`. Database persistence is handled by `UserDAO.java`, completely decoupling calculations from the Swing GUI (`BudgetGuardianPanel.java`).
* **How does the Smart Alternative Finder select suggestions?**
  When the cart exceeds the user's budget, `ProductDAO.findCheaperAlternatives()` executes a parameterized SQL query that filters for items with `stock_quantity > 0`, `is_active = TRUE`, and an effective discounted price `(price - (price * discount_percent / 100.0)) < originalProductEffectivePrice`. It prioritizes items within the same category before searching other categories.
* **Why use Indian Rupee (₹) formatting consistently?**
  Currency formatting is standardized through `UITheme.formatRupees(double amount)` using `DecimalFormat("₹#,##0.00")`. This ensures uniform presentation across product cards, cart items, line totals, subtotals, and budget alerts.
* **How does input validation protect against crashes?**
  `BudgetGuardianService.validateBudgetInput()` scrubs currency symbols and commas, checks for negative numbers and non-numeric characters, and returns a structured `ValidationResult`. This ensures the application never crashes on invalid user input and provides helpful feedback dialogs.
