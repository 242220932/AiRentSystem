package com.zzyl.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.entity.Balance;
import com.zzyl.mapper.BalanceMapper;
import org.springframework.stereotype.Service;

@Service
public class BalanceService extends ServiceImpl<BalanceMapper, Balance> {


    public Balance getByElderId(Long elderId) {
        return this.lambdaQuery().eq(Balance::getElderId,elderId).one();
    }
}

