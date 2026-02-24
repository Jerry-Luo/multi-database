package com.example.multidatabase.dto;

import lombok.Data;

/**
 * 用户查询请求
 */
@Data
public class UserQueryRequest {

    private String name;

    private String email;

    private Integer status;

    private Integer pageNum = 1;

    private Integer pageSize = 10;
}
