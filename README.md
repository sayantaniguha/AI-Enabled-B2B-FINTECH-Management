# 🌐 AI-Enabled FinTech B2B Invoice Management Application

[![CI](https://github.com/sayantaniguha/AI-Enabled-B2B-FINTECH-Management/actions/workflows/ci.yml/badge.svg)](https://github.com/sayantaniguha/AI-Enabled-B2B-FINTECH-Management/actions/workflows/ci.yml)

**🔗 Live demo: [sayantaniguha-invoices.onrender.com](https://sayantaniguha-invoices.onrender.com)**: runs on free hosting, so the first visit after a quiet spell takes about a minute while the servers wake up. Changes made in the demo reset when it restarts.

---
## 📇 Description

An AI-enabled FinTech B2B Invoice Management System, integrated with Machine Learning, React and Java (JDBC) Servlets. It has four parts that work together:

- **A Machine Learning model** (Python, scikit-learn) that predicts when each invoice will actually be paid.
- **A Flask service** that serves the model to the app.
- **A Java Servlet REST API** (JDBC with MySQL) that stores and serves the invoices.
- **A React dashboard** where an accounts-receivable team views, searches, edits and analyses invoices, and runs predictions.

---
## 🗒️ Introduction to B2B Operations

The B2B (business-to-business) world works differently from the B2C (business-to-consumer) or C2C (consumer-to-consumer) world: businesses work with other businesses **on credit**. When a buyer business orders goods from a seller business, the seller issues an **invoice**. The invoice describes the goods purchased and says **when it should be paid**. The money the seller is owed is known in accounting as **Accounts Receivable**.

A few terms used throughout this project:

| Term | Meaning |
|---|---|
| **Payment terms** | The agreed time the buyer has to pay, stored as a code such as `NAH4` |
| **Due date** | The last day to pay without being late (`due_in_date`) |
| **Clear date** | The date the invoice was actually paid (`clear_date`). Empty while the invoice is still unpaid |
| **Delay** | Clear date minus due date: positive means paid late, negative means paid early |
| **Aging bucket** | A group based on how late an invoice is: *On time*, *1-15*, *16-30*, *31-45*, *46-60* or *Greater than 60* days late |

---
## ❓ Problem Statement

- In an ideal world, the buyer business pays back within the agreed time (the **payment term**). In the real world, buyers often don't pay within that time frame, and this is where the **Accounts Receivable department** comes into the picture.
- Every business has a dedicated Accounts Receivable team that collects and tracks invoice payments. It is responsible for:
    - Collecting payments from customers for their past-due invoices.
    - Sending reminders and follow-ups to customers for payments to be made.
    - Looking after the entire process of getting the cash inflow.
    - Helping the company get paid for the products and services it supplied.
- **Goal 1:** build a Machine Learning model that predicts the payment date of an invoice when it is created in the system, and from it the invoice's aging bucket, so the team knows early which invoices to chase.
- **Goal 2:** build a full-stack Invoice Management Application where the team can view, search, add, edit, delete and analyse invoices, and get predictions with one click.

---
## 📊 Diagram

```mermaid
flowchart LR
    CSV[("dataset.csv<br/>50,000 invoices")]

    subgraph training["Training (run once, or to retrain)"]
        NB["Jupyter notebook"]
        MODEL[["payment_delay_model.joblib<br/>model + customer history"]]
    end

    subgraph app["The app"]
        UI["React dashboard<br/>(Vite, MUI)"]
        API["Java Servlet API<br/>(Tomcat 10.1+)"]
        DB[("MySQL 8")]
        ML["Flask prediction API"]
        FEAT{{"features.py<br/>shared feature code"}}
    end

    CSV --> NB
    CSV -- "build_seed.py" --> DB
    NB -- "trains and saves" --> MODEL
    MODEL -. "loaded at startup" .-> ML
    NB -. "imports" .-> FEAT
    ML -. "imports" .-> FEAT

    UI -- "load, search,<br/>add, edit, delete" --> API
    UI -- "Predict:<br/>selected invoices" --> ML
    UI -- "save predicted<br/>date + bucket" --> API
    API -- "JDBC via HikariCP" --> DB
```

### How it works

**Before the app runs:** the Jupyter notebook trains the model on past invoices and saves it, together with every customer's payment history, to `server/Flask/model/payment_delay_model.joblib`. The Flask API loads that file when it starts (see [The Machine Learning Model](#-the-machine-learning-model)).

**Using the app:**

1. The dashboard asks the Servlet API for one page of invoices. The API reads them from MySQL and returns JSON.
2. The user selects invoices and clicks **Predict**. The dashboard sends those invoice rows to the Flask API.
3. The Flask API cleans each invoice and builds its features with the same code the notebook used ([`server/Flask/features.py`](server/Flask/features.py)), so training and the live app always prepare data identically. It looks up the customer's payment history, predicts the delay, and returns the predicted payment date (due date + predicted delay) and the aging bucket.
4. The dashboard saves each prediction through the Servlet API, which stores it in MySQL, and the grid refreshes to show it.
5. Adding, editing, deleting, searching and the analytics view all go through the Servlet API in the same way.

---
## :fire: Features

- **One-click predictions:** select invoices and get each one's predicted payment date and aging bucket.
- **A Receivables Dashboard** to view the data in a grid, with dates and amounts formatted for reading.
- **ADD, EDIT and DELETE** functionality, with validation in both the browser and the server and a confirmation step before deleting (deleted invoices are hidden, not erased).
- **Easy navigation** through server-side pagination, with a choice of 10, 25 or 50 rows per page.
- **Sorting** on every column, a **customer search** box, and an **Advanced Search** (document id, invoice id, customer number, business year) with removable filter chips.
- **Analytics View:** total open amount and number of customers per business code, and invoices per currency, filterable by clear, due and baseline date ranges.
- **Light and dark mode**, layouts that work on a phone, and clear messages when a server can't be reached.

---
## :bulb: Technologies Used

### Machine Learning

- **Python**
- **Pandas**
- **NumPy**
- **Matplotlib**
- **Seaborn**
- **Scikit-learn**
- **XGBoost**
- **Joblib** (saving the trained model)

### Model Serving

- **Flask**
- **Flask-CORS**

### Frontend

- **React JS** (React 19)
- **Material UI** (MUI 7)
- **Vite**

### Backend

- **Java** (17 or newer)
- **Jakarta Servlets**
- **JDBC** (with the HikariCP connection pool)
- **Gson**
- **MySQL**

### Testing

- **JUnit 5**
- **pytest**
- **Vitest** and **React Testing Library**
- **ESLint**
- **GitHub Actions**

### Tools

- **Apache Tomcat** (10.1 or newer)
- **Maven** (Java build)
- **npm** (frontend build)
- **Jupyter Notebook** or **VS Code**
- **Docker** and **Docker Compose**
- **Render** (live demo hosting)
- **Git** and **GitHub**

---
## :iphone: Screenshots

**Data Load**: the invoice grid, with 48,839 invoices loaded

![Data Load](docs/images/dashboard.png)

**Predictions**: after selecting two unpaid invoices and clicking Predict, their predicted payment date and aging bucket appear

![Predictions](docs/images/predictions.png)

**Data Add**: the form for adding an invoice; optional fields show their defaults

![Data Add](docs/images/add-invoice.png)

**Analytics View**

![Analytics View](docs/images/analytics.png)

**Light Mode**

![Light Mode](docs/images/light-mode.png)

---
## 🧠 The Machine Learning Model

The notebook ([`ML Model/prediction.ipynb`](ML%20Model/prediction.ipynb)) is written so that a beginner can follow it: every step has a plain-English explanation, and the code is commented line by line.

**What it predicts:** for every invoice, `delay_days = clear_date - due_in_date`. It uses only information known when the invoice is created.

**How it's built:**

1. **Clean the data:** drop columns that carry no information, remove 1,161 duplicate rows, convert the three date formats into real dates, and convert CAD amounts to USD.
2. **Split by time:** the model learns from the oldest 70% of paid invoices, is compared and tuned on the next 15%, and is tested once on the newest 15%. This mirrors real use: predicting new invoices from past ones.
3. **Create features:** payment terms, business code, invoice amount, the gaps between the invoice's dates, calendar details, and the customer's own payment history (typical delay, share paid late, and so on). The customer history is calculated **from training data only**, out-of-fold, so the model never sees the answer it's meant to predict.
4. **Compare models:** a simple baseline (the customer's average delay) against Ridge regression, random forest, histogram gradient boosting and XGBoost. Gradient boosting with an absolute-error loss won; that loss copes best with the long tail of very late payments.
5. **Train the final model** on all paid invoices, predict the 9,681 open invoices (`ML Model/output.csv`), and save the model for the Flask API.

**Results on the held-out test set** (invoices posted Dec 2019 – Feb 2020):

| | Typical error (MAE) | R² |
|---|---|---|
| **Gradient boosting (deployed)** | **2.66 days** | 0.46 |
| Baseline: customer's average delay | 3.55 days | 0.37 |

79% of predictions are within 3 days of the real payment date and 93% within a week. The aging bucket is right 77% of the time.

![Predicted vs actual delay, and aging-bucket accuracy](docs/images/model-evaluation.png)

<details>
<summary>Which features matter most</summary>

![Permutation feature importance](docs/images/feature-importance.png)

How a customer paid before is by far the best guide to how they'll pay next.

</details>

---
## 🚀 Getting Started

### Easiest: Docker

With [Docker](https://www.docker.com/products/docker-desktop/) installed, one command builds and starts everything: MySQL with the data loaded, the Java API, the Flask model and the dashboard.

```bash
docker compose up --build
```

Then open **http://localhost:3000**. The first start takes a minute or two while MySQL loads the 48,839 invoices; after that, data is kept between restarts. Stop with `Ctrl+C`, or run `docker compose down -v` to also delete the database and start fresh next time.

The servlet API and the prediction API are also available directly on ports 8080 and 5000.

### Without Docker

You need **Python 3.11+**, **Node 20+**, **JDK 17+** and **Maven 3.9+**. The commands below run from the repository root unless a step says otherwise.

#### Quick start (no MySQL or Tomcat needed)

This runs the API on embedded Tomcat with an in-memory database preloaded with the 48,839 invoices.

1. **Python environment and seed data**

   ```bash
   python -m venv .venv
   .venv\Scripts\activate          # macOS/Linux: source .venv/bin/activate
   pip install -r "ML Model/requirements.txt"
   python server/database/build_seed.py "ML Model/dataset.csv" server/database/seed.sql
   ```

2. **Servlet API** on http://localhost:8080/hrc (keep this terminal open)

   ```bash
   cd server/Servlet/hrc
   mvn test-compile exec:java "-Dseed.file=../../database/seed.sql"
   ```

3. **Prediction API** on http://127.0.0.1:5000 (new terminal, with the venv active)

   ```bash
   python server/Flask/app.py
   ```

4. **Dashboard** on http://localhost:3000 (new terminal)

   ```bash
   cd client
   npm install
   npm run dev
   ```

Data in the quick-start database is lost when the API stops.

#### With MySQL and Tomcat

1. Create the database and load the data:

   ```bash
   mysql -u root -p -e "CREATE DATABASE b2b_invoices CHARACTER SET utf8mb4"
   mysql -u root -p b2b_invoices < server/database/schema.sql
   mysql -u root -p b2b_invoices < server/database/seed.sql
   ```

   `schema.sql` drops and recreates the `invoice` table.

2. Build the API with `mvn package` in `server/Servlet/hrc`, then copy `target/hrc.war` into the `webapps` folder of **Tomcat 10.1 or newer**.

3. Give Tomcat the database settings as environment variables (for example in `bin/setenv.bat` or `bin/setenv.sh`):

   | Variable | Default |
   |---|---|
   | `DB_URL` | `jdbc:mysql://localhost:3306/b2b_invoices` |
   | `DB_USER` | `root` |
   | `DB_PASSWORD` | *(empty)* |
   | `CORS_ALLOWED_ORIGINS` | `http://localhost:3000` |

4. Start the Flask API and the dashboard as in the quick start. If either API runs somewhere else, set `VITE_API_URL` and `VITE_PREDICT_URL` in `client/.env.local` (see [`client/.env.example`](client/.env.example)). The Flask API reads `ALLOWED_ORIGINS`, `HOST` and `PORT` from the environment.

### Deploy your own live demo (Render, free)

[`render.yaml`](render.yaml) describes three free services: the dashboard (a static site), the servlet API and the prediction API. The demo API needs no MySQL: on every start it loads the 48,839 invoices into an in-memory database ([`deploy/demo-api.Dockerfile`](deploy/demo-api.Dockerfile)), so visitors' changes reset whenever it restarts.

1. Sign in at [render.com](https://render.com) with your GitHub account.
2. Choose **New → Blueprint**, pick this repository, and click **Deploy Blueprint**.
3. When all three services are live, open the dashboard's URL.

If Render adds a suffix to a service's URL because the name is taken, update the four URLs in `render.yaml` to match and push. After that, Render redeploys a service automatically whenever a push changes that service's code and the tests pass.

Free services sleep after 15 minutes without visits, so the first visit after a quiet spell takes about a minute while the servers wake up; the dashboard says so while it waits.

### Retrain the model

Open [`ML Model/prediction.ipynb`](ML%20Model/prediction.ipynb) (VS Code, or `pip install jupyterlab` then `jupyter lab`) and run all cells, which takes about 3–4 minutes. It writes the model to `server/Flask/model/payment_delay_model.joblib` and predictions for the open invoices to `ML Model/output.csv`. Restart the Flask API to pick up the new model.

---
## 🔌 API Reference

**Servlet API** (base `http://localhost:8080/hrc`, form-encoded requests, JSON responses). A landing page at `/hrc/` lists the same endpoints.

| Endpoint | Purpose |
|---|---|
| `POST api/load` | Page of invoices: `offset`, `limit`, `order_by_column`, `sort_desc`, plus filters `doc_id`, `cust_number`, `invoice_id`, `business_year` |
| `POST api/CountServlet` | Total invoices matching the same filters |
| `POST api/add` | Create an invoice |
| `POST api/update` | Change `invoice_currency` and `cust_payment_terms` |
| `POST api/delete` | Soft-delete one or more `sl_no` |
| `POST api/Predict` | Save `predicted` date and `aging_bucket` |
| `POST api/PieChart` | Invoice count per currency |
| `POST Combined` | Customers and open amount per business code, with optional date ranges |
| `GET api/health` | Service and database status |

Errors come back as `{"code": n, "message": "..."}` with HTTP 400 (bad input), 409 (duplicate document id) or 500.

**Prediction API** (base `http://127.0.0.1:5000`)

| Endpoint | Purpose |
|---|---|
| `POST /predict` | JSON invoice or list of invoices → `[{sl_no, predicted_payment_date, predicted_delay_days, aging_bucket}]` |
| `GET /health` | Model name, test metrics and library versions |

---
## 🧪 Tests

GitHub Actions runs all of these automatically on every push (see the badge at the top). It also builds the Docker images, starts the whole stack and checks that the dashboard, the servlet API and the prediction API respond, and runs the live-demo images within the free host's memory and CPU limits.

```bash
# in server/Servlet/hrc: 17 end-to-end API tests (HTTP → servlet → database)
mvn test

# in server/Flask: 10 prediction API tests, including a check that the API's
# predictions match the notebook's output.csv exactly
pip install -r requirements-dev.txt
pytest

# in client: 21 tests (API client, formatting, dashboard flows) and lint
npm test
npm run lint
```

The Java tests run the real webapp in embedded Tomcat against H2, covering every endpoint, input validation, SQL-injection attempts and CORS. To also check that the full seed file loads, run this in `server/Servlet/hrc`:

```bash
mvn test "-Dseed.file=../../database/seed.sql" -Dseed.rows=48839
```

---
## 📁 Project Structure

```
ML Model/                 notebook, dataset (50,000 invoices), predictions for open invoices
server/
  Flask/                  prediction API, shared feature code, trained model, tests
  Servlet/hrc/            Java API (Maven): dao, model, servlet, web; tests and DevServer in src/test
  database/               schema.sql, build_seed.py, and the MySQL Docker image
client/                   React dashboard (Vite), with its Docker image and nginx config
docs/images/              screenshots and charts used in this README
compose.yaml              runs the whole stack with Docker
render.yaml, deploy/      live demo on Render
.github/workflows/ci.yml  automatic tests on every push
```

---
## 🙏 Credit

This project started from [Sagnik Ghosh's HighRadius internship project](https://github.com/sagnikghoshcr7/AI-Enabled-B2B-FINTECH-Management) (MIT licensed). The introduction and problem statement above follow his original README; every layer of the code has since been rebuilt, as listed below.

---
## 🔄 What Changed from the Original

The original was a 2022 internship project built on the HighRadius fill-in-the-blanks template. This version:

- **Model:** fixes target leakage and a wrong-encoder bug, uses an invoice-level target and a time-based split, compares models honestly against a baseline, and moves to current pandas, scikit-learn and XGBoost.
- **Flask:** shares its feature code with the notebook (the original used a different date column in training and in production), validates input, and restricts CORS.
- **Java:** moves from `javax` to Jakarta EE with Maven, and fixes SQL injection, connection leaks and a hardcoded database password. Customer numbers containing letters can now be stored, and an end-to-end test suite was added.
- **React:** moves from Create React App and Material UI v4 to Vite, React 19 and MUI 7. It fixes a Predict button that sent the wrong invoices, stale search and sort requests, and an error boundary that never triggered, and adds tests.
- **Technologies:** JSP is gone (it was listed but never used), and the Eclipse-only project files were replaced by Maven, so any IDE works.
- **Delivery:** adds automated tests on every push (GitHub Actions), a one-command Docker setup, and a live demo.
- **Branding and data:** removes HighRadius branding, replaces the screenshots and diagram, and adds a reproducible database setup.

---
## 📄 License

MIT; see [LICENSE](LICENSE). It keeps the original copyright notice alongside the one for this rewrite.
