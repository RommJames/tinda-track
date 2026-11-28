# TindaTrack: A Sari-Sari Store POS and Utang Tracker

**CS203 – Object Oriented Programming Project**
**Group:** Utang Ina — Romm James Cuya, Christian Bernabe

TindaTrack is a desktop Java (Swing) application that replaces the sari-sari store
notebook. It handles selling, inventory, and customer credit (utang) in one place.
It runs fully offline. All data is saved in a local file, so no database server
and no internet are needed.


## Screenshots

| Point of Sale | Customers & Utang |
|---|---|
| ![Point of Sale](docs/screenshots/point-of-sale.png) | ![Customers and Utang](docs/screenshots/customers-utang.png) |

## Project documents

| Document | Description |
|---|---|
| [Project Proposal](docs/Project_Proposal.pdf) | Midterm proposal: description, goals, target clients, scope |
| [Documentation](docs/TindaTrack_Documentation.pdf) | Full documentation with flowcharts, user manual, source code and references |
| [User Manual](docs/TindaTrack_User_Manual.pdf) | Step-by-step guide for store owners and staff |
| [Presentation Slides](https://canva.link/jo5zpi9a0z6ezom) | Slide deck used in the project presentation (Canva) |

---

## Requirements

- **Java 8 or newer** (JRE is enough to run the jar; a JDK is needed to build)
- Any OS: Windows, macOS, or Linux

## How to run

**Option A: Just run it**
Double-click `TindaTrack.jar`, or run `run.bat` (Windows) / `./run.sh` (macOS/Linux).

**Option B: NetBeans / IntelliJ IDEA / Eclipse**
Open the `TindaTrack` folder as a project. It is a standard Maven project (`pom.xml`).
Then run `tindatrack.Main`.

**Option C: Command line**
```
build.bat        (Windows)
./build.sh       (macOS / Linux)
java -jar TindaTrack.jar
```

## Default accounts

| Role  | Username | Password |
|-------|----------|----------|
| Owner | owner    | admin123 |
| Staff | staff    | staff123 |

Change these passwords from the **Change Password** button, or the **Admin** tab.

On the first run, the app creates sample products, customers, and two weeks of
sales so every screen has data to show. To start with a blank store, delete the
sample items, or delete the `data` folder and let it be recreated.

---

## Features

| Feature | What it does |
|---|---|
| **Login & roles** | Owner has full access. Staff can only sell, add customers, and record utang payments. Passwords are stored as salted SHA-256 hashes. |
| **Point of Sale** | Search products, add to cart (Enter or double-click), remove items, see the total. Pay by **Cash** (computes change) or **Utang** (charges the customer). |
| **Receipts** | Shown after every sale. Can be saved as a .txt file or printed. |
| **Products & Inventory** | Add, edit, delete, and search products. Restock items. Stock goes down automatically after each sale. Low-stock items are highlighted in red, and an alert shows when the owner logs in. |
| **Customers & Utang** | Customer list with credit limits and balances. Full ledger per customer with a running balance. Record partial or full payments. Print a statement of account. Customers with no payment in 30+ days are flagged **OVERDUE** (orange). Sales that go over the credit limit are blocked. |
| **Reports** | Daily or monthly: total sales, cash vs. utang sales, utang payments received, number of transactions, top-selling products, and the list of customers with unpaid utang. Can be printed or saved. |
| **Admin** | Edit store name and address (shown on receipts). Add users, reset passwords, delete users. |
| **Local data** | Saved automatically to `data/tindatrack.dat` after every change. A backup copy (`tindatrack.dat.bak`) is kept. |

---

## Project structure

```
src/main/java/tindatrack/
├── Main.java                  Starts the app
├── model/                     The store's real-world objects
│   ├── User.java              (abstract) base for all accounts
│   ├── Owner.java, Staff.java Roles with different permissions
│   ├── Product.java           Item with price, stock, reorder level
│   ├── Customer.java          Customer with utang ledger and credit limit
│   ├── CreditTransaction.java (abstract) one ledger line
│   ├── Charge.java            Utang (adds to balance)
│   ├── Payment.java           Payment (reduces balance)
│   ├── Cart.java              Items being bought
│   ├── Sale.java, SaleItem.java  A completed transaction
├── payment/
│   ├── PaymentMethod.java     (interface) how a sale is paid
│   ├── CashPayment.java       Cash, with change
│   └── CreditPayment.java     Utang, with credit-limit check
├── exception/                 Custom exceptions for business rules
├── service/StoreService.java  Business logic and permission checks
├── data/                      Saving/loading the local file + sample data
├── report/                    Sales report, receipts, statements
├── ui/                        All Swing screens and dialogs
└── util/                      Money, dates, password hashing, text helpers
```

## OOP concepts used

| Concept | Where |
|---|---|
| **Encapsulation** | All fields are `private`. Setters validate input, e.g. `Product.setPrice()` rejects zero or negative prices, and `Product.deductStock()` refuses to go below zero. A customer's ledger can only change through `charge()` and `pay()`. |
| **Inheritance** | `Owner` and `Staff` extend `User`. `Charge` and `Payment` extend `CreditTransaction`. Custom exceptions extend `StoreException`. Every screen extends a Swing class (`JPanel`, `JFrame`, `JDialog`). |
| **Polymorphism** | `StoreService.checkout()` accepts any `PaymentMethod`, so cash and utang go through the same code. `user.canManageProducts()` returns a different answer for Owner and Staff. `t.getSignedAmount()` adds for a Charge and subtracts for a Payment. |
| **Abstraction** | `User` and `CreditTransaction` are abstract classes. `PaymentMethod` and `Refreshable` are interfaces. The UI only talks to `StoreService`, never to the data file directly. |
| **Exception handling** | `InsufficientStockException`, `PaymentException`, and `CreditLimitExceededException` carry clear messages that the GUI shows to the user. |
| **Collections & file I/O** | `ArrayList`, `Map`, sorting with `Comparator`, and object serialization to a local file. |

## Out of scope

As stated in the proposal: barcode scanners, receipt printer hardware, GCash/Maya,
SMS reminders, multiple branches or cloud sync, and BIR-accredited official receipts.
