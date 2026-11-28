package com.ifpr.backend.security;

import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private static final String EMISSOR = "sistema-financeiro";
    private final MACSigner signer;
    private final MACVerifier verifier;
    private final Duration validade;

    public JwtService(@Value("${app.auth.jwt-secret}") String segredo,
            @Value("${app.auth.access-expiration}") Duration validade) {
        try {
            byte[] chave = Base64.getDecoder().decode(segredo);
            signer = new MACSigner(chave);
            verifier = new MACVerifier(chave);
        } catch (IllegalArgumentException | JOSEException erro) {
            throw new IllegalArgumentException("Configure JWT_SECRET_BASE64 com pelo menos 32 bytes aleatórios em Base64.");
        }
        if (validade.toSeconds() < 1) {
            throw new IllegalArgumentException("A validade do access token deve ser positiva.");
        }
        this.validade = validade;
    }

    public String gerar(long usuarioId, String credencial) {
        Instant agora = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(EMISSOR)
                .subject(Long.toString(usuarioId))
                .claim("sid", credencial)
                .issueTime(Date.from(agora))
                .expirationTime(Date.from(agora.plus(validade)))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.HS256)
                .type(new JOSEObjectType("at+jwt")).build(), claims);
        try {
            jwt.sign(signer);
            return jwt.serialize();
        } catch (JOSEException erro) {
            throw new IllegalStateException("Não foi possível assinar o JWT.", erro);
        }
    }

    public Acesso validar(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm()) || !jwt.verify(verifier)) {
                return null;
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            if (!EMISSOR.equals(claims.getIssuer()) || claims.getExpirationTime() == null
                    || !claims.getExpirationTime().toInstant().isAfter(Instant.now())) {
                return null;
            }
            return new Acesso(Long.parseLong(claims.getSubject()), claims.getStringClaim("sid"));
        } catch (ParseException | JOSEException | IllegalArgumentException erro) {
            return null;
        }
    }

    public record Acesso(long usuarioId, String credencial) {}
}
