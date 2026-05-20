package com.example.entity.vo.response;

import lombok.Data;

import java.util.Date;

/**
 * 登录验证成功的用户信息响应，当用户成功登录后，后端会将这些信息封装成AuthorizeVO对象并返回给前端，以便前端进行后续的用户认证和授权操作
 */
@Data
public class AuthorizeVO {
    String username;
    String role;
    String token;
    Date expire;
}
