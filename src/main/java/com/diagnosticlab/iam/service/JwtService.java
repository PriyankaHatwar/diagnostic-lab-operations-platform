
package com.diagnosticlab.iam.service;

import java.time.Instant;
import java.util.Base64;
import java.util.Date;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

@Service
public class JwtService {

    private final SecretKey secretKey;
    private final long expiration;
    private final String issuer;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.access-token-expiration}") long expiration,
            @Value("${app.jwt.issuer}") String issuer) {

        byte[] keyBytes = Base64.getDecoder().decode(secret);

        this.secretKey = new SecretKeySpec(
                keyBytes, "HmacSHA256");

        this.expiration = expiration;
        this.issuer = issuer;
    }

    public String generateAccessToken(
            Long userId,
            String email,
            long tokenVersion) {

        Instant now = Instant.now();

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(userId.toString())
                .issuer(issuer)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusMillis(expiration)))
                .claim("email", email)
                .claim("token_version", tokenVersion)
                .build();

        try {
            SignedJWT signedJWT = new SignedJWT(
                    new JWSHeader(JWSAlgorithm.HS256),
                    claims);

            signedJWT.sign(new MACSigner(secretKey.getEncoded()));

            return signedJWT.serialize();

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to generate access token.", exception);
        }
    }
}
