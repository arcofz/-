package com.xunwu.leida.service;

import com.xunwu.leida.common.BizException;
import com.xunwu.leida.dto.ConversationVO;
import com.xunwu.leida.dto.MessageVO;
import com.xunwu.leida.dto.SendMessageRequest;
import com.xunwu.leida.entity.Item;
import com.xunwu.leida.entity.Message;
import com.xunwu.leida.entity.User;
import com.xunwu.leida.mapper.ItemMapper;
import com.xunwu.leida.mapper.MessageMapper;
import com.xunwu.leida.mapper.UserMapper;
import com.xunwu.leida.security.CurrentUser;
import com.xunwu.leida.security.UserContext;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MessageService {

    private final MessageMapper messageMapper;
    private final ItemMapper itemMapper;
    private final UserMapper userMapper;

    public MessageService(MessageMapper messageMapper, ItemMapper itemMapper, UserMapper userMapper) {
        this.messageMapper = messageMapper;
        this.itemMapper = itemMapper;
        this.userMapper = userMapper;
    }

    public MessageVO send(SendMessageRequest req) {
        CurrentUser me = UserContext.require();
        if (me.id().equals(req.receiverId())) {
            throw new BizException(400, "不能给自己发消息");
        }
        Item item = itemMapper.findById(req.itemId());
        if (item == null) {
            throw new BizException(404, "物品不存在");
        }
        // 聊天必须围绕物品发布者:一方是发布者,另一方是登录用户
        if (!item.getPublisherId().equals(me.id()) && !item.getPublisherId().equals(req.receiverId())) {
            throw new BizException(403, "只能与物品发布者聊天");
        }
        User receiver = userMapper.findById(req.receiverId());
        if (receiver == null) {
            throw new BizException(404, "接收人不存在");
        }
        Message message = new Message();
        message.setItemId(req.itemId());
        message.setSenderId(me.id());
        message.setReceiverId(req.receiverId());
        message.setContent(req.content().trim());
        messageMapper.insert(message);
        return messageMapper.findById(message.getId());
    }

    public List<MessageVO> history(Long itemId, Long otherUserId) {
        CurrentUser me = UserContext.require();
        Item item = itemMapper.findById(itemId);
        if (item == null) {
            throw new BizException(404, "物品不存在");
        }
        if (!item.getPublisherId().equals(me.id()) && !item.getPublisherId().equals(otherUserId)) {
            throw new BizException(403, "只能查看与物品发布者的聊天");
        }
        messageMapper.markRead(itemId, me.id(), otherUserId);
        return messageMapper.findPair(itemId, me.id(), otherUserId);
    }

    public List<ConversationVO> conversations() {
        CurrentUser me = UserContext.require();
        List<MessageVO> all = messageMapper.findAllForUser(me.id());
        Map<String, ConversationVO> latest = new LinkedHashMap<>();
        Map<String, Long> unread = new LinkedHashMap<>();
        for (MessageVO m : all) {
            boolean mine = m.senderId().equals(me.id());
            Long otherId = mine ? m.receiverId() : m.senderId();
            String otherName = mine ? m.receiverName() : m.senderName();
            String key = m.itemId() + ":" + otherId;
            latest.putIfAbsent(key, new ConversationVO(m.itemId(), m.itemTitle(), otherId, otherName,
                    m.content(), m.createdAt(), 0));
            if (!mine && !Boolean.TRUE.equals(m.isRead())) {
                unread.merge(key, 1L, Long::sum);
            }
        }
        return latest.entrySet().stream()
                .map(e -> {
                    ConversationVO c = e.getValue();
                    return new ConversationVO(c.itemId(), c.itemTitle(), c.otherUserId(), c.otherName(),
                            c.lastContent(), c.lastAt(), unread.getOrDefault(e.getKey(), 0L));
                })
                .toList();
    }

    public void markRead(Long itemId, Long otherUserId) {
        CurrentUser me = UserContext.require();
        messageMapper.markRead(itemId, me.id(), otherUserId);
    }
}
