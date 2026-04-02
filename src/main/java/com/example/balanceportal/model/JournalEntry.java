package com.example.balanceportal.model;

import java.time.LocalDateTime;

public record JournalEntry(
        long id,
        long customerId,
        String title,
        String content,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
