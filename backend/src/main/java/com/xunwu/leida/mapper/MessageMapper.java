package com.xunwu.leida.mapper;

import com.xunwu.leida.dto.MessageVO;
import com.xunwu.leida.entity.Message;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface MessageMapper {

    int insert(Message message);

    MessageVO findById(@Param("id") Long id);

    List<MessageVO> findPair(@Param("itemId") Long itemId,
                             @Param("userId") Long userId,
                             @Param("otherUserId") Long otherUserId);

    List<MessageVO> findAllForUser(@Param("userId") Long userId);

    int markRead(@Param("itemId") Long itemId,
                 @Param("receiverId") Long receiverId,
                 @Param("senderId") Long senderId);
}
