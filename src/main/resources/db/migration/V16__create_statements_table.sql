-- Create statements table for Finance module
CREATE TABLE IF NOT EXISTS statements (
    id BIGSERIAL PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    statement_date DATE NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    total_amount DECIMAL(19, 2) NOT NULL,
    pdf_url VARCHAR(500),
    generated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (customer_id) REFERENCES customers(idxno)
);

-- Create index for faster queries
CREATE INDEX IF NOT EXISTS idx_statements_customer ON statements(customer_id);
CREATE INDEX IF NOT EXISTS idx_statements_date ON statements(statement_date);
