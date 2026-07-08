package com.zzyl.config;
import com.huaweicloud.sdk.core.auth.BasicCredentials;
import com.huaweicloud.sdk.core.auth.ICredential;
import com.huaweicloud.sdk.core.region.Region;
import com.huaweicloud.sdk.iotda.v5.IoTDAClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HuaWeiIotConfig {

    @Bean
    public IoTDAClient ioTDAClient() {
        ICredential auth = new BasicCredentials()
                .withAk("HPUATO2JJBRUZPTHVM86")
                .withSk("TDkuLbQYKMEgDrR76ipCzF2zu1CVQI8P69QcAjho")
                // 标准版/企业版需要使用衍生算法，基础版请删除配置"withDerivedPredicate"
                .withDerivedPredicate(BasicCredentials.DEFAULT_DERIVED_PREDICATE)
                .withProjectId("41dc547b346d4e02ae7d54f2d74f295f");

        String iotdaEndpoint = "f8fb3f9762.st1.iotda-app.cn-north-4.myhuaweicloud.com";

        return IoTDAClient.newBuilder()
                .withCredential(auth)
                // 标准版/企业版：需自行创建Region对象，基础版：请使用IoTDARegion的region对象，如"withRegion(IoTDARegion.CN_NORTH_4)"
                .withRegion(new Region("cn-north-4", iotdaEndpoint))
                // .withRegion(IoTDARegion.CN_NORTH_4)
                .build();
    }
}