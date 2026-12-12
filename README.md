# Smart_Inventory_Project_pulse
A full-stack inventory management and demand forecasting web application built using Core Java, JDBC, MySQL, HTML5, CSS3, and Vanilla JavaScript.

I built this project to solve a common limitation in basic CRUD inventory systems: while they tell you how many units are currently sitting in a warehouse, they don't warn you when a product is suddenly selling faster than usual or tell you when to reorder before running out of stock.

What It Does

Forecasts Upcoming Demand: Reads 14 days of historical sales data from MySQL and uses Holt’s Double Exponential Smoothing in Java to estimate demand for the next 7 days while accounting for upward or downward sales trends.

Calculates Dynamic Reorder Points (ROP): Combines each product's daily burn rate, supplier delivery lead time, and a 95% service-level safety stock buffer to flag CRITICAL, LOW_STOCK, OPTIMAL, and OVERSTOCK items automatically.

Prevents Overselling with ACID Transactions: Every sale is processed inside a manual JDBC transaction (setAutoCommit(false)) using SELECT ... FOR UPDATE row-level locking so concurrent checkouts cannot push inventory counts below zero.

Zero-Framework REST Backend: Uses Java's built-in com.sun.net.httpserver.HttpServer to serve the frontend UI and JSON endpoints (/api/products, /api/sales, /api/restock) with zero external framework overhead.

Interactive Analytics Dashboard: Displays real-time valuation metrics, a custom HTML5 Canvas forecast chart comparing 14-day sales history against 7-day projections, and instant sale/restock workflows.

Tech Stack

Backend: Core Java (JDK 17+), com.sun.net.httpserver.HttpServer, JDBC

Database: MySQL 8.x (PreparedStatement, Foreign Keys, ACID Transactions)

Frontend: HTML5, CSS3, Vanilla JavaScript, HTML5 Canvas API

Project Structure

SmartInventoryAI/
├── database/
│   └── schema.sql                 # MySQL tables & 14-day historical seed data
├── lib/
│   └── mysql-connector-j.jar      # MySQL JDBC Driver (add locally)
├── src/
│   └── com/inventory/
│       ├── Main.java              # Embedded HTTP server & REST API handlers
│       ├── ai/
│       │   └── DemandForecaster.java  # Holt's smoothing, safety stock & ROP logic
│       ├── dao/
│       │   └── InventoryDAO.java  # JDBC queries & transaction management
│       ├── db/
│       │   └── DBConnection.java  # MySQL connection configuration
│       └── model/
│           └── Product.java       # Product & forecast data model
└── web/
    ├── index.html                 # Dashboard layout & modals
    ├── style.css                  # Responsive dark-mode UI styling
    └── app.js                     # REST API calls & Canvas chart rendering


How to Run Locally

1. Prerequisites

Java Development Kit (JDK 17 or higher)

MySQL Server (8.0+)

MySQL Connector/J .jar placed inside the lib/ folder

2. Set Up the Database

Open MySQL Workbench or your MySQL terminal and run the schema script:

SOURCE database/schema.sql;


This creates smart_inventory_db along with sample suppliers, products, and 14 days of sales history.

3. Update Database Credentials

Open src/com/inventory/db/DBConnection.java and update USER and PASSWORD to match your local MySQL setup.

4. Compile & Start the Server

From the root SmartInventoryAI/ directory:

Windows (PowerShell / CMD):

mkdir out
javac -cp "lib/*" -d out src/com/inventory/db/*.java src/com/inventory/model/*.java src/com/inventory/ai/*.java src/com/inventory/dao/*.java src/com/inventory/Main.java
java -cp "out;lib/*" com.inventory.Main


macOS / Linux:

mkdir -p out
javac -cp "lib/*" -d out src/com/inventory/db/*.java src/com/inventory/model/*.java src/com/inventory/ai/*.java src/com/inventory/dao/*.java src/com/inventory/Main.java
java -cp "out:lib/*" com.inventory.Main


5. Open the Application

Visit http://localhost:8080 in your browser.

Future Improvements

Replace per-request JDBC connections with HikariCP connection pooling for higher throughput.

Add role-based authentication for warehouse staff vs. procurement managers.

Support automated CSV export for purchase orders generated from reorder alerts.
