package es.futsal.goles;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;

/**
 * Cifra un texto para que solo lo lea quien tenga la clave privada (no está en el repositorio ni en la app).
 * Hace falta porque lo que se guarda en la web lo puede leer cualquiera.
 * Formato: "1.claveAES.iv.texto" en base64: AES-256-GCM, con la clave AES cifrada con RSA-OAEP (SHA-256).
 */
final class Sealed {
    private static final String PUBLIC_KEY = "MIIBojANBgkqhkiG9w0BAQEFAAOCAY8AMIIBigKCAYEAtnbhkIeJ2KzW75CfSD0D+3PY2x2Zgeai0mBn40PPJfBXf0"
            + "fs3WhAbrHhY2nDkNKHKj7li0omzLNtrXe/eDPp3vy8rfDa2ho7UebdDLB/ZJamhETFS/N0qWqTOcL4MiqFxE9snNIt"
            + "dAegbfnUem7LScLFCMrxkBSeUe3J9X2gx8W0Qnw1t0w5bnwpLnoVTEN4iygJn/JHXZVnT9JPQrbspisGm0cAVdNahU"
            + "ou1WIvGD2lXjoa9Bku9aC9D0nf65g6hlJ53V/wDS2LqsdOO5PX3E18Xda74iom/ia2n9KgIMeS6I2ExSQ59gzk1Kcj"
            + "rfpWmvo4A7J92vIMzl4ArGMJ5i3RFe32bWbJKY6aP3e46Xr+5r02ayktFTdzgnov8FZiDjt2FG5+1gfh83BJ9cSeUr"
            + "N43cO16+CW4EjGwJY1fvsglYMTwPfBxlYmSzEcjUGvYAJSgwbLGL6HG9assYWbV89CH5zbC/G1IWWK+weDNIDPFdc4"
            + "ZNUTd3G5Uc0HtbM3AgMBAAE=";

    private Sealed() { }

    /** bind: a qué partido pertenece; no se puede pasar a otro sin que falle al leerlo. */
    static String seal(String text, String bind) throws Exception {
        return seal(text, bind, KeyFactory.getInstance("RSA")
                .generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(PUBLIC_KEY))));
    }

    static String seal(String text, String bind, PublicKey key) throws Exception {
        KeyGenerator gen = KeyGenerator.getInstance("AES");
        gen.init(256);
        SecretKey aes = gen.generateKey();
        byte[] iv = new byte[12];
        new SecureRandom().nextBytes(iv);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, aes, new GCMParameterSpec(128, iv));
        c.updateAAD(bind.getBytes(StandardCharsets.UTF_8));
        byte[] body = c.doFinal(text.getBytes(StandardCharsets.UTF_8));
        Cipher rsa = Cipher.getInstance("RSA/ECB/OAEPPadding");
        rsa.init(Cipher.ENCRYPT_MODE, key,
                new OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT));
        Base64.Encoder b64 = Base64.getEncoder();
        return "1." + b64.encodeToString(rsa.doFinal(aes.getEncoded())) + "." + b64.encodeToString(iv) + "."
                + b64.encodeToString(body);
    }
}
