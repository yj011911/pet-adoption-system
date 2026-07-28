package com.example;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice // 1. 标记为全局控制器通知
public class GlobalExceptionHandler {

    // 2. 捕获所有未处理的异常
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e, HttpServletResponse response){
        e.printStackTrace (); // 在控制台打印详细错误，方便调试
        response.setStatus(500); // 同步设置 HTTP 状态码，避免前端误判为成功
        return Result.error("服务器内部错误" + e.getMessage());
    }

    // 3. 可以针对特定异常做处理（例如校验参数失败）
    @ExceptionHandler(IllegalArgumentException.class)
    public Result<Void> handleIllegalArgumentException(IllegalArgumentException e, HttpServletResponse response){
        // 强制将 HTTP 状态码改为 400 （Bad Request)
        response.setStatus(400);
        return Result.error( 400, e.getMessage());
    }

    // 专门处理 @Valid 校验失败的异常
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Map<String, String>> handleValidationExceptions(MethodArgumentNotValidException ex, HttpServletResponse response) {
        Map<String, String> errors = new HashMap<> ();
        ex.getBindingResult ().getFieldErrors ().forEach ( error ->
                errors.put ( error.getField (), error.getDefaultMessage () ));
        response.setStatus(400); // 同步设置 HTTP 状态码，避免前端误判为成功
        return Result.error( 400, "参数校验失败：" + errors);
    }

    // 上传文件超过 Spring 限制：返回友好提示而非 500
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<Void> handleMaxUploadSize(MaxUploadSizeExceededException e, HttpServletResponse response) {
        response.setStatus(400);
        return Result.error(400, "图片过大，单张图片不能超过 5MB");
    }


}
