package com.xunwu.leida.controller;

import com.xunwu.leida.common.ApiResponse;
import com.xunwu.leida.service.AssistantChatService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class AssistantController {
    private final AssistantChatService assistant;

    public AssistantController(AssistantChatService assistant) {
        this.assistant = assistant;
    }

    @PostMapping(value = "/api/assistant/chat", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<AssistantChatService.Reply> chat(@RequestParam(defaultValue = "") String message,
                                                       @RequestParam(defaultValue = "") String previousMessage,
                                                       @RequestParam(defaultValue = "lost") String type,
                                                       @RequestParam(required = false) Long categoryId,
                                                       @RequestParam(required = false) MultipartFile file) {
        return ApiResponse.ok(assistant.chat(message, previousMessage, type, categoryId, file));
    }
}
