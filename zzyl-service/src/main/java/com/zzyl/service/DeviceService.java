package com.zzyl.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huaweicloud.sdk.iotda.v5.IoTDAClient;
import com.huaweicloud.sdk.iotda.v5.model.*;

import cn.hutool.core.bean.BeanUtil;
import com.zzyl.base.PageBean;
import com.zzyl.dto.DeviceDto;
import com.zzyl.dto.DevicePageQueryDto;
import com.zzyl.entity.Device;
import com.zzyl.mapper.DeviceMapper;
import com.zzyl.utils.RequestHolder;
import com.zzyl.vo.DevicePropertyStatusVo;
import com.zzyl.vo.DeviceVo;
import com.zzyl.vo.ProductVo;
import lombok.SneakyThrows;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class DeviceService extends ServiceImpl<DeviceMapper, Device> {
    @Autowired
    private IoTDAClient ioTDAClient;
    @Autowired
    private HuaweiIotPropertyReportService huaweiIotPropertyReportService;
    @SneakyThrows
    public List<ProductVo> getAllProducts() {
        ListProductsRequest request = new ListProductsRequest();
        request.setLimit(50);
        ListProductsResponse response = ioTDAClient.listProducts(request);
        List<ProductSummary> products =  response.getProducts();

        List<ProductVo> list = products.stream().map(product -> {
            ProductVo productVo = new ProductVo();
            productVo.setProductKey(product.getProductId());
            productVo.setProductName(product.getName());
            return productVo;
        }).toList();
        return  list;
    }

    public PageBean<DeviceVo> pageQueryDevice(DevicePageQueryDto dto) {
        Page<DeviceVo> page = new Page<>(dto.getPageNum(),dto.getPageSize());
        page = baseMapper.pageQuery(page,dto);
        return PageBean.of(page);

    }
    @SneakyThrows
    public void addDevice(DeviceDto dto) {
        //1. 向华为云注册设备
        AddDeviceRequest request = new AddDeviceRequest();
        AddDevice body = new AddDevice();
        String deviceSecret = huaweiIotPropertyReportService.newDeviceSecret();
        body.withDeviceName(dto.getDeviceName()); //设备名称
        body.withProductId(dto.getProductKey()); //产品ID
        body.withDescription(dto.getNickname()); //设备描述
        body.withNodeId(dto.getDeviceName()); //设备Node_ID 标识符
        body.withAuthInfo(new AuthInfo().withAuthType("SECRET").withSecret(deviceSecret).withSecureAccess(true).withTimeout(0));
        request.withBody(body);
        AddDeviceResponse response = ioTDAClient.addDevice(request);

        //2. 向本地数据库添加
        Device bean = BeanUtil.toBean(dto,Device.class);
        bean.setIotId(response.getDeviceId());
        bean.setCreateTime(LocalDateTime.now());//创建时间
        bean.setUpdateTime(LocalDateTime.now());//更新时间
        bean.setCreateBy(RequestHolder.getCurrentUserId());//创建人
        bean.setUpdateBy(RequestHolder.getCurrentUserId());//更新人
        save(bean);

        // Start simulated property reporting every 10 seconds after registration.
        huaweiIotPropertyReportService.startReport(bean, deviceSecret);

//        Device device = new Device();
//        device.setIotId(response.getDeviceId()); //设备ID
//        device.setDeviceName(dto.getDeviceName());//设备名称
//        device.setNickname(dto.getNickname());//设备备注名称
//        device.setProductKey(dto.getProductKey());//产品ID
//        device.setProductName(dto.getProductName());//产品名称
//        device.setDeviceDescription(dto.getDeviceDescription());//设备接入位置的备注
//        device.setBindingLocation(String.valueOf(dto.getBindingLocation())); //绑定位置
//        device.setLocationType(dto.getLocationType()); // 位置类型：0随身设备，1固定设备
//        device.setPhysicalLocationType(dto.getPhysicalLocationType()); // 物理位置类型 0楼层 1房间 2床位   -1随身设备
//
//        device.setCreateTime(LocalDateTime.now());//创建时间
//        device.setUpdateTime(LocalDateTime.now());//更新时间
//        device.setCreateBy(RequestHolder.getCurrentUserId());//创建人
//        device.setUpdateBy(RequestHolder.getCurrentUserId());//更新人
//
//        device.setRemark(dto.getRemark()); //接入点位置的备注
//
//        this.save(device);
    }

    @SneakyThrows
    public Map<String, Object> queryThingModelPublished(DeviceDto dto) {
        ShowProductRequest request = new ShowProductRequest();
        request.withProductId(dto.getProductKey());
        ShowProductResponse response = ioTDAClient.showProduct(request);
        List<Map<String, Object>> properties = response.getServiceCapabilities() == null ? List.of()
                : response.getServiceCapabilities().stream()
                .flatMap(capability -> capability.getProperties() == null ? java.util.stream.Stream.empty()
                        : capability.getProperties().stream().map(property -> Map.<String, Object>of(
                        "identifier", property.getPropertyName(),
                        "name", StrUtil.blankToDefault(property.getDescription(), property.getPropertyName()),
                        "dataType", StrUtil.blankToDefault(property.getDataType(), "string"),
                        "functionBlockId", StrUtil.blankToDefault(capability.getServiceId(), "-1"),
                        "functionBlockName", StrUtil.blankToDefault(capability.getServiceType(), capability.getServiceId())
                )))
                .toList();
        List<Map<String, Object>> functionBlocks = response.getServiceCapabilities() == null ? List.of()
                : response.getServiceCapabilities().stream()
                .map(capability -> Map.<String, Object>of(
                        "functionBlockId", StrUtil.blankToDefault(capability.getServiceId(), "-1"),
                        "functionBlockName", StrUtil.blankToDefault(capability.getServiceType(), capability.getServiceId())
                ))
                .toList();
        String thingModelJson = JSONUtil.toJsonStr(Map.of(
                "functionBlocks", functionBlocks,
                "properties", properties
        ));
        return Map.of("thingModelJson", thingModelJson);
    }

    public Device getDeviceByIotId(DeviceDto dto) {
        return  this.lambdaQuery().eq(Device::getIotId, dto.getIotId()).one();
    }

    public void updateDeviceById(DeviceDto dto) {
        Device bean = BeanUtil.toBean(dto,Device.class);
        bean.setUpdateBy(RequestHolder.getCurrentUserId());
        bean.setUpdateTime(LocalDateTime.now());
        this.updateById(bean);

        UpdateDeviceRequest request = new UpdateDeviceRequest();
        request.withDeviceId(dto.getIotId()); //设备ID
        UpdateDevice body = new UpdateDevice();
        body.setDescription(bean.getNickname()); //设备描述
        request.withBody(body);
        ioTDAClient.updateDevice(request);
    }
    @SneakyThrows
    @Transactional
    public void deleteDeviceByIotId(DeviceDto dto) {
        Device bean = this.lambdaQuery().eq(Device::getIotId, dto.getIotId()).one();
        removeById(bean);
        //删除华为云产品
        DeleteDeviceRequest request = new DeleteDeviceRequest();
        request.withDeviceId(dto.getIotId());
        ioTDAClient.deleteDevice(request);
        huaweiIotPropertyReportService.stopReport(dto.getIotId());
    }

    //向华为云拿数据
    @SneakyThrows
    public List<DevicePropertyStatusVo> queryDevicePropertyStatus(DeviceDto dto) {
        //1. 查询产品定义的属性列表
        ShowProductRequest req = new ShowProductRequest();
        req.withProductId(dto.getProductKey());
        ShowProductResponse resp = ioTDAClient.showProduct(req);
        List<ServiceCapability> serviceCapabilities = resp.getServiceCapabilities();
        //如果产品属性列表为空，则返回空集合
        if (CollUtil.isEmpty(serviceCapabilities)) {
            return List.of();
        }
        //获取服务Id中的属性列表
        List<ServiceProperty> properties = serviceCapabilities.get(0).getProperties();

        //将ServiceProperty转换成DevicePropertyStatusVo
        List<DevicePropertyStatusVo> propertyStatusVos = properties.stream().map(property -> {
            DevicePropertyStatusVo propertyStatusVo = new DevicePropertyStatusVo();
            propertyStatusVo.setIdentifier(property.getPropertyName()); //属性名
            propertyStatusVo.setName(property.getDescription()); //属性描述
            propertyStatusVo.setDataType(property.getDataType());//属性数据类型
            propertyStatusVo.setUnit(property.getUnit());//属性单位
            return propertyStatusVo;
        }).toList();


        //2. 查询影子设备上报区的数据
        ShowDeviceShadowRequest request = new ShowDeviceShadowRequest();
        request.withDeviceId(dto.getIotId()); //设备ID
        ShowDeviceShadowResponse response = ioTDAClient.showDeviceShadow(request);

        //获取repsonse中的设备上报区的数据 reported区
        if (CollUtil.isEmpty(response.getShadow())) {
            //返回第一步得到的属性集合列表
            return propertyStatusVos;
        }

        DeviceShadowData shadow = response.getShadow().get(0);
        DeviceShadowProperties reported = shadow.getReported();

        //获取上报时间
        String eventTime = reported.getEventTime();

        JSONObject jsonObject = JSONUtil.parseObj(reported.getProperties());
        jsonObject.forEach(entry -> {
            //entry就是一个属性键值对   <BatteryLevel, 100>
            DevicePropertyStatusVo propertyStatusVo = CollUtil.findOneByField(propertyStatusVos, "identifier", entry.getKey());
            if (ObjectUtil.isNotEmpty(propertyStatusVo)) {
                //数据处理
                propertyStatusVo.setValue(String.valueOf(entry.getValue())); //属性值
                DateTime date = DateUtil.parse(eventTime, "yyyyMMdd'T'HHmmss'Z'");
                long time = DateUtil.offsetHour(date, 8).getTime();
                propertyStatusVo.setTime(String.valueOf(time)); //上报时间 前端要求的是时间毫秒值
            }
        });

        return propertyStatusVos;
    }
    //向华为云拿数据

    @SneakyThrows
    public void syncDeviceList4Iot() {
        //1. 查询Iot所有设备
        ListDevicesRequest request = new ListDevicesRequest();
        request.setLimit(50); //每页显示的记录数
        ListDevicesResponse response = ioTDAClient.listDevices(request);
        List<QueryDeviceSimplify> devices = response.getDevices();

        //2. 清空本地数据库设备信息
        this.lambdaUpdate().remove();

        //遍历 List<QueryDeviceSimplify> devices 集合，将 QueryDeviceSimplify对象中的数据拷贝到 Device中
        List<Device> deviceList = devices.stream().map(deviceSimplify -> {
            Device device = new Device();
            //属性拷贝的过程
            device.setIotId(deviceSimplify.getDeviceId()); //设备ID
            device.setDeviceName(deviceSimplify.getDeviceName());//设备名称
            device.setNickname(deviceSimplify.getDescription());//设备备注名称
            device.setProductKey(deviceSimplify.getProductId());//产品ID
            device.setProductName(deviceSimplify.getProductName());//产品名称

            device.setCreateTime(LocalDateTime.now()); //创建时间
            device.setUpdateTime(LocalDateTime.now()); //更新时间
            device.setCreateBy(RequestHolder.getCurrentUserId()); //创建人
            device.setUpdateBy(RequestHolder.getCurrentUserId()); //更新人

            return device;
        }).toList();

        //3. 批量添加设备列表到本地数据库
        this.saveBatch(deviceList);
    }
    /**
     * 查询设备详情
     */
    @SneakyThrows
    public DeviceVo queryDeviceDetail(DeviceDto dto) {
        //1. 查询本地数据库设备信息
        //select * from device where iotId = ?
        DeviceVo deviceVo = this.baseMapper.getDetailByIotId(dto.getIotId());
        //将Device对象中的数据封装到DeviceVo中

        //2. 获取华为云设备详情
        ShowDeviceRequest request = new ShowDeviceRequest();
        request.withDeviceId(deviceVo.getIotId()); //设备ID
        ShowDeviceResponse response = ioTDAClient.showDevice(request);

        deviceVo.setDeviceSecret(response.getAuthInfo().getSecret());//设备密钥
        deviceVo.setFirmwareVersion(response.getFwVersion());//设备固件版本

        //response.getActiveTime() 设备激活时间 2026-04-23T09:08:56.240Z
        if (StrUtil.isNotBlank(response.getActiveTime())) {
            String gmtActive = DateUtil.parse(response.getActiveTime()).toStringDefaultTimeZone();
            deviceVo.setGmtActive(gmtActive);
        }
        //response.getCreateTime() 设备创建时间 20260423T003939Z
        DateTime date = DateUtil.parse(response.getCreateTime(), "yyyyMMdd'T'HHmmss'Z'");
        String createTime = DateUtil.format(DateUtil.offsetHour(date, 8), "yyyy-MM-dd HH:mm:ss");
        deviceVo.setGmtCreate(createTime);

        deviceVo.setNodeType(response.getNodeType()); //设备节点类型  改成String
        deviceVo.setStatus(response.getStatus());//设备状态
        return deviceVo;
    }
}
