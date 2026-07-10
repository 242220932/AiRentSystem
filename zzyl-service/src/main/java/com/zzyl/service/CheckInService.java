package com.zzyl.service;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.base.PageBean;
import com.zzyl.dto.*;
import com.zzyl.entity.*;
import com.zzyl.mapper.CheckInMapper;
import com.zzyl.utils.CodeUtil;
import com.zzyl.utils.RequestHolder;
import com.zzyl.vo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class CheckInService extends ServiceImpl<CheckInMapper, CheckIn> {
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
    private RoomService roomService;
    @Autowired
    private RoomTypeService roomTypeService;
    @Autowired
    private BillService billService;
    @Autowired
    private BalanceService balanceService;

    public PageBean<CheckInPageQueryVo> pageQuery(CheckInPageQueryDto dto) {
        //这里只查询入住状态的 入住状态，0：入住中，1：已退住
        dto.setStatus(0);
        Page<CheckInPageQueryVo> pager = new Page<>(dto.getPageNum(), dto.getPageSize());
        this.baseMapper.pageQuery(pager, dto);
        return PageBean.of(pager);
    }
    @Transactional
    public void addCheckIn(CheckInApplyDto dto) {
        Elder elder = BeanUtil.toBean(dto.getCheckInElderDto(), Elder.class);
        elder.setImage(dto.getCheckInElderDto().getOneInchPhoto());
        elder.setCreateBy(RequestHolder.getCurrentUserId());
        elder.setUpdateBy(RequestHolder.getCurrentUserId());
        elder.setCreateTime(LocalDateTime.now());
        elder.setUpdateTime(LocalDateTime.now());
        elder.setBedId(dto.getCheckInConfigDto().getBedId());
        elder.setBedNumber(bedService.getById(dto.getCheckInConfigDto().getBedId()).getBedNumber());
        elder.setStatus(0);
        elderService.save(elder);
        bedService.changeLiveInBedStatus(elder.getBedId());

        //
        CheckInConfig checkInConfig = BeanUtil.toBean(dto.getCheckInConfigDto(), CheckInConfig.class);
        checkInConfig.setElderId(elder.getId());

        String checkInNo = CodeUtil.generateCode2("RZ", redisTemplate, 5);
        checkInConfig.setCheckInCode(checkInNo);

        checkInConfig.setBedNumber(bedService.getById(dto.getCheckInConfigDto().getBedId()).getBedNumber());
        checkInConfig.setCreateBy(RequestHolder.getCurrentUserId());
        checkInConfig.setUpdateBy(RequestHolder.getCurrentUserId());
        checkInConfig.setCreateTime(LocalDateTime.now());
        checkInConfig.setUpdateTime(LocalDateTime.now());
        checkInConfigService.save(checkInConfig);

        //
        Contract contract = BeanUtil.toBean(dto.getCheckInContractDto(), Contract.class);

        String contractNo = CodeUtil.generateCode2("HT", redisTemplate, 5);
        contract.setContractNo(contractNo);
        contract.setCheckInNo(checkInNo);
        contract.setCreateBy(RequestHolder.getCurrentUserId());
        contract.setUpdateBy(RequestHolder.getCurrentUserId());
        contract.setCreateTime(LocalDateTime.now());
        contract.setUpdateTime(LocalDateTime.now());
        contract.setStartTime(checkInConfig.getCheckInStartTime());
        contract.setEndTime(checkInConfig.getCheckInEndTime());
        contractService.save(contract);
        //
        CheckIn checkIn = new CheckIn();
        checkIn.setElderId(elder.getId());
        checkIn.setCheckInTime(LocalDateTime.now());
        checkIn.setCheckInCode(checkInNo);
        checkIn.setCreateBy(RequestHolder.getCurrentUserId());
        checkIn.setUpdateBy(RequestHolder.getCurrentUserId());
        checkIn.setCreateTime(LocalDateTime.now());
        checkIn.setUpdateTime(LocalDateTime.now());
        checkIn.setStatus(0);
        checkIn.setDeptNo(userService.getCurrentUser().getDeptNo());
        checkIn.setApplicat(userService.getCurrentUser().getRealName());
        checkIn.setApplicatId(RequestHolder.getCurrentUserId());
        checkIn.setTitle(elder.getName()+"的入住申请");
        String jsonStr = JSON.toJSONString(dto.getElderFamilyDtoList());
        checkIn.setOtherApplyInfo(jsonStr);
//        checkIn.setElderDto(BeanUtil.toBean(elder,ElderDto.class));
        save(checkIn);

        // ======== 账单处理 ========
        Bill bill = new Bill();
        bill.setBillNo(CodeUtil.generateCode2("ZD", redisTemplate, 5));
        bill.setCheckInCode(checkInNo);
        bill.setBillType(0); // 0: 入住账单
        bill.setElderId(elder.getId());
        bill.setTransactionStatus(0); // 0: 待支付
        bill.setTotal(BigDecimal.ZERO); // 默认 0
        bill.setPrepaidAmount(BigDecimal.ZERO); // 默认 0
        bill.setLname(checkInConfig.getNursingLevelName());
        bill.setTypeName(roomService.getById(bedService.getById(elder.getBedId()).getRoomId()).getTypeName());
        bill.setCreateBy(RequestHolder.getCurrentUserId());
        bill.setUpdateBy(RequestHolder.getCurrentUserId());
        bill.setCreateTime(LocalDateTime.now());
        bill.setUpdateTime(LocalDateTime.now());

        // 1. 设置时间和月份
        LocalDateTime startTime = dto.getCheckInConfigDto().getCostStartTime();
        LocalDateTime endTime = dto.getCheckInConfigDto().getCostEndTime();
        bill.setBillStartTime(startTime);
        bill.setBillEndTime(endTime);
        bill.setPaymentDeadline(endTime); // 截止日期通常为费用结束日

        if (startTime != null) {
            bill.setBillMonth(startTime.format(DateTimeFormatter.ofPattern("yyyy-MM")));
        }

        int totalDays = 0;
        int months = 0;       // 整月数
        int leftoverDays = 0; // 扣除整月后剩余的天数

        if (startTime != null && endTime != null) {
            LocalDate start = startTime.toLocalDate();
            LocalDate end = endTime.toLocalDate();

            // 1. 计算账单总天数 (算头算尾: 差值 + 1)
            totalDays = (int) ChronoUnit.DAYS.between(start, end) + 1;
            bill.setTotalDays(totalDays);

            // 2. 精确计算 "多少月 多少日"
            // 因为是算头算尾，计算整月和零头天数时，结束日期需要加1天
            // 比如：1月1日到1月31日，算头算尾是31天（刚好1个月）。Period.between包头不包尾，所以 end 需要 plusDays(1)
            LocalDate calcEnd = end.plusDays(1);
            Period period = Period.between(start, calcEnd);

            // 获取相差的月数 (跨年的话需要加上年转化的月数)
            months = period.getYears() * 12 + period.getMonths();
            // 获取扣除整月后剩下的零头天数
            leftoverDays = period.getDays();
        }

        // 3. 获取并设置押金
        BigDecimal depositAmount = dto.getCheckInConfigDto().getDepositAmount() != null
                ? dto.getCheckInConfigDto().getDepositAmount() : BigDecimal.ZERO;
        bill.setDepositAmount(depositAmount);

        // 4. 计算 "每月应付"
        Room room = roomService.getById(dto.getCheckInConfigDto().getRoomId());
        RoomType roomType = roomTypeService.getRoomTypeByTypeName(room.getTypeName());

        // 提取各项费用，判空处理
        BigDecimal roomCost = (roomType != null && roomType.getPrice() != null && dto.getCheckInConfigDto().getBedCost() != null)
                ? dto.getCheckInConfigDto().getBedCost() : BigDecimal.ZERO;
        BigDecimal nursingCost = dto.getCheckInConfigDto().getNursingCost() != null
                ? dto.getCheckInConfigDto().getNursingCost() : BigDecimal.ZERO;
        BigDecimal otherCost = dto.getCheckInConfigDto().getOtherCost() != null
                ? dto.getCheckInConfigDto().getOtherCost() : BigDecimal.ZERO;

        // 计算每月的总费用
        BigDecimal monthlyCost = roomCost.add(nursingCost).subtract(otherCost);

        // 5. 计算最终总账单 (整月费用 + 零头天数折算费用)
        BigDecimal totalBillAmount = BigDecimal.ZERO;

        if (months > 0 || leftoverDays > 0) {
            // 整月部分费用
            BigDecimal monthsAmount = monthlyCost.multiply(BigDecimal.valueOf(months));

            // 零头天数部分费用 (业界通用做法：日均费用 = 月标准费用 / 30天。保留2位小数，四舍五入)
            BigDecimal dailyCost = monthlyCost.divide(BigDecimal.valueOf(30), 2, RoundingMode.HALF_UP);
            BigDecimal daysAmount = dailyCost.multiply(BigDecimal.valueOf(leftoverDays));

            // 最终总价
            totalBillAmount = monthsAmount.add(daysAmount);
        }

        bill.setBillAmount(totalBillAmount);
        bill.setPayableAmount(totalBillAmount);
        bill.setCurrentCost(totalBillAmount);
        billService.save(bill);
        //
        Balance balance = new Balance();
        balance.setPrepaidBalance(bill.getPrepaidAmount());
        balance.setDepositAmount(bill.getDepositAmount());
        balance.setArrearsAmount(BigDecimal.ZERO);
        balance.setPaymentDeadline(bill.getPaymentDeadline());
        balance.setStatus(0);
        balance.setElderId(elder.getId());
        balance.setElderName(elder.getName());
        balance.setBedNo(elder.getBedNumber());
        balance.setCreateBy(RequestHolder.getCurrentUserId());
        balance.setUpdateBy(RequestHolder.getCurrentUserId());
        balance.setCreateTime(LocalDateTime.now());
        balance.setUpdateTime(LocalDateTime.now());
//
//        // 5. 计算本期应付 (按日折算)
//        BigDecimal currentCost = BigDecimal.ZERO;
//        if (totalDays > 0 && monthlyCost.compareTo(BigDecimal.ZERO) > 0) {
//            int lengthOfMonth = java.time.YearMonth.from(startTime).lengthOfMonth();
//
//            BigDecimal totalDaysBd = new BigDecimal(totalDays);
//            BigDecimal daysInMonthBd = new BigDecimal(lengthOfMonth);
//
//            // 公式： (月费总计 * 实际天数) / 当月天数
//            currentCost = monthlyCost.multiply(totalDaysBd)
//                    .divide(daysInMonthBd, 2, java.math.RoundingMode.HALF_UP);
//        }
//        bill.setCurrentCost(currentCost);
//
//        // 6. 计算总账单金额和应付金额 (当期应付 + 押金)
//        BigDecimal billAmount = currentCost.add(depositAmount);
//        bill.setBillAmount(billAmount);
//        bill.setPayableAmount(billAmount);
//
//        // 7. 保存账单到数据库 (注意：你需要在使用的地方注入 billService 或 billMapper)
//        billService.save(bill);
    }

    public CheckInDetailVo getCheckInDetail(Long id) {
        CheckIn checkIn = this.getById(id);
        if (checkIn == null) {
            return null;
        }

        // 2. 创建最终要返回的详情大对象
        CheckInDetailVo detailVo = new CheckInDetailVo();

        // 3. 关联查询老人信息，并在这里解决“头像（一寸照片）”字段的对齐问题
        if (checkIn.getElderId() != null) {
            Elder elder = elderService.getById(checkIn.getElderId());
            if (elder != null) {
                CheckInElderVo elderVo = BeanUtil.toBean(elder, CheckInElderVo.class);


                elderVo.setOneInchPhoto(elder.getImage());

                detailVo.setCheckInElderVo(elderVo);
            }
        }

        // 4. 关联查询入住配置信息（通过入住编码 checkInCode 关联）
        if (checkIn.getCheckInCode() != null) {
            CheckInConfig config = checkInConfigService.lambdaQuery()
                    .eq(CheckInConfig::getCheckInCode, checkIn.getCheckInCode())
                    .one();
            if (config != null) {
                detailVo.setCheckInConfigVo(BeanUtil.toBean(config, CheckInConfigVo.class));
            }
        }

        // 5. 关联查询合同信息（通过入住编码 checkInNo 关联）
        if (checkIn.getCheckInCode() != null) {
            Contract contract = contractService.lambdaQuery()
                    .eq(Contract::getCheckInNo, checkIn.getCheckInCode())
                    .one();
            if (contract != null) {
                detailVo.setCheckInContractVo(BeanUtil.toBean(contract, CheckInContractVo.class));
            }
        }

        // 6. 还原家属列表：将数据库里的 JSON 字符串，反序列化为 ElderFamilyVo 集合
        if (checkIn.getOtherApplyInfo() != null && !checkIn.getOtherApplyInfo().isEmpty()) {
            List<ElderFamilyVo> familyList = JSON.parseArray(checkIn.getOtherApplyInfo(), ElderFamilyVo.class);
            detailVo.setElderFamilyVoList(familyList);
        }

        return detailVo;
    }

}
