package com.omwaghmare.signlearn.util;
import org.junit.Test;import static org.junit.Assert.*;
public class AuthUtilTest {
 @Test public void registrationValidation(){assertTrue(AuthUtil.validRegistration("A","B","user","password1","password1"));assertFalse(AuthUtil.validRegistration("A","B","user","short","short"));assertFalse(AuthUtil.validRegistration("A","B","user","password1","password2"));}
 @Test public void saltedHashChecksCredentials(){String salt=AuthUtil.newSalt();String hash=AuthUtil.hash("password1",salt);assertTrue(AuthUtil.verify("password1",salt,hash));assertFalse(AuthUtil.verify("otherpass",salt,hash));assertNotEquals(hash,AuthUtil.hash("password1",AuthUtil.newSalt()));}
}
