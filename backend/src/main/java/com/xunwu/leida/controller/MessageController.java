package com.xunwu.leida.controller;

import com.xunwu.leida.common.ApiResponse;
import com.xunwu.leida.dto.ConversationVO;
import com.xunwu.leida.dto.MessageVO;
import com.xunwu.leida.dto.SendMessageRequest;
import com.xunwu.leida.service.MessageService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @GetMapping("/conversations")
    public ApiResponse<List<ConversationVO>> conversations() {
        return ApiResponse.ok(messageService.conversations());
    }

    @GetMapping
    public ApiResponse<List<MessageVO>> history(@RequestParam Long itemId,
                                                @RequestParam Long otherUserId) {
        return ApiResponse.ok(messageService.history(itemId, otherUserId));
    }

    @PostMapping
    public ApiResponse<MessageVO> send(@Valid @RequestBody SendMessageRequest req) {
        return ApiResponse.ok(messageService.send(req));
    }

    @PostMapping("/read")
    public ApiResponse<Void> markRead(@RequestParam Long itemId,
                                      @RequestParam Long otherUserId) {
        messageService.markRead(itemId, otherUserId);
        return ApiResponse.ok(null);
    }
}
