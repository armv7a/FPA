# Hook dependency compatibility audit

The FPA repository uses SHA-256 Git objects. With Git 2.34.1, both official upstreams clone as SHA-1 repositories. In a disposable SHA-256 superproject, `git submodule add --depth 1` cloned each repository but failed to stage either gitlink (exit 128). Both child HEADs resolved; the parent index contained no mode-160000 entries. A .gitmodules declaration alone would not pin a usable dependency for a fresh clone.

| Dependency | Upstream snapshot tested | Integration notes |
| --- | --- | --- |
| [LSPlant](https://github.com/LSPosed/LSPlant) | `43fbc8732477e87102cffffec3e31b6a23492318` | FPA has two Gradle modules with distinct CMake configurations, plus FPA-specific Java entry points. Retain those adapters and verify both output libraries separately. |
| [Pine](https://github.com/canyie/pine) | `216d910f18b18430a5d21c510affb221a9833a55` | The ARM64 prebuilt matches byte for byte (SHA-256: `d3e415243b80b866d2c75408cc9a26ba4fcab0775f798442f9a622097d845e0c`). Nine of the twelve vendored upstream Java files match after line-ending normalization; review the other three before replacing them. |

No dependency was switched and no runtime compatibility is claimed. To use the official URLs directly, first agree on a compatible superproject format (for example, a separate SHA-1 repository rather than rewriting this repository in place). Then pin reviewed revisions, verify a fresh recursive clone, build both LSPlant variants and Pine without cached AARs, and test the resulting backends on a device.
