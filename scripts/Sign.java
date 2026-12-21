import com.android.apksig.ApkSigner;
import com.android.apksig.ApkVerifier;
import java.io.*;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.*;

class Sign {
    public static void main(String[] args) throws Exception {
        KeyStore keys = KeyStore.getInstance("PKCS12");
        char[] password = "android".toCharArray();
        try (FileInputStream input = new FileInputStream(args[0])) {
            keys.load(input, password);
        }
        X509Certificate cert = (X509Certificate) keys.getCertificate("debug");
        ApkSigner.SignerConfig signer = new ApkSigner.SignerConfig.Builder("debug",
            (PrivateKey)keys.getKey("debug",password),List.of(cert)).build();
        File apk = new File(args[2]);
        new ApkSigner.Builder(List.of(signer)).setInputApk(new File(args[1]))
            .setAlignmentPreserved(true).setOutputApk(apk).setV4SigningEnabled(false).build().sign();
        ApkVerifier.Result result = new ApkVerifier.Builder(apk).build().verify();
        if (!result.isVerified() || !result.getSignerCertificates().contains(cert))
            throw new IOException(result.getAllErrors().toString());
        System.out.println("APK signature verified");
    }
}
