package com.dylanhsu.warehouse.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS 設定。
 *
 * 開發時前端跑在 ng serve（localhost:4200/4300...），
 * 後端跑在 8080，屬於跨來源請求，要在這裡放行。
 *
 * 前端開發模式其實走 proxy.conf.json 轉發（同源，不會觸發 CORS），
 * 這份設定是給「直接打 8080」的情境用的：curl 測試、
 * 或前端 build 後由別的靜態伺服器托管時。
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                // 作品展示用，放行本機任意埠；正式環境要收斂成確切網域
                .allowedOriginPatterns("http://localhost:*", "http://127.0.0.1:*")
                .allowedMethods("GET", "POST", "PUT", "DELETE");
    }
}
