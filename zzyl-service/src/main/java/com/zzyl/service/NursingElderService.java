package com.zzyl.service;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.entity.NursingElder;
import com.zzyl.mapper.NursingElderMapper;
import org.springframework.stereotype.Service;

@Service
public class NursingElderService extends ServiceImpl<NursingElderMapper, NursingElder> {
//    public NursingElder getNursingNamesByElderId(Long elderId) {
//        return this.lambdaQuery().eq(NursingElder::getElderId,elderId).one();
//    }
}
