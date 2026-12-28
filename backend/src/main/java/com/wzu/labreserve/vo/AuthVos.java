package com.wzu.labreserve.vo;

import java.util.List;

public class AuthVos {

    public record RegisterVO(Long id, String username, String nickname) {
    }

    public record CurrentUserVO(Long id, String username, String nickname, List<String> roles, List<String> permissions) {
    }

    public record LoginVO(String token, String tokenType, long expiresIn, CurrentUserVO user) {
    }
}
