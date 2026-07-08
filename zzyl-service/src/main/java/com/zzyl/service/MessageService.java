package com.zzyl.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.base.PageBean;
import com.zzyl.dto.MessageCountDto;
import com.zzyl.dto.MessagePageQueryDto;
import com.zzyl.entity.Message;
import com.zzyl.mapper.MessageMapper;
import com.zzyl.utils.RequestHolder;
import com.zzyl.vo.MessageReadStatusCountVo;
import com.zzyl.vo.MessageVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class MessageService extends ServiceImpl<MessageMapper, Message> {

    private static final long BACKEND_ALL_USER_ID = -1L;
    private static final String VOICE_NOTIFY_STATUS_KEY = "message:voiceNotifyStatus:";

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    public PageBean<MessageVo> pageQuery(MessagePageQueryDto dto) {
        fillCurrentUser(dto);
        Page<MessageVo> page = new Page<>(safePageNum(dto), safePageSize(dto));
        baseMapper.pageQuery(page, dto);
        return PageBean.of(page);
    }

    public MessageReadStatusCountVo countByReadStatus(MessagePageQueryDto dto) {
        fillCurrentUser(dto);
        MessageReadStatusCountVo vo = MessageReadStatusCountVo.instance();
        List<MessageCountDto> countDtos = baseMapper.countByReadStatus(dto);
        countDtos.forEach(countDto -> {
            if (Objects.equals(countDto.getReadStatus(), 0)) {
                vo.setUnReadCount(countDto.getCount());
            } else if (Objects.equals(countDto.getReadStatus(), 1)) {
                vo.setCompletedReadCount(countDto.getCount());
            }
        });
        return vo;
    }

    @Transactional
    public void batchDelete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        Long userId = RequestHolder.getCurrentUserId();
        lambdaUpdate()
                .in(Message::getId, ids)
                .and(wrapper -> wrapper.eq(Message::getUserId, BACKEND_ALL_USER_ID).or().eq(Message::getUserId, userId))
                .remove();
    }

    @Transactional
    public void allDelete(String readStatus) {
        Long userId = RequestHolder.getCurrentUserId();
        Integer isRead = parseReadStatus(readStatus);
        if (isRead == null) {
            lambdaUpdate()
                    .and(wrapper -> wrapper.eq(Message::getUserId, BACKEND_ALL_USER_ID).or().eq(Message::getUserId, userId))
                    .remove();
        } else {
            lambdaUpdate()
                    .and(wrapper -> wrapper.eq(Message::getUserId, BACKEND_ALL_USER_ID).or().eq(Message::getUserId, userId))
                    .eq(Message::getIsRead, isRead)
                    .remove();
        }
    }

    @Transactional
    public void allMarkRead() {
        Long userId = RequestHolder.getCurrentUserId();
        lambdaUpdate()
                .set(Message::getIsRead, 1)
                .set(Message::getReadTime, LocalDateTime.now())
                .set(Message::getUpdateTime, LocalDateTime.now())
                .and(wrapper -> wrapper.eq(Message::getUserId, BACKEND_ALL_USER_ID).or().eq(Message::getUserId, userId))
                .eq(Message::getIsRead, 0)
                .update();
    }

    @Transactional
    public void batchMarkRead(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        Long userId = RequestHolder.getCurrentUserId();
        lambdaUpdate()
                .set(Message::getIsRead, 1)
                .set(Message::getReadTime, LocalDateTime.now())
                .set(Message::getUpdateTime, LocalDateTime.now())
                .in(Message::getId, ids)
                .and(wrapper -> wrapper.eq(Message::getUserId, BACKEND_ALL_USER_ID).or().eq(Message::getUserId, userId))
                .update();
    }

    public Integer queryVoiceNotifyStatus() {
        String value = redisTemplate.opsForValue().get(voiceNotifyStatusKey());
        return value == null ? 1 : Integer.valueOf(value);
    }

    public void updateVoiceNotifyStatus(Integer status) {
        int normalizedStatus = Objects.equals(status, 0) ? 0 : 1;
        redisTemplate.opsForValue().set(voiceNotifyStatusKey(), String.valueOf(normalizedStatus));
    }

    private void fillCurrentUser(MessagePageQueryDto dto) {
        if (dto.getUserId() == null) {
            dto.setUserId(RequestHolder.getCurrentUserId());
        }
    }

    private long safePageNum(MessagePageQueryDto dto) {
        return dto.getPageNum() == null || dto.getPageNum() < 1 ? 1 : dto.getPageNum();
    }

    private long safePageSize(MessagePageQueryDto dto) {
        return dto.getPageSize() == null || dto.getPageSize() < 1 ? 10 : dto.getPageSize();
    }

    private Integer parseReadStatus(String readStatus) {
        if (readStatus == null || readStatus.trim().isEmpty() || "undefined".equals(readStatus) || "null".equals(readStatus)) {
            return null;
        }
        return Integer.valueOf(readStatus);
    }

    private String voiceNotifyStatusKey() {
        return VOICE_NOTIFY_STATUS_KEY + RequestHolder.getCurrentUserId();
    }
}
