-- DebugDNA MySQL Schema
CREATE DATABASE IF NOT EXISTS debugdna
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE debugdna;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    skill_level VARCHAR(32) NOT NULL DEFAULT 'BEGINNER',
    preferred_topic VARCHAR(100) DEFAULT 'Core Java & Loops',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS code_submissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    source_code LONGTEXT NOT NULL,
    status VARCHAR(24) NOT NULL,
    primary_category VARCHAR(80) NOT NULL,
    error_count INT NOT NULL DEFAULT 0,
    health_score INT NOT NULL DEFAULT 100,
    analysis_mode VARCHAR(32) NOT NULL DEFAULT 'RULE_BASED',
    analysis_json LONGTEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_submissions_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_submissions_user_created (user_id, created_at DESC),
    INDEX idx_submissions_category (primary_category)
);

CREATE TABLE IF NOT EXISTS diagnostic_issues (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    submission_id BIGINT NOT NULL,
    line_number INT NOT NULL,
    column_number INT NOT NULL DEFAULT 1,
    severity VARCHAR(24) NOT NULL,
    category VARCHAR(80) NOT NULL,
    compiler_code VARCHAR(100),
    raw_message TEXT NOT NULL,
    friendly_explanation TEXT NOT NULL,
    concept_summary TEXT NOT NULL,
    CONSTRAINT fk_issues_submission FOREIGN KEY (submission_id) REFERENCES code_submissions(id) ON DELETE CASCADE,
    INDEX idx_issues_submission (submission_id),
    INDEX idx_issues_category (category)
);
