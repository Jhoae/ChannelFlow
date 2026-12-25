CREATE TABLE account (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    public_id VARCHAR(41) NOT NULL UNIQUE,
    email VARCHAR(254) NOT NULL UNIQUE,
    display_name VARCHAR(30) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

CREATE TABLE password_credential (
    account_id BIGINT NOT NULL PRIMARY KEY,
    password_hash VARCHAR(100) NOT NULL,
    FOREIGN KEY (account_id) REFERENCES account(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

CREATE TABLE room (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    public_id VARCHAR(39) NOT NULL UNIQUE,
    type VARCHAR(16) NOT NULL DEFAULT 'DIRECT',
    created_at DATETIME(6) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

CREATE TABLE direct_pair (
    low_account_id BIGINT NOT NULL,
    high_account_id BIGINT NOT NULL,
    room_id BIGINT NOT NULL UNIQUE,
    PRIMARY KEY (low_account_id, high_account_id),
    CONSTRAINT ck_direct_pair_order CHECK (low_account_id < high_account_id),
    FOREIGN KEY (low_account_id) REFERENCES account(id),
    FOREIGN KEY (high_account_id) REFERENCES account(id),
    FOREIGN KEY (room_id) REFERENCES room(id)
) ENGINE=InnoDB;

CREATE TABLE room_member (
    room_id BIGINT NOT NULL,
    account_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    PRIMARY KEY (room_id, account_id),
    INDEX ix_member_rooms (account_id, status, room_id),
    FOREIGN KEY (room_id) REFERENCES room(id),
    FOREIGN KEY (account_id) REFERENCES account(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;
