package fun.fpa.patcher;

import android.annotation.SuppressLint;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import fun.fpa.R;
import fun.fpa.databinding.PickerAppRowBinding;
import fun.fpa.databinding.ApplistRootBinding;
import fun.fpa.provider.IAppInfoProvider;


@SuppressLint("ResourceType")
public class InstalledAppsActivity extends AppCompatActivity {
    public static final String APK_PATH = "apk_path";
    public static final String SPLIT_PATHS = "split_paths";
    private final List<IAppInfoProvider.AppInfo> visibleApps = new ArrayList<>();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        var provider = IAppInfoProvider.checkAndGetProvider(this);
        var appList = provider.queryAllAppInfo();
        ApplistRootBinding rootBinding = ApplistRootBinding.inflate(getLayoutInflater());
        rootBinding.pickerBack.setOnClickListener(v -> finish());

        var adapter = new RecyclerView.Adapter<>() {
            /**
             * 处理onCreateViewHolder相关回调。
             */
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                PickerAppRowBinding itemBinding = PickerAppRowBinding.inflate(getLayoutInflater(), parent, false);
                return new RecyclerView.ViewHolder(itemBinding.getRoot()) {
                };
            }

            /**
             * 处理onBindViewHolder相关回调。
             */
            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                IAppInfoProvider.AppInfo appInfo = visibleApps.get(position);
                PickerAppRowBinding item = PickerAppRowBinding.bind(holder.itemView);

                item.appitemName.setText(appInfo.name);
                item.appitemVersion.setText(getString(R.string.main_app_version_format, appInfo.versionName, String.valueOf(appInfo.versionCode)));
                item.appitemPkgname.setText(appInfo.packageName);

                item.appitemIcon.setImageDrawable(provider.getAppIconByPackageName(appInfo.packageName));

                holder.itemView.setOnClickListener(v-> {
                    Intent result = new Intent().putExtra(APK_PATH, appInfo.apkPath);
                    if (appInfo.splitPath != null) result.putStringArrayListExtra(SPLIT_PATHS, new ArrayList<>(appInfo.splitPath));
                    setResult(RESULT_OK, result);
                    finish();
                });
            }

            /**
             * 获取ItemCount相关信息。
             */
            @Override
            public int getItemCount() {
                return visibleApps.size();
            }
        };

        rootBinding.applistRootList.setLayoutManager(new LinearLayoutManager(this));
        rootBinding.applistRootList.setAdapter(adapter);

        Runnable applyFilters = () -> {
            String query = rootBinding.applistRootSearchEdit.getText().toString().trim().toLowerCase(Locale.ROOT);
            boolean includeSystem = rootBinding.showSystemApps.isChecked();
            visibleApps.clear();
            for (var app : appList) {
                if (matches(app.isSystemApp, app.name, app.packageName, includeSystem, query)) visibleApps.add(app);
            }
            adapter.notifyDataSetChanged();
            int count = visibleApps.size();
            rootBinding.pickerCount.setText(getResources().getQuantityString(R.plurals.picker_result_count, count, count));
            rootBinding.emptyResults.setVisibility(visibleApps.isEmpty() ? View.VISIBLE : View.GONE);
        };
        rootBinding.showSystemApps.setOnCheckedChangeListener((button, checked) -> applyFilters.run());
        applyFilters.run();
        rootBinding.applistRootSearchEdit.addTextChangedListener(new TextWatcher() {
            /**
             * 处理beforeTextChanged相关逻辑。
             */
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            /**
             * 处理onTextChanged相关回调。
             */
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }

            /**
             * 处理afterTextChanged相关逻辑。
             */
            @Override
            public void afterTextChanged(Editable s) {
                applyFilters.run();
            }
        });

        setContentView(rootBinding.getRoot());
    }


    static boolean matches(boolean system, String label, String pkg, boolean includeSystem, String query) {
        return (!system || includeSystem) && (query.isEmpty()
                || (label != null && label.toLowerCase(Locale.ROOT).contains(query))
                || (pkg != null && pkg.toLowerCase(Locale.ROOT).contains(query)));
    }
}
