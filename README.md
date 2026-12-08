# BizFlow ERP

BizFlow ERP is a multi-tenant workspace for Indian SMEs. It combines inventory, customer records, intra-state GST billing, payment tracking, supplier expenses, and an activity dashboard. Administrators manage workspace access. Staff can run day-to-day billing, inventory, and expense workflows.

## Live deployment

- [Frontend on Vercel](https://biz-flow-erp-psi.vercel.app)
- [Backend API on Render](https://bizflow-erp-lukt.onrender.com)

## Run with Docker Compose

1. Copy `.env.example` to `.env` if you want to customize settings.
2. Run `docker compose up --build`.
3. Open [BizFlow ERP](http://localhost:5173). The API and [Swagger UI](http://localhost:8080/swagger-ui.html) are available on port 8080 from the host.

On an empty database, demo mode seeds Ramesh Electronics.

| Role | Email | Password |
| --- | --- | --- |
| Administrator | `admin@demo.com` | `Admin@123` |
| Staff | `staff@demo.com` | `Staff@123` |

## Run from source

Requires Java 17, Maven, Node.js 24, and MySQL 8. Set the backend environment variables in the shell that starts Maven. Flyway applies the bundled schema migrations at startup and Hibernate validates the resulting schema. The database user needs schema migration and application privileges. The local default connects to `jdbc:mysql://localhost:3306/tenantflow_db?createDatabaseIfNotExist=true` as `root` with an empty password.

```sh
cd backend
mvn spring-boot:run
```

In a second terminal:

```sh
cd frontend
npm ci
npm run dev
```

| Setting | Purpose |
| --- | --- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | JDBC connection and database credentials |
| `DB_DIALECT` | Hibernate dialect. Defaults to `org.hibernate.dialect.MySQLDialect`. For the TiDB-specific dialect in Hibernate 7, use `org.hibernate.community.dialect.TiDBDialect`. |
| `JWT_SECRET` | Signing secret of at least 32 UTF-8 bytes. Blank in demo mode generates a temporary key and sessions expire on application restart. |
| `FRONTEND_URL` | Allowed web origin, in addition to the local Vite origin |
| `VITE_API_URL` | Frontend build-time API origin. Defaults to `http://localhost:8080`. Compose uses its same-origin proxy. |
| `AI_API_KEY`, `AI_MODEL` | Enables OpenAI receipt extraction. Defaults to `gpt-4.1-mini` when a key is configured. |
| `SEED_DEMO` | Seeds an empty database when true. Set false for a public deployment. |

## Billing and receipts

Invoice creation merges repeated product selections, locks stock rows, deducts quantities, and assigns the next invoice number within the tenant in a single database transaction. Each line rounds CGST and SGST separately to two decimal places. The dashboard groups paid invoices by their issue month. Revenue and expense totals include GST.

The scanner accepts PDF, JPEG, and PNG files up to 8 MB. With an API key, it sends the file to OpenAI for structured extraction. Without a key, it reads text PDFs locally and uses Tesseract for images and the first page of scanned PDFs. Tesseract is installed in the backend image. For a source installation, put `tesseract` on your PATH to enable image OCR. The fallback looks for the vendor, transaction date, and labelled amount and tax lines. If required details cannot be read, enter the expense manually.

This billing workflow covers intra-state CGST and SGST. Inter-state IGST, HSN/SAC, tax filing, statutory e-invoicing, and credit notes are outside the implemented scope.

## Verification and deployment

Run `mvn test` in `backend` and `npm run build` in `frontend`.

For a public deployment, use a fresh database or remove demo accounts from any database previously seeded, set `SEED_DEMO=false`, provide a strong stable `JWT_SECRET` and distinct database passwords, and terminate HTTPS in front of the frontend. Restrict database access to the application network, configure backups and restores, and monitor availability and receipt processing. Keep the backend port private and set `FRONTEND_URL` to the HTTPS web origin.
