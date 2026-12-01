package fun.fpa.patcher;

import java.io.*;
import java.nio.file.*;
import java.security.*;

/** Run via run-signing-fixture.sh with a local bcprov jar for the host BKS provider. */
public final class SigningKeysFixture {
    static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
    static void signs(KeyStore.PrivateKeyEntry entry) throws Exception {
        byte[] challenge = {1, 2, 3};
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(entry.getPrivateKey()); s.update(challenge); byte[] sig = s.sign();
        s.initVerify(entry.getCertificate()); s.update(challenge);
        check(s.verify(sig), "key and certificate do not match");
    }
    static void fails(byte[] data, SignConfig c, String hint) throws Exception {
        try { SigningKeys.load(data, c); throw new AssertionError("accepted bad " + hint); }
        catch (IOException | GeneralSecurityException expected) {
            check(expected.getMessage().contains(hint), "missing " + hint + ": " + expected);
        }
    }
    public static void main(String[] args) throws Exception {
        SignConfig c = new SignConfig(); c.alias = "fixture"; c.key = "storepass"; c.aliasKey = "keypass";
        c.path = args[0]; byte[] jks = Files.readAllBytes(Paths.get(c.path));
        signs(SigningKeys.load(c));
        c.aliasKey = "incorrect"; fails(jks, c, "key password");
        c.key = "incorrect"; fails(jks, c, "store password");
        c.key = "storepass"; c.alias = "absent"; fails(jks, c, "alias");
        c.alias = "trusted"; fails(jks, c, "private key");
        c.alias = "fixture"; c.aliasKey = "  "; byte[] p12 = Files.readAllBytes(Paths.get(args[1]));
        KeyStore.PrivateKeyEntry entry = SigningKeys.load(p12, c); signs(entry);
        c.path = args[1]; signs(SigningKeys.load(c));
        Security.addProvider((Provider) Class.forName("org.bouncycastle.jce.provider.BouncyCastleProvider").getConstructor().newInstance());
        KeyStore bks = KeyStore.getInstance("BKS"); bks.load(null, null);
        bks.setKeyEntry(c.alias, entry.getPrivateKey(), c.key.toCharArray(), entry.getCertificateChain());
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(); bks.store(bytes, c.key.toCharArray());
        signs(SigningKeys.load(bytes.toByteArray(), c));
        jks[jks.length - 1] ^= 1; fails(jks, c, "store password");
        fails(new byte[]{0, 1, 2}, c, "format");
        c.path = "asset://target-signing/public-test.p12"; c.alias = "fpa-target-test"; c.key = "public-test";
        signs(SigningKeys.load(c));
        System.out.println("PASS bundled asset, JKS, PKCS12, BKS: sign/verify, password fallback, alias/type, integrity and unknown format");
    }
}
