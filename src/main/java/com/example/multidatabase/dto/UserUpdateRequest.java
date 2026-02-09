package com.example.multidatabase.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 用户更新请求
 */
@Data
public class UserUpdateRequest {

    @Size(min = 2, max = 50, message = "用户名长度需在2-50之间")
    private String name;

    @Email(message = "邮箱格式不正确")
    private String email;

    private Integer status;

    private String extra;
}
