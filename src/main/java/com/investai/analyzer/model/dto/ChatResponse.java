package com.investai.analyzer.model.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ChatResponse {
    private String conversationId;
    private String userMessage;
    private String aiResponse;
    private LocalDateTime timestamp;
}
