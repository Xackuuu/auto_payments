CREATE TABLE auto_payments (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description VARCHAR(1000),
    amount DECIMAL(12,2) NOT NULL,
    currency VARCHAR(3) NOT NULL
        CHECK (currency IN ('RUB', 'USD', 'EUR')),
    period VARCHAR(10) NOT NULL
        CHECK (period IN ('DAY', 'WEEK', 'MONTH', 'YEAR', 'CUSTOM')),
    custom_interval_seconds BIGINT,
    status varchar(10) NOT NULL
        CHECK (status IN ('ACTIVE', 'PAUSED', 'COMPLETED', 'FAILED')),
    last_executed_at TIMESTAMP,
    next_execution_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    version INT


    CONSTRAINT chk_auto_payments_amount_positive
    CHECK (amount >= 0.01),
    CONSTRAINT chk_auto_payments_currency
    CHECK (currency IN ('RUB', 'USD', 'EUR')),
    CONSTRAINT chk_auto_payments_custom_interval
    CHECK (
        (period <> 'CUSTOM' AND custom_interval_seconds IS NULL)
            OR
            (period = 'CUSTOM' AND custom_interval_seconds IS NOT NULL AND custom_interval_seconds > 0)
    )
);

-- Индексы, объявленные в @Table(indexes = ...)
CREATE INDEX idx_auto_payment_status
ON auto_payments (status);

CREATE INDEX idx_auto_payment_next_execution
ON auto_payments (next_execution_at);

CREATE INDEX idx_auto_payment_period
ON auto_payments (period);

-- Таблица operations
CREATE TABLE operations (
    id               UUID PRIMARY KEY,
    auto_payment_id  UUID                     NOT NULL,
    amount           NUMERIC(12, 2)           NOT NULL,
    currency         VARCHAR(3)               NOT NULL,
    status           VARCHAR(50)              NOT NULL,
    executed_at      TIMESTAMP                NOT NULL,
    error_message    VARCHAR(2000),
    created_at       TIMESTAMP                NOT NULL,

    CONSTRAINT fk_operations_auto_payment
    FOREIGN KEY (auto_payment_id) REFERENCES auto_payments (id)
    ON DELETE CASCADE,

    CONSTRAINT chk_operations_amount_positive
    CHECK (amount >= 0.01),

    CONSTRAINT chk_operations_currency
    CHECK (currency IN ('RUB', 'USD', 'EUR'))
);

-- Индексы, объявленные в @Table(indexes = ...)
CREATE INDEX idx_operation_auto_payment_id
ON operations (auto_payment_id);

CREATE INDEX idx_operation_status
ON operations (status);

CREATE INDEX idx_operation_executed_at
ON operations (executed_at);