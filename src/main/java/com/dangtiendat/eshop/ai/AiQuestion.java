package com.dangtiendat.eshop.ai;

import jakarta.validation.constraints.*;

public record AiQuestion(@NotBlank(message = "Bạn hãy nhập câu hỏi")
                         @Size(max = AiQuestion.MAX_LENGTH, message = "Câu hỏi tối đa 350 ký tự") String message) {
    public static final int MAX_LENGTH = 350;
}
