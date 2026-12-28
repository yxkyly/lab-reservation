package com.wzu.labreserve.vo;

import java.time.LocalDateTime;
import java.util.List;

public class UserVos {

    public record UserVO(Long id, String username, String nickname, String email, Integer status,
                         List<String> roles, LocalDateTime createdAt) {
    }
}
