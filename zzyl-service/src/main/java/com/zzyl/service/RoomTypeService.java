package com.zzyl.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.entity.RoomType;
import com.zzyl.mapper.RoomTypeMapper;
import com.zzyl.vo.RoomTypeVo;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RoomTypeService extends ServiceImpl<RoomTypeMapper, RoomType> {

    public List<RoomType> getAllRoomType() {
        return this.lambdaQuery()
                .eq(RoomType::getStatus,1)
                .list();
    }

    public RoomType getRoomTypeByTypeName(String typeName) {
        return this.lambdaQuery().eq(RoomType::getName,typeName).one();
    }
}
