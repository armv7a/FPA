cmake_minimum_required(VERSION 3.28)
project(fpa_lsplant)

set(CMAKE_CXX_STANDARD 23)
set(DOBBY_GENERATE_SHARED OFF CACHE INTERNAL "" FORCE)
set(Plugin.SymbolResolver ON CACHE INTERNAL "" FORCE)
add_subdirectory(dobby)

add_library(xz_static STATIC xzutils/xz_crc32.c xzutils/xz_crc64.c
        xzutils/xz_dec_lzma2.c xzutils/xz_dec_stream.c)

set(upstream_jni "${CMAKE_CURRENT_SOURCE_DIR}/../../../../../third_party/lsplant/lsplant/src/main/jni")
if (NOT DEFINED DEBUG_SYMBOLS_PATH)
    set(DEBUG_SYMBOLS_PATH "${CMAKE_BINARY_DIR}/symbols")
endif()
# Older Prefab generators create cxx::cxx but do not register its std module providers.
find_package(cxx REQUIRED CONFIG)
get_target_property(cxx_headers cxx::cxx INTERFACE_INCLUDE_DIRECTORIES)
include("${cxx_headers}/prefab/cmake-config.cmake")
add_subdirectory("${upstream_jni}" upstream-lsplant)

foreach(target lsplant lsplant_static)
    if (TARGET ${target})
        target_sources(${target} PRIVATE lsplant_bridge.cpp elfutils/elf_util.cpp)
        target_include_directories(${target} PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}")
        target_compile_definitions(${target} PRIVATE LOG_TAG="FPALSPlant")
        target_link_libraries(${target} PRIVATE dobby_static xz_static)
    endif()
endforeach()
