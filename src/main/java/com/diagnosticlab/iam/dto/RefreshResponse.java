
package com.diagnosticlab.iam.dto;

public class RefreshResponse {

    private String message;
    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private long expiresIn;

    public RefreshResponse(
            String message,
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresIn) {

        this.message = message;
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.tokenType = tokenType;
        this.expiresIn = expiresIn;
    }

    public String getMessage() {
        return message;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public long getExpiresIn() {
        return expiresIn;
    }
}
