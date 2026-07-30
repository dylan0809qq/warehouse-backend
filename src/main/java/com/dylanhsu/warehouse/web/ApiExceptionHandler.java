package com.dylanhsu.warehouse.web;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 把服務層丟出的業務例外轉成前端好處理的 400 回應。
 *
 * 回應格式統一是 {"message": "..."}，
 * 管理頁拿到後直接把 message 顯示給使用者（例如「庫存不足…」）。
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    /** 業務規則違反：查無資料、代碼重複、庫容/庫存不足… */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleBusinessRule(IllegalArgumentException ex) {
        return Map.of("message", ex.getMessage());
    }

    /** @Valid 欄位驗證失敗：回第一個錯誤欄位的訊息 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + " " + error.getDefaultMessage())
                .orElse("請求欄位驗證失敗");
        return Map.of("message", message);
    }
}
