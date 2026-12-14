package com.practicum.notifications.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record Notification(UUID eventId, LocalDateTime time, String user, String action, String details, String result) {
}
