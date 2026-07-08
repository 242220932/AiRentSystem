package com.zzyl.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.dto.BedDto;
import com.zzyl.entity.Bed;
import com.zzyl.mapper.BedMapper;
import com.zzyl.utils.RequestHolder;
import net.bytebuddy.asm.Advice;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class BedService extends ServiceImpl<BedMapper, Bed> {

    public void createBed(BedDto bedDto) {
        Bed bean = BeanUtil.toBean(bedDto, Bed.class);
        bean.setCreateBy(RequestHolder.getCurrentUserId());
        bean.setUpdateBy(RequestHolder.getCurrentUserId());
        bean.setCreateTime(LocalDateTime.now());
        bean.setUpdateTime(LocalDateTime.now());
        save(bean);
    }
}
