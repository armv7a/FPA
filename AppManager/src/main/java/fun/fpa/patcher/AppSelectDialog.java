package fun.fpa.patcher;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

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

/**
 * AppSelectDialog 对话框，负责相关配置或提示交互。
 */
@SuppressLint("ResourceType")
public class AppSelectDialog {


    /**
     * 创建AppSelectDialog相关内容。
     */
    public static void createAppSelectDialog(Context context){
        var mDialog = new AppSelectDialog();
        mDialog.mContext = context;
        mDialog.provider = IAppInfoProvider.checkAndGetProvider(context);
        mDialog.show();
    }

    private Context mContext;
    private List<IAppInfoProvider.AppInfo> appList = new ArrayList<>();
    private List<IAppInfoProvider.AppInfo> visibleApps = new ArrayList<>();
    private IAppInfoProvider provider;
    /**
     * 初始化AppSelectDialog实例。
     */
    private AppSelectDialog(){

    }

    /**
     * 处理show相关逻辑。
     */
    private void show(){
        appList = provider.queryAllAppInfo();
        Dialog full_screen_dialog = new Dialog(mContext, R.style.Theme_FPA_Dialog_FullScreen);

        ApplistRootBinding rootBinding = ApplistRootBinding.inflate(LayoutInflater.from(mContext), new FrameLayout(mContext), false);
        rootBinding.pickerBack.setOnClickListener(v -> full_screen_dialog.dismiss());

        var adapter = new RecyclerView.Adapter<>() {
            /**
             * 处理onCreateViewHolder相关回调。
             */
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                PickerAppRowBinding itemBinding = PickerAppRowBinding.inflate(LayoutInflater.from(mContext), parent, false);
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
                item.appitemVersion.setText(mContext.getString(R.string.main_app_version_format, appInfo.versionName, String.valueOf(appInfo.versionCode)));
                item.appitemPkgname.setText(appInfo.packageName);

                item.appitemIcon.setImageDrawable(provider.getAppIconByPackageName(appInfo.packageName));

                holder.itemView.setOnClickListener(v-> {
                    full_screen_dialog.dismiss();
                    Patcher_PrePatch.doProcess(mContext, appInfo.apkPath, appInfo.splitPath, false);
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

        rootBinding.applistRootList.setLayoutManager(new LinearLayoutManager(mContext));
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
            rootBinding.pickerCount.setText(mContext.getResources().getQuantityString(R.plurals.picker_result_count, count, count));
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

        full_screen_dialog.setContentView(rootBinding.getRoot());
        full_screen_dialog.show();
    }


    static boolean matches(boolean system, String label, String pkg, boolean includeSystem, String query) {
        return (!system || includeSystem) && (query.isEmpty()
                || (label != null && label.toLowerCase(Locale.ROOT).contains(query))
                || (pkg != null && pkg.toLowerCase(Locale.ROOT).contains(query)));
    }
}
