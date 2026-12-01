#!/usr/bin/env bash
# bash run-signing-fixture.sh /path/to/bcprov.jar
set -eu
bc=$(realpath "${1:?pass a local bcprov jar path}")
root=$(git -C "$(dirname "$0")" rev-parse --show-toplevel)
cd "$root"
d=$(mktemp -d); trap 'rm -rf "$d"' EXIT
keytool -genkeypair -alias fixture -keyalg RSA -keystore "$d/test.p12" -storetype JKS -dname CN=Fixture -storepass storepass -keypass keypass
keytool -exportcert -alias fixture -keystore "$d/test.p12" -storepass storepass -file "$d/test.cer"
keytool -importcert -noprompt -alias trusted -file "$d/test.cer" -keystore "$d/test.p12" -storepass storepass
keytool -importkeystore -srckeystore "$d/test.p12" -srcstorepass storepass -srcalias fixture -srckeypass keypass -destkeystore "$d/test.jks" -deststoretype pkcs12 -deststorepass storepass -destkeypass storepass
# Substitute only Android asset access; the file, parser and crypto code are production code.
cat > "$d/FPAApp.java" <<'JAVA'
package fun.fpa;
public class FPAApp {
    public static final FPAApp appContext = new FPAApp();
    public FPAApp getAssets() { return this; }
    public java.io.InputStream open(String asset) throws java.io.IOException {
        return new java.io.FileInputStream("AppManager/src/main/assets/" + asset);
    }
}
JAVA
javac -d "$d" "$d/FPAApp.java" AppManager/src/main/java/fun/fpa/patcher/{SignConfig,SigningKeys}.java AppManager/src/test/java/fun/fpa/patcher/SigningKeysFixture.java
java -cp "$d:$bc" fun.fpa.patcher.SigningKeysFixture "$d/test.p12" "$d/test.jks"
