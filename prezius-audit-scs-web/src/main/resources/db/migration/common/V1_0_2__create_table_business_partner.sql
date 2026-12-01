CREATE TABLE business_partner (
    id VARCHAR(255) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    address_street VARCHAR(255),
    address_number VARCHAR(50),
    address_zip_code VARCHAR(20),
    address_city VARCHAR(255),
    address_country VARCHAR(255),
    phone_number VARCHAR(50),
    email VARCHAR(255),
    correspondence_language VARCHAR(10)
);
