package com.zzyl.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huaweicloud.sdk.iotda.v5.IoTDAClient;
import com.huaweicloud.sdk.iotda.v5.model.DeviceShadowData;
import com.huaweicloud.sdk.iotda.v5.model.ShowDeviceShadowRequest;
import com.huaweicloud.sdk.iotda.v5.model.ShowDeviceShadowResponse;
import com.zzyl.dto.BedDto;
import com.zzyl.dto.RoomDto;
import com.zzyl.entity.Bed;
import com.zzyl.entity.Room;
import com.zzyl.entity.RoomType;
import com.zzyl.mapper.BedMapper;
import com.zzyl.mapper.RoomMapper;
import com.zzyl.utils.RequestHolder;
import com.zzyl.vo.BedVo;
import com.zzyl.vo.DeviceDataVo;
import com.zzyl.vo.DeviceVo;
import com.zzyl.vo.RoomVo;
import lombok.SneakyThrows;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class RoomService extends ServiceImpl<RoomMapper, Room> {
    @Autowired
    private RoomTypeService roomTypeService;
    @Autowired
    private BedService bedService;
    @Autowired
    private BedMapper bedMapper;

    public List<RoomVo> getRoomVosByFloorId(Long floorId) {
        return baseMapper.getRoomVosByFloorId(floorId);
    }

//    @SneakyThrows
//    public List<RoomVo> getRoomVosWithDeviceByFloorId(Long floorId) {
//        List<RoomVo> roomVoList = baseMapper.getRoomVosWithDeviceByFloorId(floorId);
//        //TODO 遍历每个房间
//        return roomVoList;
//    }

    public List<RoomVo> getRoomsWithNurByFloorId(Long floorId) {
        return baseMapper.getRoomsWithNurByFloorId(floorId);
    }
    @Autowired
    IoTDAClient ioTDAClient;

    @SneakyThrows
    public List<RoomVo> getRoomVosWithDeviceByFloorId(Long floorId) {
        //1. 查询楼层下对应的所有房间      1楼层  ->  N房间[智能设备]    ->    N床位[智能设备 | 老人]
        List<RoomVo> roomVoList = baseMapper.getRoomVosWithDeviceByFloorId(floorId);

        //2. 获取 List<RoomVo>  中的所有设备列表 （包括房间的、包括床位的）
        List<DeviceVo> deviceVoList = new ArrayList<>(); //设备大集合
        roomVoList.forEach(roomVo -> {
            //将每个房间对应的设备列表添加到 大集合中
            deviceVoList.addAll(roomVo.getDeviceVos());
            //将每个房间对应的床位的设备列表添加到 大集合中
            roomVo.getBedVoList().forEach(bedVo -> {
                //将每个床位的设备列表添加到 大集合中
                deviceVoList.addAll(bedVo.getDeviceVos());
            });
        });

        //如果房间|床位上都不存在设备，直接返回 roomVoList
        if (deviceVoList.isEmpty()) {
            return roomVoList;
        }

        //3. 处理大集合中每个设备的属性数据
        deviceVoList.forEach(deviceVo -> {
            //去华为iot查询每个设备的属性数据（设备影子）
            ShowDeviceShadowRequest request = new ShowDeviceShadowRequest();
            request.withDeviceId(deviceVo.getIotId()); //设备ID
            ShowDeviceShadowResponse response = ioTDAClient.showDeviceShadow(request);
            //处理响应数据
            if (response.getShadow().isEmpty()) {
                return;
            }
            DeviceShadowData shadowData = response.getShadow().get(0);
            Object properties = shadowData.getReported().getProperties();
            //将Object转换成Json对象处理
            JSONObject entries = JSONUtil.parseObj(properties);

            List<DeviceDataVo> deviceDataVoList = entries.entrySet().stream().map(entry -> {
                //entry 就是一个属性键值对  <temperature, 37>，需要将 entry 转换成 DeviceDataVo
                DeviceDataVo deviceDataVo = new DeviceDataVo();
                deviceDataVo.setFunctionId(entry.getKey());
                deviceDataVo.setDataValue(String.valueOf(entry.getValue()));
                return deviceDataVo;
            }).toList();

            //给设备设置数据列表
            deviceVo.setDeviceDataVos(deviceDataVoList);
        });

        return roomVoList;
    }

    /**
     * 添加房间
     */
    @Transactional
    public void addRoom(RoomDto roomDto) {
        Room room = BeanUtil.toBean(roomDto, Room.class);
        Room database = lambdaQuery().eq(Room::getCode,room.getCode()).eq(Room::getFloorId,room.getFloorId()).one();
        if (database != null) {
            throw new RuntimeException("房间存在");
        }
        room.setCreateTime(LocalDateTime.now());
        room.setUpdateTime(LocalDateTime.now());
        room.setCreateBy(RequestHolder.getCurrentUserId());
        room.setUpdateBy(RequestHolder.getCurrentUserId());
        this.save(room);
        RoomType roomType = roomTypeService.getRoomTypeByTypeName(room.getTypeName());
        for(int i=1;i<=roomType.getBedCount();i++){
            BedDto bed = new BedDto();
            bed.setBedStatus(0);
            bed.setSort(1);
            bed.setRoomId(room.getId());
            bed.setBedNumber(room.getCode()+"-"+i);
            if(bedService.lambdaQuery().eq(Bed::getBedNumber,bed.getBedNumber()).exists()) {
                throw new RuntimeException(("床位已存在"));
            }
            bedService.createBed(bed);
        }
    }

    /**
     * 删除房间
     */
    public void deleteRoom(Long id) {
        this.removeById(id);
    }

    /**
     * 获取房间信息
     */
    public RoomVo getRoom(Long id) {
        Room room = this.getById(id);
        if (room == null) {
            return null;
        }
        RoomVo roomVo = BeanUtil.toBean(room, RoomVo.class);
        List<BedVo> bedVoList = bedMapper.getBedInfoByRoomId(id);
        if (bedVoList == null) {
            bedVoList = Collections.emptyList();
        }
        int totalBeds = bedVoList.size();
        int occupiedBeds = (int) bedVoList.stream()
                .filter(bedVo -> Integer.valueOf(1).equals(bedVo.getBedStatus()) || bedVo.getElderId() != null)
                .count();
        roomVo.setBedVoList(bedVoList);
        roomVo.setTotalBeds(totalBeds);
        roomVo.setOccupiedBeds(occupiedBeds);
        roomVo.setOccupancyRate(totalBeds == 0 ? 0D : occupiedBeds * 1.0D / totalBeds);
        return roomVo;
    }

    /**
     * 更新房间信息
     */
    public void updateRoom(RoomDto roomDto) {
        Room room = BeanUtil.toBean(roomDto, Room.class);
        room.setUpdateTime(LocalDateTime.now());
        room.setUpdateBy(RequestHolder.getCurrentUserId());
        this.updateById(room);
    }
}

