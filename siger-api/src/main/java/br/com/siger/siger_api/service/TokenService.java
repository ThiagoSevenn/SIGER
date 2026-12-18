package br.com.siger.siger_api.service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTCreationException;
import com.auth0.jwt.exceptions.JWTVerificationException;

import br.com.siger.siger_api.model.User;

@Service
public class TokenService {

    @Value("${spring.security.token.secret}")
    private String secret;

    @Value("${spring.security.token.access-token-expiration}")
    private long accessTokenExpirationSeconds;

    public String generateAccessToken(User user){
        try{
            Algorithm algorithm = Algorithm.HMAC256(secret);

            List<String> authorities = user.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();

            String token = JWT.create()
                    .withIssuer("siger-api")
                    .withSubject(user.getEmail())
                    .withClaim("authorities", authorities)
                    .withExpiresAt(genAccessTokenExpirationDate())
                    .sign(algorithm);
            return token;
        }
        catch(JWTCreationException e){
            throw new RuntimeException("Error while generating access token", e);
        }
    }

    public String validateToken(String token){
        try{
            Algorithm algorithm = Algorithm.HMAC256(secret);
            return JWT.require(algorithm)
                    .withIssuer("siger-api")
                    .build()
                    .verify(token)
                    .getSubject();
        }
        catch(JWTVerificationException e){
            return "";
        }
    }

    private Instant genAccessTokenExpirationDate(){
        return LocalDateTime.now().plusSeconds(accessTokenExpirationSeconds).toInstant(ZoneOffset.of("-03:00"));
    }

}
