package com.zzyl.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.base.PageBean;
import com.zzyl.dto.ElderDto;
import com.zzyl.dto.ElderPageQueryDto;
import com.zzyl.dto.NursingElderDto;
import com.zzyl.entity.*;
import com.zzyl.mapper.ElderMapper;
import com.zzyl.vo.ElderPageQueryVo;
import com.zzyl.vo.ElderVo;
import com.zzyl.vo.RetreatDetailVo;
import com.zzyl.vo.RetreatElderVo;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ElderService extends ServiceImpl<ElderMapper, Elder> {

    @Resource
    private NursingElderService nursingElderService;
    @Autowired
    private RedisTemplate<String, String> redisTemplate;
    @Autowired
    private CheckInConfigService checkInConfigService;
    @Autowired
    private ContractService contractService;
    @Autowired
    private ElderService elderService;
    @Autowired
    private UserService userService;
    @Autowired
    private BedService bedService;
    @Autowired
    private BillService billService;

    /**
     * 老人信息分页查询
     */
    public PageBean<ElderPageQueryVo> pageQuery(ElderPageQueryDto dto) {
        Page<Elder> pager = new Page<>(dto.getPageNum(), dto.getPageSize());
        this.lambdaQuery()
                .like(StrUtil.isNotBlank(dto.getName()), Elder::getName, dto.getName())
                .like(StrUtil.isNotBlank(dto.getIdCardNo()), Elder::getIdCardNo, dto.getIdCardNo())
                .eq(Elder::getStatus, 0)
                .page(pager);
        return PageBean.of(pager, ElderPageQueryVo.class);
    }

    public List<ElderVo> selectList() {
        List<Elder> elder = this.lambdaQuery().eq(Elder::getStatus, 0).list();
        return BeanUtil.copyToList(elder, ElderVo.class);
    }

    public void setNursing(List<NursingElderDto> nursingElders) {
        List<NursingElder> nursingElderList = new ArrayList<>();
        nursingElders.forEach(v -> {
            v.getNursingIds().forEach(v1 -> {
                NursingElder nursingElder = BeanUtil.toBean(v, NursingElder.class);
                nursingElder.setNursingId(v1);
                nursingElderList.add(nursingElder);
            });
        });

        List<Long> elderIds = CollUtil.getFieldValues(nursingElders, "elderId", Long.class);
        nursingElderService.lambdaUpdate()
                .in(NursingElder::getElderId, elderIds)
                .remove();
        nursingElderService.saveBatch(nursingElderList);
    }


    public Elder selectByIdCardNo(String idCardNo) {
         return this.lambdaQuery().eq(Elder::getIdCardNo,idCardNo).one();
    }

    public RetreatElderVo getCheckInInfo(Long elderId) {
        CheckInConfig checkInConfig = checkInConfigService.lambdaQuery().eq(CheckInConfig::getElderId,elderId).one();
        RetreatElderVo retreatElderVo= BeanUtil.toBean(checkInConfig,RetreatElderVo.class);
        retreatElderVo.setId(elderId);
        retreatElderVo.setPhone(this.getById(elderId).getPhone());
        retreatElderVo.setApplicat(userService.getCurrentUser().getRealName());
        retreatElderVo.setName(this.getById(elderId).getName());
        retreatElderVo.setIdCardNo(this.getById(elderId).getIdCardNo());
        retreatElderVo.setAddress(this.getById(elderId).getAddress());
//        retreatElderVo.setNursingName(nursingElderService.getNursingNamesByElderId(elderId).getNursingId().toString());
        return retreatElderVo;

    }
}

