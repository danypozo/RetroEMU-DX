cmake_minimum_required(VERSION 3.10.2)

project("libretro_bridge")

# Build RetroAchievements official rcheevos C library (v12.5.0, MIT license)
add_library(
    rcheevos
    STATIC
    rcheevos/src/rc_client.c
    rcheevos/src/rc_compat.c
    rcheevos/src/rc_libretro.c
    rcheevos/src/rc_util.c
    rcheevos/src/rc_version.c
    rcheevos/src/rapi/rc_api_common.c
    rcheevos/src/rapi/rc_api_editor.c
    rcheevos/src/rapi/rc_api_info.c
    rcheevos/src/rapi/rc_api_runtime.c
    rcheevos/src/rapi/rc_api_user.c
    rcheevos/src/rcheevos/alloc.c
    rcheevos/src/rcheevos/condition.c
    rcheevos/src/rcheevos/condset.c
    rcheevos/src/rcheevos/consoleinfo.c
    rcheevos/src/rcheevos/format.c
    rcheevos/src/rcheevos/lboard.c
    rcheevos/src/rcheevos/memref.c
    rcheevos/src/rcheevos/operand.c
    rcheevos/src/rcheevos/rc_validate.c
    rcheevos/src/rcheevos/richpresence.c
    rcheevos/src/rcheevos/runtime.c
    rcheevos/src/rcheevos/runtime_progress.c
    rcheevos/src/rcheevos/trigger.c
    rcheevos/src/rcheevos/value.c
    rcheevos/src/rhash/aes.c
    rcheevos/src/rhash/cdreader.c
    rcheevos/src/rhash/hash.c
    rcheevos/src/rhash/hash_disc.c
    rcheevos/src/rhash/hash_encrypted.c
    rcheevos/src/rhash/hash_rom.c
    rcheevos/src/rhash/hash_zip.c
    rcheevos/src/rhash/md5.c
)

set_target_properties(
    rcheevos
    PROPERTIES
    C_STANDARD 99
    C_STANDARD_REQUIRED ON
)

target_compile_definitions(
    rcheevos
    PUBLIC
    RC_DISABLE_LUA
    RC_CLIENT_SUPPORTS_HASH
)

target_include_directories(
    rcheevos
    PUBLIC
    ${CMAKE_CURRENT_SOURCE_DIR}
    ${CMAKE_CURRENT_SOURCE_DIR}/rcheevos/include
    ${CMAKE_CURRENT_SOURCE_DIR}/rcheevos/src
)

# Add native bridge library
add_library(
    libretro_bridge
    SHARED
    libretro_bridge.cpp
)

target_include_directories(
    libretro_bridge
    PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
    ${CMAKE_CURRENT_SOURCE_DIR}/rcheevos/include
    ${CMAKE_CURRENT_SOURCE_DIR}/rcheevos/src
)

# Link rcheevos and NDK libraries required for OpenGL ES, EGL, Bitmap lock/unlock, and logging
target_link_libraries(
    libretro_bridge
    rcheevos
    android
    log
    jnigraphics
    EGL
    GLESv3
    dl
)
