package com.investai.analyzer.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChatRequest {

    @NotBlank(message = "User email is required")
    private String userEmail;

    @NotBlank(message = "Message cannot be blank")
    private String message;

    private String conversationId; // optional, for memory continuity
}
