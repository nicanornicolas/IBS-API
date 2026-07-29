-- Database Overview Script
-- Run this in pgAdmin to get a complete overview of your database schema
-- Execute each section separately or all at once

-- ============================================================================
-- 1. ALL TABLES WITH COLUMN DETAILS
-- ============================================================================

SELECT 
    t.table_name,
    c.column_name,
    c.data_type,
    c.character_maximum_length,
    c.is_nullable,
    c.column_default,
    c.ordinal_position
FROM information_schema.tables t
JOIN information_schema.columns c ON t.table_name = c.table_name
WHERE t.table_schema = 'public'
    AND t.table_type = 'BASE TABLE'
ORDER BY t.table_name, c.ordinal_position;

-- ============================================================================
-- 2. ALL FOREIGN KEY CONSTRAINTS
-- ============================================================================

SELECT
    tc.table_name AS table_name,
    kcu.column_name AS column_name,
    ccu.table_name AS referenced_table_name,
    ccu.column_name AS referenced_column_name,
    tc.constraint_name
FROM information_schema.table_constraints AS tc
JOIN information_schema.key_column_usage AS kcu
    ON tc.constraint_name = kcu.constraint_name
    AND tc.table_schema = kcu.table_schema
JOIN information_schema.constraint_column_usage AS ccu
    ON ccu.constraint_name = tc.constraint_name
WHERE tc.constraint_type = 'FOREIGN KEY'
    AND tc.table_schema = 'public'
ORDER BY tc.table_name;

-- ============================================================================
-- 3. ALL INDEXES
-- ============================================================================

SELECT
    tablename,
    indexname,
    indexdef
FROM pg_indexes
WHERE schemaname = 'public'
ORDER BY tablename, indexname;

-- ============================================================================
-- 4. ALL SEQUENCES
-- ============================================================================

SELECT
    sequence_name,
    data_type,
    start_value,
    increment,
    maximum_value
FROM information_schema.sequences
WHERE sequence_schema = 'public'
ORDER BY sequence_name;

-- Get last values of sequences (requires sequence to have been used at least once)
SELECT
    schemaname,
    sequencename,
    last_value
FROM pg_sequences
WHERE schemaname = 'public'
ORDER BY sequencename;

-- ============================================================================
-- 5. TABLE SIZES
-- ============================================================================

SELECT
    tablename,
    pg_size_pretty(pg_total_relation_size(schemaname||'.'||tablename)) AS size,
    pg_total_relation_size(schemaname||'.'||tablename) AS size_bytes
FROM pg_tables
WHERE schemaname = 'public'
ORDER BY pg_total_relation_size(schemaname||'.'||tablename) DESC;

-- ============================================================================
-- 6. TRIGGER_PAYMENTS TABLE SPECIFIC CHECK
-- ============================================================================

SELECT 
    'trigger_payments' AS table_name,
    column_name,
    data_type,
    is_nullable,
    column_default
FROM information_schema.columns
WHERE table_name = 'trigger_payments'
ORDER BY ordinal_position;

-- ============================================================================
-- 7. CHECK FOR MISSING TABLES
-- ============================================================================

SELECT 
    expected.table_name AS expected_table,
    CASE WHEN actual.table_name IS NULL THEN 'MISSING' ELSE 'EXISTS' END AS status
FROM (
    VALUES 
    ('net_packages'),
    ('otp_tokens'),
    ('notification_providers'),
    ('customers'),
    ('trigger_payments'),
    ('network_routers'),
    ('regions'),
    ('locations'),
    ('stations'),
    ('router_health_snapshots'),
    ('network_device'),
    ('pppoe_payments'),
    ('hotspot_session'),
    ('expenses'),
    ('statements'),
    ('customer_devices')
) AS expected(table_name)
LEFT JOIN information_schema.tables actual 
    ON expected.table_name = actual.table_name 
    AND actual.table_schema = 'public'
ORDER BY expected.table_name;
