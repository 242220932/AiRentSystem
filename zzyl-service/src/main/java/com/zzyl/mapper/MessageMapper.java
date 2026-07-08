package com.zzyl.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zzyl.dto.MessageCountDto;
import com.zzyl.dto.MessagePageQueryDto;
import com.zzyl.entity.Message;
import com.zzyl.vo.MessageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MessageMapper extends BaseMapper<Message> {

    Page<MessageVo> pageQuery(Page<MessageVo> page, @Param("dto") MessagePageQueryDto dto);

    List<MessageCountDto> countByReadStatus(@Param("dto") MessagePageQueryDto dto);
}
