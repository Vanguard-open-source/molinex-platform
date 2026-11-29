package com.molinex.platform.commercial.domain.model.valueobjects;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.HexFormat;
/** Private capability. Persistence stores only its digest; logs must never expose its value. */
public record PurchaseRecoveryToken(String value) {
 public PurchaseRecoveryToken { if(!isValid(value))throw new IllegalArgumentException("validation.identity.required"); }
 public static boolean isValid(String value){return value!=null&&value.matches("[A-Za-z0-9_-]{43,128}");}
 public String fingerprint(){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}catch(NoSuchAlgorithmException ex){throw new IllegalStateException(ex);}}
 public boolean matchesHash(String hash){return hash!=null&&MessageDigest.isEqual(hash.getBytes(StandardCharsets.US_ASCII),fingerprint().getBytes(StandardCharsets.US_ASCII));}
 @Override public String toString(){return "PurchaseRecoveryToken[REDACTED]";}
}
