CREATE TABLE tenants (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    company_name VARCHAR(150) NOT NULL,
    gst_number VARCHAR(15),
    address VARCHAR(255),
    phone VARCHAR(30),
    created_at TIMESTAMP(6) NOT NULL
);

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'STAFF') NOT NULL,
    active BOOLEAN NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_users_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id)
);
CREATE INDEX ix_users_tenant_role_active ON users(tenant_id, role, active);

CREATE TABLE products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    sku VARCHAR(50) NOT NULL,
    name VARCHAR(150) NOT NULL,
    unit_price DECIMAL(19, 2) NOT NULL,
    tax_rate DECIMAL(19, 2) NOT NULL,
    stock_quantity INTEGER NOT NULL,
    low_stock_threshold INTEGER NOT NULL,
    CONSTRAINT fk_products_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT uq_products_tenant_sku UNIQUE (tenant_id, sku)
);

CREATE TABLE customers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    email VARCHAR(254),
    phone VARCHAR(30),
    gst_number VARCHAR(15),
    billing_address VARCHAR(255),
    CONSTRAINT fk_customers_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id)
);
CREATE INDEX ix_customers_tenant_name ON customers(tenant_id, name);

CREATE TABLE invoices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    created_by_id BIGINT NOT NULL,
    invoice_number VARCHAR(255) NOT NULL,
    sequence_number BIGINT NOT NULL,
    subtotal DECIMAL(19, 2) NOT NULL,
    cgst_total DECIMAL(19, 2) NOT NULL,
    sgst_total DECIMAL(19, 2) NOT NULL,
    grand_total DECIMAL(19, 2) NOT NULL,
    status ENUM('PAID', 'PENDING') NOT NULL,
    issued_date DATE NOT NULL,
    CONSTRAINT fk_invoices_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_invoices_customer FOREIGN KEY (customer_id) REFERENCES customers(id),
    CONSTRAINT fk_invoices_author FOREIGN KEY (created_by_id) REFERENCES users(id),
    CONSTRAINT uq_invoices_tenant_number UNIQUE (tenant_id, invoice_number),
    CONSTRAINT uq_invoices_tenant_sequence UNIQUE (tenant_id, sequence_number)
);

CREATE TABLE invoice_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(150) NOT NULL,
    sku VARCHAR(50) NOT NULL,
    quantity INTEGER NOT NULL,
    unit_price DECIMAL(19, 2) NOT NULL,
    tax_rate DECIMAL(19, 2) NOT NULL,
    tax_amount DECIMAL(19, 2) NOT NULL,
    line_total DECIMAL(19, 2) NOT NULL,
    CONSTRAINT fk_items_invoice FOREIGN KEY (invoice_id) REFERENCES invoices(id),
    CONSTRAINT fk_items_product FOREIGN KEY (product_id) REFERENCES products(id)
);

CREATE TABLE expenses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    uploaded_by_id BIGINT NOT NULL,
    vendor_name VARCHAR(150) NOT NULL,
    category VARCHAR(80) NOT NULL,
    amount DECIMAL(19, 2) NOT NULL,
    gst_paid DECIMAL(19, 2) NOT NULL,
    expense_date DATE NOT NULL,
    ai_extracted BOOLEAN NOT NULL,
    CONSTRAINT fk_expenses_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_expenses_author FOREIGN KEY (uploaded_by_id) REFERENCES users(id)
);
CREATE INDEX ix_expenses_tenant_date ON expenses(tenant_id, expense_date, id);

CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_name VARCHAR(150) NOT NULL,
    action VARCHAR(255) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_audit_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id)
);
CREATE INDEX ix_audit_tenant_created ON audit_logs(tenant_id, created_at, id);
