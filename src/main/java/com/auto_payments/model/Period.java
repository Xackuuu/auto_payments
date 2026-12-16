package com.auto_payments.model;

/**
 * Периодичность выполнения автоплатежа.
 * 
 * - DAY — каждый день в 00:00
 * - WEEK — каждый понедельник в 00:00
 * - MONTH — 1-го числа месяца в 00:00
 * - YEAR — 1 января в 00:00
 * - CUSTOM — гибкий интервал в секундах (customIntervalSeconds)
 */
public enum Period {
    DAY,
    WEEK,
    MONTH,
    YEAR,
    CUSTOM
}
