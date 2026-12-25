package com.clone.youtube.gateway.dto;

import java.util.List;

public record User(
        String id,

        String username,

        String email,

        String firstname,

        String lastname,

        String picture,

        List<String> roles
) {
}
