package com.example.red.Dto;

import lombok.Data;

@Data
public class AIChatRequestDto {
    Integer history_id;
    String question;
    int is_rag;
    int is_think;
    int is_web;
}
