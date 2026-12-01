# Hook dependencies

The superproject pins the official [LSPlant](https://github.com/LSPosed/LSPlant) and [Pine](https://github.com/canyie/pine) repositories as Git submodules. The Android library modules under `hook/` remain the FPA adapters, not separate copies of the upstream repositories.

LSPlant is compiled from `third_party/lsplant` by CMake, alongside the local FPA JNI adapter. The selected revision contains upstream Android 16 method-code reinitialization support. Pine uses the Java source and the matching upstream ARM64 `libpine.so` directly; the optional enhances library is not packaged. Previously saved backend ID 2 falls back to LSPlant when repatching. Existing APKs keep their embedded backend until repatched.

After cloning or switching revisions, run:

```sh
git submodule update --init -- third_party/lsplant third_party/pine
git -C third_party/lsplant submodule update --init --recursive -- lsplant/src/main/jni/external/dex_builder
```

An unrestricted recursive clone also fetches LSPlant’s test-only SSH repositories. They are not needed for FPA, and may be inaccessible; use the two commands above instead.

Use the revisions recorded by the superproject; do not use `--remote` as a build prerequisite. A GitHub source ZIP does not contain the checked-out submodules. For a dependency upgrade, review the adapter API and native build changes, update the gitlink, then rebuild both AARs and verify the final APK. A successful submodule checkout alone is not an Android runtime compatibility test.
