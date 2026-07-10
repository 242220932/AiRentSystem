package com.zzyl.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.dto.BedDto;
import com.zzyl.entity.Bed;
import com.zzyl.entity.Room;
import com.zzyl.entity.RoomType;
import com.zzyl.mapper.BedMapper;
import com.zzyl.utils.RequestHolder;
import net.bytebuddy.asm.Advice;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class BedService extends ServiceImpl<BedMapper, Bed> {
    @Autowired
    private RoomTypeService roomTypeService;
    @Autowired
    private RoomService roomService;

    public void createBed(BedDto bedDto) {
        Bed bean = BeanUtil.toBean(bedDto, Bed.class);
        bean.setCreateBy(RequestHolder.getCurrentUserId());
        bean.setUpdateBy(RequestHolder.getCurrentUserId());
        bean.setCreateTime(LocalDateTime.now());
        bean.setUpdateTime(LocalDateTime.now());
        Room room = roomService.getById(bean.getRoomId());
        RoomType roomType = roomTypeService.getRoomTypeByTypeName(room.getTypeName());
        if(this.lambdaQuery().eq(Bed::getBedNumber,bean.getBedNumber()).exists()) {
            throw new RuntimeException(("床位已存在"));
        }
        if(this.lambdaQuery().eq(Bed::getRoomId,bean.getRoomId()).count()+1>roomType.getBedCount()) {
            throw new RuntimeException(("该房间床位已满"));
        }
        save(bean);
    }

    public void changeLiveInBedStatus(Long bedId) {
        Bed bed = this.getById(bedId);
        bed.setBedStatus(1);
    }
}
