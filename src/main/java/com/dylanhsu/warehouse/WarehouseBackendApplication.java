package com.dylanhsu.warehouse;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 倉儲大屏後端進入點。
 *
 * @EnableScheduling 讓 WarehouseSimulationService 的 @Scheduled
 * 每 5 秒推進一次模擬資料；少了這行排程不會啟動。
 */
@SpringBootApplication
@EnableScheduling
public class WarehouseBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(WarehouseBackendApplication.class, args);
    }
}
