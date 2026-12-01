package fun.fpa;

import android.annotation.SuppressLint;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

import fun.fpa.ui.DialogInsets;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.documentfile.provider.DocumentFile;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import fun.fpa.R;
import fun.fpa.patcher.SignConfig;
import fun.fpa.provider.SignatureProvider;
import fun.fpa.utils.SystemFileSelector;
import fun.fpa.databinding.SignatureEditBinding;
import fun.fpa.databinding.SignaturePreEditBinding;


@SuppressLint("ResourceType")
public class SignatureManagerActivity extends AppCompatActivity {
    private LinearLayout ll;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        SignatureEditBinding editBinding = SignatureEditBinding.inflate(getLayoutInflater());
        ViewGroup root = (ViewGroup) editBinding.getRoot();
        DialogInsets.apply(root);
        editBinding.btnAdd.setOnClickListener(v -> SystemFileSelector.selectFiles(this.getString(R.string.signature_select_file_title),"*/*", this::preAddSign));

        ll = editBinding.signContent;

        updateList();
        setContentView(root);
    }
    /**
     * 更新List相关状态。
     */
    private void updateList(){
        ll.removeAllViews();
        List<SignConfig> sigConfigs = SignatureProvider.getSignatures();
        for (SignConfig config : sigConfigs) {
            if (!TextUtils.isEmpty(config.p_custom_id)){
                TextView sign_item = new TextView(this);
                sign_item.setText(this.getString(R.string.signature_item_format, config.name, config.alias));
                sign_item.setTextSize(18);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.topMargin = 32;
                lp.bottomMargin = 32;
                sign_item.setGravity(Gravity.CENTER);
                ll.addView(sign_item, lp);

                sign_item.setOnClickListener(v -> preEditSign(config));
            }
        }
    }
    public void preEditSign(SignConfig config) {
        edit(config, null);
    }

    public void preAddSign(DocumentFile doc) {
        edit(null, doc);
    }

    private void edit(SignConfig original, DocumentFile doc) {
        SignaturePreEditBinding form = SignaturePreEditBinding.inflate(LayoutInflater.from(this));
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.signature_edit_title)
                .setView(form.getRoot())
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.dialog_save, null);
        if (original != null) {
            form.signatureInputKey.setText(original.key);
            form.signatureInputAlias.setText(original.alias);
            form.signatureInputAliasKey.setText(original.aliasKey);
            form.signatureInputName.setText(original.name);
            builder.setNeutralButton(R.string.dialog_delete, (dialog, which) -> {
                try {
                    SignatureProvider.removeCustomSignature(original.p_custom_id);
                    updateList();
                } catch (Exception e) {
                    showError(e);
                }
            });
        }
        AlertDialog dialog = builder.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            SignConfig config = new SignConfig();
            config.key = form.signatureInputKey.getText().toString();
            config.alias = form.signatureInputAlias.getText().toString();
            config.aliasKey = form.signatureInputAliasKey.getText().toString();
            config.name = form.signatureInputName.getText().toString();
            try {
                if (original != null) {
                    config.path = original.path;
                    config.p_custom_id = original.p_custom_id;
                    SignatureProvider.updateCustomSignature(config);
                } else {
                    byte[] content;
                    try (InputStream in = this.getContentResolver().openInputStream(doc.getUri())) {
                        if (in == null) throw new IOException(this.getString(R.string.signature_open_failed));
                        ByteArrayOutputStream out = new ByteArrayOutputStream();
                        byte[] buf = new byte[8192];
                        for (int n; (n = in.read(buf)) != -1;) {
                            if (out.size() + n > 16 * 1024 * 1024) {
                                throw new IOException(this.getString(R.string.signature_size_limit));
                            }
                            out.write(buf, 0, n);
                        }
                        content = out.toByteArray();
                    }
                    SignatureProvider.addNewCustomSignature(config, content);
                }
                dialog.dismiss();
                updateList();
                Toast.makeText(this, R.string.signature_saved, Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                showError(e);
            }
        });
    }

    private void showError(Exception e) {
        String reason = e.getLocalizedMessage();
        Toast.makeText(this, this.getString(R.string.signature_save_failed_format,
                TextUtils.isEmpty(reason) ? e.getClass().getSimpleName() : reason), Toast.LENGTH_LONG).show();
    }
}
