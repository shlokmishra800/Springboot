package net.engineeringDigest.journal.app.utils;

public class JwtUtil {

    public String generateToken(String username){
        Map<String  , Object> claims = new HashMap<>();
        return createToken(claims, username);
    }
    private String CreateToken(Map<String , Object> claims , String subject){
        return Jwt.builder()
        .claimms(claims)
        .subject(subject)
        .header().empty().add("typ","JWT")
        .and()
        .issuedAt(new Data(System.currentTimeMillis()))
        .expiration(new Data (System.CurrentTimeMillis() + 1000 *60 *5))
        .signWith(getSigningKey())
        .compact();

    }
}
