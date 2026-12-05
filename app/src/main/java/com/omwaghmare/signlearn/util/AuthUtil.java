package com.omwaghmare.signlearn.util;

import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class AuthUtil {
    public static boolean validRegistration(String first,String last,String username,String password,String confirm){
        return nonEmpty(first)&&nonEmpty(last)&&nonEmpty(username)&&nonEmpty(password)&&password.length()>=8&&password.equals(confirm);
    }
    public static boolean nonEmpty(String s){return s!=null&&!s.trim().isEmpty();}
    public static String newSalt(){byte[] b=new byte[16];new SecureRandom().nextBytes(b);return Base64.getEncoder().encodeToString(b);}
    public static String hash(String password,String salt){
        try { PBEKeySpec spec=new PBEKeySpec(password.toCharArray(),Base64.getDecoder().decode(salt),120000,256);byte[] h=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();spec.clearPassword();return Base64.getEncoder().encodeToString(h); } catch(Exception e){throw new IllegalStateException(e);}
    }
    public static boolean verify(String password,String salt,String expected){return java.security.MessageDigest.isEqual(hash(password,salt).getBytes(java.nio.charset.StandardCharsets.UTF_8),expected.getBytes(java.nio.charset.StandardCharsets.UTF_8));}
    private AuthUtil(){}
}
