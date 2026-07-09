package com.zzyl.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NursingTaskDto {

    private Integer taskId;
    private Long realServerTime; // 实际服务时间
    private String mark;
    private String taskImage; // 执行图片
    private String reason; // 取消原因
}
