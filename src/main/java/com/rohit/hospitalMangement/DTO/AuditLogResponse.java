package com.rohit.hospitalMangement.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogResponse {

    private Long id;
    private String actorUsername;
    private String action;
    private String targetType;
    private String targetId;
    private String details;
    private LocalDateTime timestamp;
}
