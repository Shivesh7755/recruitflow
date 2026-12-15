-- RecruitFlow database setup (MySQL 8).
-- Run once as an administrator:   mysql -u root -p < docs\mysql-setup.sql
-- Tables are created automatically by Hibernate (spring.jpa.hibernate.ddl-auto=update) on first start.

CREATE DATABASE IF NOT EXISTS recruitflow
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'recruitflow'@'localhost' IDENTIFIED BY 'recruitflow_pass';
GRANT ALL PRIVILEGES ON recruitflow.* TO 'recruitflow'@'localhost';
FLUSH PRIVILEGES;
