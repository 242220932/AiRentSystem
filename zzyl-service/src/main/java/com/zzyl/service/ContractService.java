package com.zzyl.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.base.PageBean;
import com.zzyl.dto.ContractPageQueryDto;
import com.zzyl.entity.Contract;
import com.zzyl.mapper.ContractMapper;
import com.zzyl.vo.ContractVo;
import com.zzyl.vo.ElderVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ContractService extends ServiceImpl<ContractMapper, Contract> {
    @Autowired
    private ElderService elderService;

    public PageBean<ContractVo> pageQuery(ContractPageQueryDto dto) {
        // 通过丙方手机号关联合同
        String phone = null;
        Page<ContractVo> pager = new Page<>(dto.getPageNum(), dto.getPageSize());
        this.baseMapper.pageQuery(pager, dto);
        return PageBean.of(pager);
    }

    public ContractVo getContractById(Long id) {
        Contract contract = this.lambdaQuery().eq(Contract::getId,id).one();
        ContractVo bean=BeanUtil.toBean(contract, ContractVo.class);
        bean.setElderVo(BeanUtil.toBean(elderService.getById(bean.getElderId()), ElderVo.class));;
        return bean;
    }

    public Contract getByElderId(Long elderId) {
        return this.lambdaQuery().eq(Contract::getElderId,elderId).one();
    }
}


