-- Create sequence for customers table ID
CREATE SEQUENCE IF NOT EXISTS customers_idxno_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

-- Create customers table
CREATE TABLE IF NOT EXISTS customers (
    idxno BIGINT NOT NULL DEFAULT nextval('customers_idxno_seq'),
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    firstname VARCHAR(50) NOT NULL,
    lname VARCHAR(50) NOT NULL,
    "fullName" VARCHAR(150),
    email VARCHAR(100) UNIQUE,
    phone_number VARCHAR(20) UNIQUE,
    is_active BOOLEAN DEFAULT TRUE,
    datecreated TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    acno VARCHAR(100),
    accesspoint VARCHAR(50),
    ip VARCHAR(255) NOT NULL,
    "package" VARCHAR(255) NOT NULL,
    custtype VARCHAR(50) NOT NULL,
    issub_active BOOLEAN DEFAULT TRUE,
    can_login BOOLEAN DEFAULT TRUE,
    role VARCHAR(20) NOT NULL,
    lastactivedate TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    role_id VARCHAR(50),
    PRIMARY KEY (idxno)
);

-- Add column comments
COMMENT ON COLUMN customers."fullName" IS 'Computed full name (firstname + lname), read-only';
COMMENT ON COLUMN customers."package" IS 'Name of the assigned PPPoE package';
COMMENT ON COLUMN customers.idxno IS 'Primary key, generated from customers_idxno_seq';
