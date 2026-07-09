package com.zzyl;

import com.huaweicloud.sdk.iotda.v5.IoTDAClient;
import com.huaweicloud.sdk.iotda.v5.model.ServiceCapability;
import com.huaweicloud.sdk.iotda.v5.model.ServiceProperty;
import com.huaweicloud.sdk.iotda.v5.model.ShowProductRequest;
import com.huaweicloud.sdk.iotda.v5.model.ShowProductResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {"spring.main.web-application-type=none"})
public class AlarmProductModelInspectTest {
    @Autowired
    private IoTDAClient client;

    @Test
    public void inspect() {
        String[] productIds = {
                "6a45d54c7f2e6c302f811750",
                "6a45d4767f2e6c302f811707",
                "6a45d3b8cbb0cf6bb96b16e0"
        };
        for (String productId : productIds) {
            ShowProductRequest request = new ShowProductRequest().withProductId(productId);
            ShowProductResponse response = client.showProduct(request);
            System.out.println("PRODUCT|" + productId + "|" + response.getName());
            if (response.getServiceCapabilities() == null) {
                continue;
            }
            for (ServiceCapability cap : response.getServiceCapabilities()) {
                if (cap.getProperties() == null) {
                    continue;
                }
                for (ServiceProperty prop : cap.getProperties()) {
                    System.out.println("PROPERTY|" + cap.getServiceId() + "|" + cap.getServiceType() + "|"
                            + prop.getPropertyName() + "|" + prop.getDescription() + "|" + prop.getDataType());
                }
            }
        }
    }
}
