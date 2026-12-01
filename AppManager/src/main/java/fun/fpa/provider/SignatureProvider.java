package fun.fpa.provider;

import android.util.AtomicFile;
import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

import fun.fpa.FPAApp;
import fun.fpa.R;
import fun.fpa.patcher.SignConfig;
import fun.fpa.patcher.SigningKeys;

public class SignatureProvider {
    private static File directory() {
        return new File(FPAApp.appContext.getFilesDir(), "custom_jks");
    }

    private static AtomicFile configFile() {
        return new AtomicFile(new File(directory(), "config.json"));
    }

    private static JSONObject readConfig() throws Exception {
        AtomicFile file = configFile();
        try {
            return new JSONObject(new String(file.readFully(), StandardCharsets.UTF_8));
        } catch (FileNotFoundException e) {
            if (file.getBaseFile().exists()) throw e;
            return new JSONObject();
        } catch (JSONException e) {
            // Parser diagnostics can contain the input, including stored credentials.
            throw new IOException("Invalid custom signing configuration");
        }
    }

    private static void save(JSONObject json) throws Exception {
        AtomicFile file = configFile();
        FileOutputStream out = file.startWrite();
        try {
            out.write(json.toString().getBytes(StandardCharsets.UTF_8));
            file.finishWrite(out);
        } catch (Exception e) {
            file.failWrite(out);
            throw e;
        }
    }

    public static List<SignConfig> getSignatures() {
        List<SignConfig> signatures = new ArrayList<>();
        SignConfig test = new SignConfig();
        test.name = FPAApp.appContext.getString(R.string.signature_public_test);
        test.path = "asset://target-signing/public-test.p12";
        test.alias = "fpa-target-test";
        test.key = test.aliasKey = "public-test";
        signatures.add(test);
        try {
            JSONObject json = readConfig();
            Iterator<String> keys = json.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                JSONObject item = json.getJSONObject(key);
                SignConfig config = new SignConfig();
                config.path = item.getString("path");
                config.name = item.getString("name");
                config.key = item.getString("key");
                config.alias = item.getString("alias");
                config.aliasKey = item.getString("aliaskey");
                config.p_custom_id = key;
                signatures.add(config);
            }
        } catch (Exception e) {
            Log.w("SignatureProvider", "Could not read custom signing configuration");
        }
        return signatures;
    }

    public static void removeCustomSignature(String id) throws Exception {
        JSONObject json = readConfig();
        json.remove(id);
        save(json);
        // New entries use UUIDs; previous versions used String.valueOf(Math.random()).
        if (id.matches("[a-f0-9-]{36}|0[.][0-9]+|[0-9][.][0-9]+E-[0-9]+")) {
            new File(directory(), id).delete();
        }
    }

    private static JSONObject item(SignConfig config) throws Exception {
        return new JSONObject().put("path", config.path).put("name", config.name)
                .put("key", config.key).put("alias", config.alias).put("aliaskey", config.aliasKey);
    }

    public static void updateCustomSignature(SignConfig config) throws Exception {
        SigningKeys.load(config);
        JSONObject json = readConfig();
        json.getJSONObject(config.p_custom_id);
        save(json.put(config.p_custom_id, item(config)));
    }

    public static void addNewCustomSignature(SignConfig config, byte[] content) throws Exception {
        SigningKeys.load(content, config);
        JSONObject json = readConfig();
        File dir = directory();
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot create keystore directory");
        String id = UUID.randomUUID().toString();
        File file = new File(dir, id);
        config.path = file.getAbsolutePath();
        try {
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(content);
            }
            save(json.put(id, item(config)));
        } catch (Exception e) {
            file.delete();
            throw e;
        }
    }
}
