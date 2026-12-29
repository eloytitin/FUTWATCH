package es.futsal.goles;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.spec.MGF1ParameterSpec;
import java.util.Base64;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.crypto.spec.SecretKeySpec;
import org.junit.Test;

/** Las anécdotas van a una web pública: solo se pueden leer con la clave privada. */
public class SealedTest {
    private static final String TEXT = "[\"Óscar falló a puerta vacía\"]";

    private static String open(String sealed, String bind, KeyPair k) throws Exception {
        String[] p = sealed.split("\\.");
        assertEquals("1", p[0]);
        Base64.Decoder d = Base64.getDecoder();
        Cipher rsa = Cipher.getInstance("RSA/ECB/OAEPPadding");
        rsa.init(Cipher.DECRYPT_MODE, k.getPrivate(),
                new OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT));
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(rsa.doFinal(d.decode(p[1])), "AES"),
                new GCMParameterSpec(128, d.decode(p[2])));
        c.updateAAD(bind.getBytes(StandardCharsets.UTF_8));
        return new String(c.doFinal(d.decode(p[3])), StandardCharsets.UTF_8);
    }

    private static KeyPair keys() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        return g.generateKeyPair();
    }

    @Test public void soloSeAbreConLaClavePrivada() throws Exception {
        KeyPair k = keys();
        assertEquals(TEXT, open(Sealed.seal(TEXT, "123", k.getPublic()), "123", k));
    }

    @Test(expected = AEADBadTagException.class) public void noValeParaOtroPartido() throws Exception {
        KeyPair k = keys();
        open(Sealed.seal(TEXT, "123", k.getPublic()), "456", k);
    }

    @Test public void conLaClaveDeLaAppNoSeVeElTexto() throws Exception {
        String a = Sealed.seal(TEXT, "123"), b = Sealed.seal(TEXT, "123");
        assertFalse(a.contains("puerta"));
        assertNotEquals(a, b);
        String out = System.getProperty("sealed.out");   // para probar el lector de la portada con un texto cifrado aquí
        if (out != null) java.nio.file.Files.write(java.nio.file.Paths.get(out), a.getBytes(StandardCharsets.UTF_8));
    }
}
