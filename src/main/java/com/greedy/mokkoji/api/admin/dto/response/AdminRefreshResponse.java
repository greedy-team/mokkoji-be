package com.greedy.mokkoji.api.admin.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

@Builder
public record AdminRefreshResponse(
        @Schema(example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...") String accessToken
) {

    public static AdminRefreshResponse of(final String accessToken) {
        return AdminRefreshResponse.builder()
                .accessToken(accessToken)
                .build();
    }
}
