CREATE DATABASE IF NOT EXISTS ad_serving_platform;
USE ad_serving_platform;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    company_name VARCHAR(255),
    role VARCHAR(32) NOT NULL DEFAULT 'ADVERTISER',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS campaigns (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    advertiser_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    media_url VARCHAR(1024),
    media_type VARCHAR(32),
    total_budget DECIMAL(14,2) NOT NULL,
    remaining_budget DECIMAL(14,2) NOT NULL,
    cpm DECIMAL(10,2) NOT NULL,
    cpc DECIMAL(10,2) DEFAULT 0,
    content_category VARCHAR(128),
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    start_date DATETIME,
    end_date DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (advertiser_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS targeting_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    campaign_id BIGINT NOT NULL,
    locations VARCHAR(1024),
    min_age INT DEFAULT 0,
    max_age INT DEFAULT 120,
    languages VARCHAR(512),
    devices VARCHAR(256),
    interests VARCHAR(1024),
    FOREIGN KEY (campaign_id) REFERENCES campaigns(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS impressions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    campaign_id BIGINT NOT NULL,
    user_ref VARCHAR(128),
    device VARCHAR(64),
    country VARCHAR(128),
    city VARCHAR(128),
    language VARCHAR(32),
    served_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    hour_bucket VARCHAR(13),
    INDEX idx_campaign_time (campaign_id, served_at),
    INDEX idx_hour_bucket (hour_bucket)
);

CREATE TABLE IF NOT EXISTS clicks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    campaign_id BIGINT NOT NULL,
    user_ref VARCHAR(128),
    device VARCHAR(64),
    country VARCHAR(128),
    city VARCHAR(128),
    clicked_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    hour_bucket VARCHAR(13),
    INDEX idx_campaign_time (campaign_id, clicked_at)
);

CREATE TABLE IF NOT EXISTS hourly_stats (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    campaign_id BIGINT NOT NULL,
    hour_bucket VARCHAR(13) NOT NULL,
    impressions BIGINT DEFAULT 0,
    clicks BIGINT DEFAULT 0,
    revenue DECIMAL(14,2) DEFAULT 0,
    UNIQUE KEY uniq_campaign_hour (campaign_id, hour_bucket)
);

CREATE TABLE IF NOT EXISTS device_stats (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    campaign_id BIGINT NOT NULL,
    device VARCHAR(64) NOT NULL,
    impressions BIGINT DEFAULT 0,
    clicks BIGINT DEFAULT 0,
    UNIQUE KEY uniq_campaign_device (campaign_id, device)
);

CREATE TABLE IF NOT EXISTS geo_stats (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    campaign_id BIGINT NOT NULL,
    country VARCHAR(128) NOT NULL,
    city VARCHAR(128) NOT NULL,
    impressions BIGINT DEFAULT 0,
    clicks BIGINT DEFAULT 0,
    UNIQUE KEY uniq_campaign_geo (campaign_id, country, city)
);
