package com.nexaservices.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorResponseTest {

    @Test
    void createsACompleteTimestampedApiError() {
        var response = ErrorResponse.of(400, "Bad Request", "name: must not be blank");

        assertThat(response.status()).isEqualTo(400);
        assertThat(response.error()).isEqualTo("Bad Request");
        assertThat(response.message()).isEqualTo("name: must not be blank");
        assertThat(response.timestamp()).isNotNull();
    }
}
