-- =====================================================================
--  Student Management System - Database Schema
--  File: sql/schema.sql
--
--  HOW TO RUN:
--    Option A (recommended): open MySQL Workbench -> File -> Open SQL Script
--                            -> select this file -> click the lightning bolt
--    Option B (command line):
--         "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < sql\schema.sql
--
--  Safe to run more than once: uses IF NOT EXISTS everywhere.
-- =====================================================================

-- 1. Create the database with full Unicode support.
--    utf8mb4 is required so names in any language (and emoji) are stored safely.
CREATE DATABASE IF NOT EXISTS student_management
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE student_management;

-- 2. The students table.
CREATE TABLE IF NOT EXISTS students (
    -- Business key, typed by the user or auto-generated (e.g. STU0001).
    -- VARCHAR (not INT) because our IDs contain letters.
    student_id    VARCHAR(15)  NOT NULL,

    full_name     VARCHAR(100) NOT NULL,

    -- DATE (not VARCHAR!) so we can sort/age-filter students later.
    date_of_birth DATE         NOT NULL,

    -- ENUM keeps the database itself from ever receiving "Mle" or "male ".
    gender        ENUM('MALE', 'FEMALE', 'OTHER') NOT NULL,

    email         VARCHAR(120) NOT NULL,
    phone         VARCHAR(20)  NOT NULL,
    department    VARCHAR(60)  NOT NULL,

    -- TINYINT is enough for 1..5 and takes 1 byte instead of 4.
    year_of_study TINYINT UNSIGNED NOT NULL,

    address       VARCHAR(255) NOT NULL,

    -- Audit columns: filled in automatically by MySQL, never by Java.
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
                               ON UPDATE CURRENT_TIMESTAMP,

    -- Primary key = student_id. MySQL automatically makes it unique
    -- and refuses a second row with the same value.
    PRIMARY KEY (student_id),

    -- Speeds up "search by name" and "search by email".
    KEY idx_students_name  (full_name),
    KEY idx_students_email (email),

    -- Last line of defence: even if Java has a bug, the DB rejects year 0 or 9.
    CONSTRAINT chk_year_of_study CHECK (year_of_study BETWEEN 1 AND 5)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- 3. Optional sample data so your dashboard is not empty on day one.
--    Delete this block if you want a clean start, or run:
--        DELETE FROM students;
INSERT IGNORE INTO students
    (student_id, full_name, date_of_birth, gender, email, phone, department, year_of_study, address)
VALUES
    ('STU0001', 'Aarav Sharma',   '2004-03-15', 'MALE',   'aarav.sharma@example.com',  '9876543210', 'Computer Science', 2, '12 MG Road, Bengaluru, Karnataka'),
    ('STU0002', 'Priya Nair',     '2003-11-02', 'FEMALE', 'priya.nair@example.com',    '9812345678', 'Information Technology', 3, '45 Park Street, Kochi, Kerala'),
    ('STU0003', 'Rohan Verma',    '2005-01-27', 'MALE',   'rohan.verma@example.com',   '9765432109', 'Electronics', 1, '7 Lake View, Pune, Maharashtra'),
    ('STU0004', 'Ananya Iyer',    '2004-07-09', 'FEMALE', 'ananya.iyer@example.com',   '9701234567', 'Computer Science', 2, '88 Anna Salai, Chennai, Tamil Nadu'),
    ('STU0005', 'Kabir Singh',    '2003-05-21', 'MALE',   'kabir.singh@example.com',   '9654321098', 'Mechanical', 4, '3 Sector 21, Chandigarh');
    
 

-- 4. Quick sanity check - should print 5.
SELECT COUNT(*) AS total_students FROM students;
