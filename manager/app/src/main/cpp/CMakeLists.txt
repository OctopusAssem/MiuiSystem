# For more information about using CMake with Android Studio, read the
# documentation: https://d.android.com/studio/projects/add-native-code.html

# Sets the minimum version of CMake required to build the native library.
cmake_minimum_required(VERSION 3.18.1)

project("miui_sys")

add_library(miui_sys_bridge
        SHARED
        jni.c
        ksu.c
        legacy.c
)

target_include_directories(miui_sys_bridge PRIVATE .)

find_library(log-lib log)

target_link_libraries(
        miui_sys_bridge
        ${log-lib}
)

find_package(cxx REQUIRED CONFIG)
link_libraries(cxx::cxx)

add_library(miui_sys_helper SHARED adbroot.cc)
target_link_libraries(miui_sys_helper ${log-lib})
