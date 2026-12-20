#include <jni.h>
#include <android/log.h>
#include <android/bitmap.h>
#include <dlfcn.h>
#include <string.h>
#include <stdlib.h>
#include <stdio.h>
#include <stdint.h>
#include <stdbool.h>
#include <sys/stat.h>
#include <dirent.h>
#include <string>
#include <vector>
#include <deque>
#include <mutex>
#include <atomic>
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES2/gl2.h>
#include <GLES2/gl2ext.h>
#include <GLES3/gl3.h>
#include <android/native_window.h>
#include <android/native_window_jni.h>
#include <unistd.h>
#include <inttypes.h>
#include <fcntl.h>
#include <setjmp.h>
#include <signal.h>
#include <unwind.h>
#include <unordered_map>
#include "libretro.h"
#include "rcheevos/include/rc_client.h"
#include "rcheevos/include/rc_consoles.h"
#include "rcheevos/include/rc_hash.h"
#include "rcheevos/src/rc_libretro.h"

#ifndef RETRO_HW_CONTEXT_OPENGL_ES
#define RETRO_HW_CONTEXT_OPENGL_ES RETRO_HW_CONTEXT_OPENGLES3
#endif

#define LOG_TAG "LibretroBridge"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, LOG_TAG, __VA_ARGS__)

// Native Crash Guard to prevent process aborts/restarts during core unload or deinit
static sigjmp_buf g_core_cleanup_jmp;
static volatile sig_atomic_t g_guarding_core_cleanup = 0;

// Global phase tracking and frame counters for crash diagnostics
static std::atomic<const char*> g_last_phase{"IDLE"};
static std::atomic<uint64_t> g_total_frames_executed{0};
static char g_last_core_log[256] = "None";

// Core default variables map captured from RETRO_ENVIRONMENT_SET_VARIABLES / SET_CORE_OPTIONS
static std::unordered_map<std::string, std::string> g_core_default_vars;
static std::unordered_map<std::string, std::vector<std::string>> g_core_option_values;
static std::mutex g_core_default_vars_mutex;

void ra_on_core_memory_maps(const struct retro_memory_map* mmap);
void ra_do_frame_locked();
void ra_on_reset();
void ra_on_unload_game_or_core();

static const char* select_core_option_value(const std::string& key, std::initializer_list<const char*> candidates, const char* fallback) {
    std::lock_guard<std::mutex> lock(g_core_default_vars_mutex);
    auto it = g_core_option_values.find(key);
    if (it != g_core_option_values.end() && !it->second.empty()) {
        // 1. Exact match
        for (const char* cand : candidates) {
            for (const auto& allowed : it->second) {
                if (allowed == cand) return allowed.c_str();
            }
        }
        // 2. Case-insensitive match
        for (const char* cand : candidates) {
            std::string cand_lower(cand);
            for (auto& c : cand_lower) c = (char)tolower(c);
            for (const auto& allowed : it->second) {
                std::string allowed_lower = allowed;
                for (auto& c : allowed_lower) c = (char)tolower(c);
                if (allowed_lower == cand_lower) return allowed.c_str();
            }
        }
        // 3. Substring match (e.g. "Touch" inside "Touchscreen" or "top/bottom")
        for (const char* cand : candidates) {
            std::string cand_lower(cand);
            for (auto& c : cand_lower) c = (char)tolower(c);
            for (const auto& allowed : it->second) {
                std::string allowed_lower = allowed;
                for (auto& c : allowed_lower) c = (char)tolower(c);
                if (allowed_lower.find(cand_lower) != std::string::npos) return allowed.c_str();
            }
        }
    }
    return fallback;
}

static const char* select_closest_numeric_core_option(const std::string& key, double target, const char* fallback) {
    std::lock_guard<std::mutex> lock(g_core_default_vars_mutex);
    auto it = g_core_option_values.find(key);
    if (it != g_core_option_values.end() && !it->second.empty()) {
        const std::string* best = nullptr;
        double best_diff = 1e12;
        for (const auto& allowed : it->second) {
            const char* p = allowed.c_str();
            while (*p && !isdigit((unsigned char)*p) && *p != '-' && *p != '.') p++;
            if (!*p) continue;
            char* endp = nullptr;
            double v = strtod(p, &endp);
            if (endp == p) continue;
            double diff = fabs(v - target);
            if (diff < best_diff) {
                best_diff = diff;
                best = &allowed;
            }
        }
        if (best != nullptr) return best->c_str();
    }
    return fallback;
}

static bool core_option_uses_percentage_scale(const std::string& key) {
    std::lock_guard<std::mutex> lock(g_core_default_vars_mutex);
    auto it = g_core_option_values.find(key);
    if (it == g_core_option_values.end() || it->second.empty()) return true;
    for (const auto& allowed : it->second) {
        if (allowed.find('%') != std::string::npos) return true;
        const char* p = allowed.c_str();
        while (*p && !isdigit((unsigned char)*p)) p++;
        if (*p && strtod(p, nullptr) >= 50.0) return true;
    }
    return false;
}

// Libretro core options compatibility structs for modern SET_CORE_OPTIONS / V2
struct retro_core_option_value_compat {
    const char *value;
    const char *label;
};

struct retro_core_option_definition_compat {
    const char *key;
    const char *desc;
    const char *info;
    struct retro_core_option_value_compat values[128];
    const char *default_value;
};

struct retro_core_options_intl_compat {
    const struct retro_core_option_definition_compat *us;
    const struct retro_core_option_definition_compat *local;
};

struct retro_core_option_v2_definition_compat {
    const char *key;
    const char *desc;
    const char *desc_categorized;
    const char *info;
    const char *info_categorized;
    const char *category_key;
    struct retro_core_option_value_compat values[128];
    const char *default_value;
};

struct retro_core_options_v2_compat {
    const void *categories;
    const struct retro_core_option_v2_definition_compat *definitions;
};

struct retro_core_options_v2_intl_compat {
    const struct retro_core_options_v2_compat *us;
    const struct retro_core_options_v2_compat *local;
};

// Global system directory and crash log paths defined early for signal-safe crash logging
static std::string g_system_dir = "";
static std::string g_crash_report_path = "";
static std::string g_daily_log_path = "";
static std::atomic<bool> g_stopping_emulation{false};
static std::atomic<bool> g_surface_valid{false};

static struct sigaction g_old_sa_segv;
static struct sigaction g_old_sa_abrt;
static struct sigaction g_old_sa_bus;
static struct sigaction g_old_sa_fpe;
static struct sigaction g_old_sa_ill;
static bool g_fatal_handlers_installed = false;

struct BacktraceState {
    void** current;
    void** end;
};

static _Unwind_Reason_Code unwind_callback(struct _Unwind_Context* context, void* arg) {
    BacktraceState* state = static_cast<BacktraceState*>(arg);
    uintptr_t pc = _Unwind_GetIP(context);
    if (pc) {
        if (state->current == state->end) {
            return _URC_END_OF_STACK;
        }
        *state->current++ = reinterpret_cast<void*>(pc);
    }
    return _URC_NO_REASON;
}

static size_t capture_backtrace(void** buffer, size_t max) {
    BacktraceState state = { buffer, buffer + max };
    _Unwind_Backtrace(unwind_callback, &state);
    return state.current - buffer;
}

static pthread_t g_guard_thread = 0;

static void fatal_signal_handler(int sig, siginfo_t* info, void* ucontext) {
    if (g_guarding_core_cleanup && pthread_equal(pthread_self(), g_guard_thread)) {
        g_guarding_core_cleanup = 0;
        siglongjmp(g_core_cleanup_jmp, 1);
        return;
    }

    char crash_msg[1024];
    const char* sig_name = "UNKNOWN";
    if (sig == SIGSEGV) sig_name = "SIGSEGV (Segmentation Fault)";
    else if (sig == SIGABRT) sig_name = "SIGABRT (Abort)";
    else if (sig == SIGBUS) sig_name = "SIGBUS (Bus Error)";
    else if (sig == SIGFPE) sig_name = "SIGFPE (Floating Point Exception)";
    else if (sig == SIGILL) sig_name = "SIGILL (Illegal Instruction)";

    void* fault_addr = info ? info->si_addr : nullptr;
    int code = info ? info->si_code : 0;
    const char* phase = g_last_phase.load(std::memory_order_relaxed);
    uint64_t frames = g_total_frames_executed.load(std::memory_order_relaxed);

    char last_core_log[256];
    strncpy(last_core_log, g_last_core_log, sizeof(last_core_log) - 1);
    last_core_log[sizeof(last_core_log) - 1] = '\0';

    int len = snprintf(crash_msg, sizeof(crash_msg),
        "\n========================================\n"
        "💥 [FATAL SIGNAL CRASH] Signal %d: %s\n"
        "💥 Fault Address: %p | Code: %d\n"
        "💥 Total Frames Executed: %" PRIu64 "\n"
        "💥 Last Execution Phase: %s\n"
        "💥 Last Core Log: %s\n"
        "========================================\n",
        sig, sig_name, fault_addr, code, frames, phase ? phase : "UNKNOWN",
        last_core_log[0] ? last_core_log : "None");

    __android_log_print(ANDROID_LOG_FATAL, LOG_TAG, "%s", crash_msg);

    // Capture Native Backtrace (10-12 frames)
    char bt_msg[1536];
    int bt_len = 0;
    void* bt_buf[12];
    size_t bt_count = capture_backtrace(bt_buf, 12);
    bt_len += snprintf(bt_msg + bt_len, sizeof(bt_msg) - bt_len, "💥 Native Callstack (Backtrace):\n");
    for (size_t i = 0; i < bt_count && bt_len < (int)sizeof(bt_msg) - 128; ++i) {
        void* addr = bt_buf[i];
        Dl_info dlinfo;
        const char* symbol = "??";
        const char* fname = "unknown";
        uintptr_t offset = 0;
        uintptr_t sym_offset = 0;
        if (dladdr(addr, &dlinfo)) {
            if (dlinfo.dli_sname) symbol = dlinfo.dli_sname;
            if (dlinfo.dli_fname) {
                const char* slash = strrchr(dlinfo.dli_fname, '/');
                fname = slash ? slash + 1 : dlinfo.dli_fname;
            }
            offset = (uintptr_t)addr - (uintptr_t)dlinfo.dli_fbase;
            if (dlinfo.dli_saddr) {
                sym_offset = (uintptr_t)addr - (uintptr_t)dlinfo.dli_saddr;
            }
        }
        bt_len += snprintf(bt_msg + bt_len, sizeof(bt_msg) - bt_len,
                           "  #%02zu pc 0x%08" PRIxPTR " %s (%s+0x%" PRIxPTR ")\n",
                           i, offset, fname, symbol, sym_offset);
    }
    bt_len += snprintf(bt_msg + bt_len, sizeof(bt_msg) - bt_len, "========================================\n");

    __android_log_print(ANDROID_LOG_FATAL, LOG_TAG, "%s", bt_msg);

    if (!g_crash_report_path.empty()) {
        int cfd = open(g_crash_report_path.c_str(), O_WRONLY | O_CREAT | O_TRUNC, 0666);
        if (cfd >= 0) {
            write(cfd, crash_msg, len > 0 ? (size_t)len : 0);
            write(cfd, bt_msg, bt_len > 0 ? (size_t)bt_len : 0);
            fsync(cfd);
            close(cfd);
        }
    }

    if (!g_daily_log_path.empty()) {
        int dfd = open(g_daily_log_path.c_str(), O_WRONLY | O_CREAT | O_APPEND, 0666);
        if (dfd >= 0) {
            write(dfd, crash_msg, len > 0 ? (size_t)len : 0);
            write(dfd, bt_msg, bt_len > 0 ? (size_t)bt_len : 0);
            fsync(dfd);
            close(dfd);
        }
    } else if (!g_system_dir.empty()) {
        std::string log_file = g_system_dir + "/../logs/telemetry.log";
        int fd = open(log_file.c_str(), O_WRONLY | O_CREAT | O_APPEND, 0666);
        if (fd >= 0) {
            write(fd, crash_msg, len > 0 ? (size_t)len : 0);
            write(fd, bt_msg, bt_len > 0 ? (size_t)bt_len : 0);
            fsync(fd);
            close(fd);
        }
    }

    // Do not chain to a potentially dlclose'd core signal handler (e.g. Flycast JIT vmem handler);
    // restore default disposition and re-raise so Android debuggerd handles unguarded fatal signals cleanly.
    signal(sig, SIG_DFL);
    raise(sig);
}

static void install_fatal_signal_handlers(bool force = false) {
    if (g_fatal_handlers_installed && !force) return;
    bool first_install = !g_fatal_handlers_installed;
    g_fatal_handlers_installed = true;

    struct sigaction sa;
    memset(&sa, 0, sizeof(sa));
    sa.sa_sigaction = fatal_signal_handler;
    sa.sa_flags = SA_SIGINFO | SA_NODEFER;
    sigemptyset(&sa.sa_mask);

    sigaction(SIGSEGV, &sa, first_install ? &g_old_sa_segv : nullptr);
    sigaction(SIGABRT, &sa, first_install ? &g_old_sa_abrt : nullptr);
    sigaction(SIGBUS, &sa, first_install ? &g_old_sa_bus : nullptr);
    sigaction(SIGFPE, &sa, first_install ? &g_old_sa_fpe : nullptr);
    sigaction(SIGILL, &sa, first_install ? &g_old_sa_ill : nullptr);
    if (first_install) {
        LOGI("[CRASH_GUARD] Fatal signal handlers installed for SIGSEGV, SIGABRT, SIGBUS, SIGFPE, SIGILL");
    }
}

static void add_telemetry_log(const char* prefix, const char* msg);

template <typename F>
static bool run_with_crash_guard(const char* op_name, F&& func, bool reinstall_handlers = true) {
    // Re-install our fatal signal handlers before guarded cleanup in case a JIT core (e.g. Flycast SH4 vmem)
    // overwrote SIGSEGV/SIGBUS during gameplay.
    // IMPORTANT: For multithreaded JIT/Fastmem cores like Dolphin whose EmuThread is still running until
    // retro_unload_game() joins it, pass reinstall_handlers = false so we never steal SIGSEGV from EmuThread.
    if (reinstall_handlers) {
        install_fatal_signal_handlers(true);
    }
    g_guard_thread = pthread_self();
    g_guarding_core_cleanup = 1;
    bool completed_cleanly = false;
    if (sigsetjmp(g_core_cleanup_jmp, 1) == 0) {
        try {
            func();
            completed_cleanly = true;
        } catch (...) {
            __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, "[CRASH_GUARD] Exception in %s", op_name ? op_name : "operation");
            char msg[256];
            snprintf(msg, sizeof(msg), "Excepción C++ interceptada en %s", op_name ? op_name : "operation");
            g_guarding_core_cleanup = 0;
            add_telemetry_log("CRASH_GUARD", msg);
            return false;
        }
    } else {
        __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, "[CRASH_GUARD] Safely intercepted native crash in %s. Process protected.", op_name ? op_name : "operation");
        char msg[256];
        snprintf(msg, sizeof(msg), "Señal nativa interceptada de forma segura en %s", op_name ? op_name : "operation");
        g_guarding_core_cleanup = 0;
        add_telemetry_log("CRASH_GUARD", msg);
        return false;
    }
    g_guarding_core_cleanup = 0;
    return completed_cleanly;
}

// Global Paths & Environment
static std::string g_save_dir = "";
static uint64_t g_hw_run_frame_count = 0;

// Telemetry & Logs Ring Buffer
static std::deque<std::string> g_telemetry_logs;
static std::mutex g_telemetry_mutex;
static const size_t MAX_TELEMETRY_LOGS = 300;

static std::atomic<bool> g_reset_fps_timer{true};
static float g_last_core_run_ms = 0.0f;

static void add_telemetry_log(const char* prefix, const char* msg) {
    try {
        const char* pfx = prefix ? prefix : "APP";
        // Avoid disk I/O for high-frequency heartbeat or debug messages during gameplay
        bool is_high_freq = (strcmp(pfx, "FRAME_HEARTBEAT") == 0 || strcmp(pfx, "CORE_DBG") == 0);

        std::lock_guard<std::mutex> lock(g_telemetry_mutex);
        char buf[1024];
        snprintf(buf, sizeof(buf), "[%s] %s", pfx, msg ? msg : "");
        if (g_telemetry_logs.size() >= MAX_TELEMETRY_LOGS) {
            g_telemetry_logs.pop_front();
        }
        g_telemetry_logs.push_back(std::string(buf));

        // Write to log file without blocking fsync() on the emulation thread
        if (!is_high_freq && !g_system_dir.empty()) {
            std::string log_file = g_system_dir + "/../logs/telemetry.log";
            FILE* f = fopen(log_file.c_str(), "a");
            if (f) {
                struct timespec ts;
                clock_gettime(CLOCK_REALTIME, &ts);
                struct tm tm_buf;
                localtime_r(&ts.tv_sec, &tm_buf);
                char time_buf[64];
                snprintf(time_buf, sizeof(time_buf), "%02d:%02d:%02d.%03ld",
                         tm_buf.tm_hour, tm_buf.tm_min, tm_buf.tm_sec, ts.tv_nsec / 1000000L);
                fprintf(f, "[%s][%s] %s\n", time_buf, pfx, msg ? msg : "");
                fclose(f);
            }
        }
    } catch (...) {
        // Safe fallback
    }
}

// CPU Overclock multiplier
static float g_cpu_overclock_multiplier = 1.0f;
static double g_target_fps = 60.0;
static bool g_skip_bios = false;
static int g_core_resolution_scale = 1;
static std::string g_selected_psx_bios = "scph5501.bin";
static std::string g_selected_gba_bios = "gba_bios.bin";
static std::string g_saturn_language = "spanish";
static std::string g_bios_language = "spanish";
static std::string g_n3ds_language = "spanish";
static std::string g_psp_language = "spanish";
static bool g_has_saturn_real_bios = false;
static std::string g_dreamcast_region = "Default";
static std::string g_dreamcast_language = "Spanish";
static bool g_dreamcast_boot_to_bios = true;
static bool g_has_dreamcast_real_bios = false;
static std::string g_wii_sensor_bar = "bottom";
static std::string g_wii_wiimote_mode = "emulated";

static std::string g_core_path = "";
static std::string g_core_name = "No Core Loaded";
static std::string g_core_version = "-";
static std::string g_core_extensions = "gb|gbc|zip|7z";

// Telemetry OSD Atomic Global Variables (Lock-free real-time metrics)
static std::atomic<uint32_t> g_osd_fb_width{0};
static std::atomic<uint32_t> g_osd_fb_height{0};
static std::atomic<float> g_osd_fps{0.0f};
static std::atomic<float> g_osd_frame_time_ms{0.0f};
static std::atomic<float> g_osd_core_load_pct{0.0f};
static std::atomic<bool> g_osd_is_hw_render{false};

static enum retro_pixel_format g_pixel_format = RETRO_PIXEL_FORMAT_RGB565;

// Ensure N64 core subdirectories exist ONLY when running Mupen64plus / Parallel N64
static void ensure_n64_dirs() {
    std::string core_lower = g_core_name;
    for (auto &c : core_lower) c = (char)tolower(c);
    if (core_lower.find("mupen") == std::string::npos && core_lower.find("parallel") == std::string::npos) {
        return;
    }
    if (!g_system_dir.empty()) {
        mkdir(g_system_dir.c_str(), 0777);
        std::string mupen_sys = g_system_dir + "/Mupen64plus";
        mkdir(mupen_sys.c_str(), 0777);
        mkdir((mupen_sys + "/shaders").c_str(), 0777);
        mkdir((mupen_sys + "/cache").c_str(), 0777);
    }
    if (!g_save_dir.empty()) {
        mkdir(g_save_dir.c_str(), 0777);
        std::string mupen_save = g_save_dir + "/Mupen64plus";
        mkdir(mupen_save.c_str(), 0777);
    }
}

// Mirror and verify Sega Saturn BIOS in system directory
static void ensure_saturn_bios_mirrored() {
    if (g_system_dir.empty()) return;
    mkdir(g_system_dir.c_str(), 0777);
    std::string target_bios = g_system_dir + "/saturn_bios.bin";

    FILE* tf = fopen(target_bios.c_str(), "rb");
    if (tf) {
        fseek(tf, 0, SEEK_END);
        long sz = ftell(tf);
        fclose(tf);
        if (sz >= 262144) {
            g_has_saturn_real_bios = true;
            return;
        }
    }

    const char* alt_names[] = {
        "sega_101.bin", "mpr-17933.bin", "mpr-18811-mx.ic1", "mpr-19351-mx.ic1",
        "SEGA_101.BIN", "MPR-17933.BIN", "SATURN_BIOS.BIN", "saturn.bin", "SATURN.BIN"
    };
    for (const char* alt : alt_names) {
        std::string alt_path = g_system_dir + "/" + alt;
        FILE* src = fopen(alt_path.c_str(), "rb");
        if (src) {
            fseek(src, 0, SEEK_END);
            long ssz = ftell(src);
            fseek(src, 0, SEEK_SET);
            if (ssz >= 262144 && ssz <= 4194304) {
                std::vector<uint8_t> bdata(ssz);
                if (fread(bdata.data(), 1, ssz, src) == (size_t)ssz) {
                    FILE* dst = fopen(target_bios.c_str(), "wb");
                    if (dst) {
                        fwrite(bdata.data(), 1, ssz, dst);
                        fclose(dst);
                        g_has_saturn_real_bios = true;
                        LOGI("[SATURN_BIOS] Mirrored %s -> saturn_bios.bin (%ld bytes)", alt_path.c_str(), ssz);
                        add_telemetry_log("SATURN_BIOS", "Mirrored BIOS -> saturn_bios.bin for YabaSanshiro");
                        break;
                    }
                }
            }
            fclose(src);
        }
    }
    if (g_has_saturn_real_bios) {
        LOGI("[SATURN_BIOS] Real Saturn BIOS is active in /system/saturn_bios.bin");
        add_telemetry_log("SATURN_BIOS", "Real Saturn BIOS is active in /system/saturn_bios.bin");
    } else {
        LOGW("[SATURN_BIOS] No physical Saturn BIOS found, YabaSanshiro HLE BIOS will be used.");
        add_telemetry_log("SATURN_BIOS", "No physical BIOS found; auto-forcing HLE BIOS.");
    }
}

// Mirror and verify SNK Neo Geo and Neo Geo CD BIOS files in <system>/, <system>/fbneo/, and <system>/neocd/
static void ensure_neogeo_bios_mirrored() {
    if (g_system_dir.empty()) return;
    std::string fbneo_dir = g_system_dir + "/fbneo";
    std::string neocd_dir = g_system_dir + "/neocd";
    mkdir(fbneo_dir.c_str(), 0777);
    mkdir(neocd_dir.c_str(), 0777);

    auto copy_if_missing = [](const std::string& src, const std::string& dst) {
        if (src == dst) return;
        FILE* sf = fopen(src.c_str(), "rb");
        if (!sf) return;
        FILE* df = fopen(dst.c_str(), "rb");
        if (!df) {
            fseek(sf, 0, SEEK_END);
            long sz = ftell(sf);
            fseek(sf, 0, SEEK_SET);
            if (sz > 0 && sz <= 33554432) {
                std::vector<uint8_t> data(sz);
                if (fread(data.data(), 1, sz, sf) == (size_t)sz) {
                    FILE* out = fopen(dst.c_str(), "wb");
                    if (out) {
                        fwrite(data.data(), 1, sz, out);
                        fclose(out);
                        LOGI("[NEOGEO_BIOS] Mirrored %s -> %s (%ld bytes)", src.c_str(), dst.c_str(), sz);
                    }
                }
            }
        } else {
            fclose(df);
        }
        fclose(sf);
    };

    const char* ng_bios[] = {
        "neogeo.zip", "neocd.zip", "neocdz.zip", "neocd.bin",
        "uni-bioscd.rom", "neocd_z.rom", "neocd_f.rom", "neocd_t.rom",
        "top-sp1.bin", "front-sp1.bin", "000-lo.lo", "ng-lo.rom"
    };
    std::vector<std::string> dirs = { g_system_dir, fbneo_dir, neocd_dir };
    for (const char* bios : ng_bios) {
        std::string found_src = "";
        for (size_t i = 0; i < dirs.size(); i++) {
            std::string candidate = dirs[i] + "/" + bios;
            FILE* f = fopen(candidate.c_str(), "rb");
            if (f) {
                fclose(f);
                found_src = candidate;
                break;
            }
        }
        if (!found_src.empty()) {
            for (size_t i = 0; i < dirs.size(); i++) {
                copy_if_missing(found_src, dirs[i] + "/" + bios);
            }
        }
    }

    // Alias neocd.zip <-> neocdz.zip across directories so both NeoCD and FBNeo find it
    for (size_t i = 0; i < dirs.size(); i++) {
        copy_if_missing(dirs[i] + "/neocd.zip", dirs[i] + "/neocdz.zip");
        copy_if_missing(dirs[i] + "/neocdz.zip", dirs[i] + "/neocd.zip");
    }
}

// Mirror and verify Sega Dreamcast BIOS in <system>/dc/ for Flycast / Reicast
static void ensure_dreamcast_bios_mirrored() {
    if (g_system_dir.empty()) return;
    std::string dc_dir = g_system_dir + "/dc";
    mkdir(dc_dir.c_str(), 0777);

    std::string target_boot = dc_dir + "/dc_boot.bin";
    std::string target_bios = dc_dir + "/dc_bios.bin";
    std::string target_flash = dc_dir + "/dc_flash.bin";
    std::string target_nvmem = dc_dir + "/dc_nvmem.bin";

    FILE* tf = fopen(target_boot.c_str(), "rb");
    if (tf) {
        fseek(tf, 0, SEEK_END);
        long sz = ftell(tf);
        fclose(tf);
        if (sz >= 1048576) {
            g_has_dreamcast_real_bios = true;
        }
    }

    if (!g_has_dreamcast_real_bios) {
        const char* boot_alts[] = {
            "dc_boot.bin", "dc_bios.bin", "boot.bin", "bios.bin",
            "DC_BOOT.BIN", "DC_BIOS.BIN", "BOOT.BIN", "BIOS.BIN",
            "dc/dc_boot.bin", "dc/dc_bios.bin", "dc/boot.bin", "dc/bios.bin"
        };
        for (const char* alt : boot_alts) {
            std::string alt_path = g_system_dir + "/" + alt;
            FILE* src = fopen(alt_path.c_str(), "rb");
            if (src) {
                fseek(src, 0, SEEK_END);
                long ssz = ftell(src);
                fseek(src, 0, SEEK_SET);
                if (ssz >= 1048576 && ssz <= 4194304) {
                    std::vector<uint8_t> bdata(ssz);
                    if (fread(bdata.data(), 1, ssz, src) == (size_t)ssz) {
                        FILE* dst = fopen(target_boot.c_str(), "wb");
                        if (dst) {
                            fwrite(bdata.data(), 1, ssz, dst);
                            fclose(dst);
                            g_has_dreamcast_real_bios = true;
                            LOGI("[DC_BIOS] Mirrored %s -> dc/dc_boot.bin (%ld bytes)", alt_path.c_str(), ssz);
                            add_telemetry_log("DC_BIOS", "Mirrored Dreamcast Boot ROM -> dc/dc_boot.bin");
                        }
                        FILE* dst2 = fopen(target_bios.c_str(), "wb");
                        if (dst2) {
                            fwrite(bdata.data(), 1, ssz, dst2);
                            fclose(dst2);
                        }
                        if (g_has_dreamcast_real_bios) {
                            fclose(src);
                            break;
                        }
                    }
                }
                fclose(src);
            }
        }
    } else {
        // Ensure dc/dc_bios.bin also exists as a fallback alias for %boot.bin;%bios.bin
        FILE* tb = fopen(target_bios.c_str(), "rb");
        if (!tb) {
            FILE* src = fopen(target_boot.c_str(), "rb");
            if (src) {
                fseek(src, 0, SEEK_END);
                long ssz = ftell(src);
                fseek(src, 0, SEEK_SET);
                if (ssz >= 1048576 && ssz <= 4194304) {
                    std::vector<uint8_t> bdata(ssz);
                    if (fread(bdata.data(), 1, ssz, src) == (size_t)ssz) {
                        FILE* dst2 = fopen(target_bios.c_str(), "wb");
                        if (dst2) {
                            fwrite(bdata.data(), 1, ssz, dst2);
                            fclose(dst2);
                        }
                    }
                }
                fclose(src);
            }
        } else {
            fclose(tb);
        }
    }

    // Mirror flash/NVRAM if available to BOTH dc/dc_flash.bin AND dc/dc_nvmem.bin
    // (Flycast upstream nvmem.cpp specifically searches for %nvmem.bin -> dc/dc_nvmem.bin)
    const char* flash_alts[] = {
        "dc/dc_nvmem.bin", "dc/dc_flash.bin", "dc_flash.bin", "dc_nvmem.bin",
        "nvmem.bin", "flash.bin", "DC_FLASH.BIN", "DC_NVMEM.BIN", "FLASH.BIN", "NVMEM.BIN",
        "dc/flash.bin", "dc/nvmem.bin"
    };
    for (const char* alt : flash_alts) {
        std::string alt_path = g_system_dir + "/" + alt;
        FILE* src = fopen(alt_path.c_str(), "rb");
        if (src) {
            fseek(src, 0, SEEK_END);
            long ssz = ftell(src);
            fseek(src, 0, SEEK_SET);
            if (ssz >= 65536 && ssz <= 262144) {
                std::vector<uint8_t> bdata(ssz);
                if (fread(bdata.data(), 1, ssz, src) == (size_t)ssz) {
                    if (alt_path != target_flash) {
                        FILE* dst1 = fopen(target_flash.c_str(), "wb");
                        if (dst1) {
                            fwrite(bdata.data(), 1, ssz, dst1);
                            fclose(dst1);
                        }
                    }
                    if (alt_path != target_nvmem) {
                        FILE* dst2 = fopen(target_nvmem.c_str(), "wb");
                        if (dst2) {
                            fwrite(bdata.data(), 1, ssz, dst2);
                            fclose(dst2);
                        }
                    }
                    LOGI("[DC_BIOS] Mirrored %s -> dc/dc_flash.bin & dc/dc_nvmem.bin (%ld bytes)", alt_path.c_str(), ssz);
                    fclose(src);
                    break;
                }
            }
            fclose(src);
        }
    }

    // Note: Dreamcast VMU memory cards (vmu_save_*.bin) are runtime save media managed
    // exclusively by Flycast inside its dedicated save directory. They must not be copied or overwritten here.

    // Mirror NAOMI & Atomiswave BIOS archives between system/ and system/dc/ so Flycast finds them in either location
    const char* arcade_dc_bios_zips[] = {
        "naomi.zip", "naomi2.zip", "awbios.zip", "hod2bios.zip", "f355bios.zip", "f355dlx.zip", "airlbios.zip"
    };
    for (const char* bzip : arcade_dc_bios_zips) {
        std::string root_zip = g_system_dir + "/" + bzip;
        std::string dc_zip = dc_dir + "/" + bzip;
        FILE* f_root = fopen(root_zip.c_str(), "rb");
        FILE* f_dc = fopen(dc_zip.c_str(), "rb");
        if (f_root && !f_dc) {
            fseek(f_root, 0, SEEK_END);
            long zsz = ftell(f_root);
            fseek(f_root, 0, SEEK_SET);
            if (zsz > 0 && zsz <= 32 * 1024 * 1024) {
                std::vector<uint8_t> zdata(zsz);
                if (fread(zdata.data(), 1, zsz, f_root) == (size_t)zsz) {
                    FILE* dst = fopen(dc_zip.c_str(), "wb");
                    if (dst) {
                        fwrite(zdata.data(), 1, zsz, dst);
                        fclose(dst);
                        LOGI("[DC_BIOS] Mirrored %s -> dc/%s (%ld bytes)", bzip, bzip, zsz);
                    }
                }
            }
        } else if (f_dc && !f_root) {
            fseek(f_dc, 0, SEEK_END);
            long zsz = ftell(f_dc);
            fseek(f_dc, 0, SEEK_SET);
            if (zsz > 0 && zsz <= 32 * 1024 * 1024) {
                std::vector<uint8_t> zdata(zsz);
                if (fread(zdata.data(), 1, zsz, f_dc) == (size_t)zsz) {
                    FILE* dst = fopen(root_zip.c_str(), "wb");
                    if (dst) {
                        fwrite(zdata.data(), 1, zsz, dst);
                        fclose(dst);
                        LOGI("[DC_BIOS] Mirrored dc/%s -> %s (%ld bytes)", bzip, bzip, zsz);
                    }
                }
            }
        }
        if (f_root) fclose(f_root);
        if (f_dc) fclose(f_dc);
    }

    if (g_has_dreamcast_real_bios) {
        LOGI("[DC_BIOS] Real Dreamcast BIOS (dc_boot.bin) verified in system/dc/ directory.");
        add_telemetry_log("DC_BIOS", "Real Dreamcast BIOS verified in /system/dc/dc_boot.bin.");
    } else {
        LOGW("[DC_BIOS] Real dc_boot.bin not found in /system/dc/. Flycast HLE BIOS will be used.");
        add_telemetry_log("DC_BIOS", "dc_boot.bin not found in /system/dc/; Flycast will use built-in HLE BIOS (no original intro swirl).");
    }

    const char* hle_val = (g_has_dreamcast_real_bios && g_dreamcast_boot_to_bios) ? "disabled" : "enabled";
    // Always write flycast.opt so NAOMI, Atomiswave, and Dreamcast enforce normal framerate and timing
    std::string opt_path = g_system_dir + "/flycast.opt";
    FILE* opt_file = fopen(opt_path.c_str(), "w");
    if (opt_file) {
        fprintf(opt_file, "flycast_hle_bios = \"%s\"\n", hle_val);
        fprintf(opt_file, "reicast_hle_bios = \"%s\"\n", hle_val);
        fprintf(opt_file, "flycast_boot_to_bios = \"disabled\"\n");
        fprintf(opt_file, "reicast_boot_to_bios = \"disabled\"\n");
        fprintf(opt_file, "flycast_gdrom_fast_loading = \"disabled\"\n");
        fprintf(opt_file, "reicast_gdrom_fast_loading = \"disabled\"\n");
        fprintf(opt_file, "flycast_framerate = \"normal\"\n");
        fprintf(opt_file, "reicast_framerate = \"normal\"\n");
        fprintf(opt_file, "flycast_sh4clock = \"200\"\n");
        fprintf(opt_file, "reicast_sh4clock = \"200\"\n");
        fprintf(opt_file, "flycast_auto_skip_frame = \"disabled\"\n");
        fprintf(opt_file, "reicast_auto_skip_frame = \"disabled\"\n");
        fprintf(opt_file, "flycast_region = \"%s\"\n", g_dreamcast_region.c_str());
        fprintf(opt_file, "reicast_region = \"%s\"\n", g_dreamcast_region.c_str());
        fprintf(opt_file, "flycast_language = \"%s\"\n", g_dreamcast_language.c_str());
        fprintf(opt_file, "reicast_language = \"%s\"\n", g_dreamcast_language.c_str());
        fclose(opt_file);
    }
}

static uint16_t nds_crc16(const uint8_t* data, uint32_t len, uint32_t start = 0xFFFF) {
    static const uint16_t blarg[8] = {0xC0C1, 0xC181, 0xC301, 0xC601, 0xCC01, 0xD801, 0xF001, 0xA001};
    for (uint32_t i = 0; i < len; i++) {
        start ^= data[i];
        for (int j = 0; j < 8; j++) {
            if (start & 0x1)
                start = (start >> 1) ^ (blarg[j] << (7 - j));
            else
                start >>= 1;
        }
    }
    return (uint16_t)(start & 0xFFFF);
}

static bool patch_nds_firmware_file(const std::string& fw_path) {
    FILE* f = fopen(fw_path.c_str(), "rb");
    if (!f) return false;
    fseek(f, 0, SEEK_END);
    long fsize = ftell(f);
    fseek(f, 0, SEEK_SET);
    if (fsize != 131072 && fsize != 262144 && fsize != 524288) {
        fclose(f);
        return false;
    }
    std::vector<uint8_t> fw((size_t)fsize);
    if (fread(fw.data(), 1, (size_t)fsize, f) != (size_t)fsize) {
        fclose(f);
        return false;
    }
    fclose(f);

    uint32_t user_settings_offset = ((uint32_t)fw[0x20] | ((uint32_t)fw[0x21] << 8)) * 8;
    if (user_settings_offset == 0 || user_settings_offset + 0x200 > (uint32_t)fsize) {
        user_settings_offset = (uint32_t)fsize - 0x200;
    }

    bool modified = false;
    for (int slot = 0; slot < 2; slot++) {
        uint8_t* s = &fw[user_settings_offset + slot * 0x100];

        // 1. Ensure User Settings version == 5
        uint16_t ver = (uint16_t)s[0x00] | ((uint16_t)s[0x01] << 8);
        if (ver != 5) {
            s[0x00] = 5;
            s[0x01] = 0;
            modified = true;
        }

        // 2. Ensure valid birthday (Month 1..12, Day 1..31)
        if (s[0x03] < 1 || s[0x03] > 12) { s[0x03] = 1; modified = true; }
        if (s[0x04] < 1 || s[0x04] > 31) { s[0x04] = 1; modified = true; }

        // 3. Ensure valid non-empty UTF-16LE nickname so First-Time Setup Wizard never triggers
        uint16_t nick_len = (uint16_t)s[0x1A] | ((uint16_t)s[0x1B] << 8);
        if (nick_len == 0 || nick_len > 10 || (s[0x06] == 0 && s[0x07] == 0)) {
            const char* default_nick = "RetroEmu";
            memset(&s[0x06], 0, 20);
            for (int i = 0; i < 8; i++) {
                s[0x06 + i * 2] = (uint8_t)default_nick[i];
                s[0x06 + i * 2 + 1] = 0;
            }
            s[0x1A] = 8;
            s[0x1B] = 0;
            modified = true;
        }

        // 4. Ensure valid touch screen calibration data if uninitialized
        uint16_t adc_x2 = (uint16_t)s[0x5E] | ((uint16_t)s[0x5F] << 8);
        uint16_t adc_y2 = (uint16_t)s[0x60] | ((uint16_t)s[0x61] << 8);
        if (adc_x2 == 0 || adc_x2 == 0xFFFF || adc_y2 == 0 || adc_y2 == 0xFFFF) {
            s[0x58] = 0x00; s[0x59] = 0x00; // adc_x1 = 0
            s[0x5A] = 0x00; s[0x5B] = 0x00; // adc_y1 = 0
            s[0x5C] = 0x00; s[0x5D] = 0x00; // scr_x1 = 0, scr_y1 = 0
            s[0x5E] = 0xF0; s[0x5F] = 0x0F; // adc_x2 = 0x0FF0
            s[0x60] = 0xF0; s[0x61] = 0x0B; // adc_y2 = 0x0BF0
            s[0x62] = 0xFF; s[0x63] = 0xBF; // scr_x2 = 255, scr_y2 = 191
            modified = true;
        }

        // 5. Language and Flags at 0x64..0x65:
        //    Bits 0..2: Language (5 = Spanish / Castellano)
        //    Bit 6 (0x0040): Bootmenu Disable (MUST be 0 so NDS BIOS Home Screen shows the Game Cartridge icon!)
        //    Bit 9 (0x0200): User Settings Lost / Run Initial Setup Wizard (MUST be 0 so console doesn't enter wizard & power off!)
        uint16_t flags = (uint16_t)s[0x64] | ((uint16_t)s[0x65] << 8);
        uint16_t desired_flags = (flags & ~0x0247u) | 0x0130u | 5u; // Spanish (5), max backlight, manual boot menu, configured
        if (flags != desired_flags) {
            s[0x64] = (uint8_t)(desired_flags & 0xFF);
            s[0x65] = (uint8_t)((desired_flags >> 8) & 0xFF);
            modified = true;
        }

        // 6. Recalculate and store mandatory NDS CRC16 over bytes 0x00..0x6F at 0x72..0x73
        uint16_t crc = nds_crc16(s, 0x70, 0xFFFF);
        uint16_t old_crc = (uint16_t)s[0x72] | ((uint16_t)s[0x73] << 8);
        if (crc != old_crc) {
            s[0x72] = (uint8_t)(crc & 0xFF);
            s[0x73] = (uint8_t)((crc >> 8) & 0xFF);
            modified = true;
        }

        // 7. If extended DSi/iQue block is marked present at 0x74 == 1, update its CRC16 at 0xFE..0xFF too
        if (s[0x74] == 1) {
            uint16_t ext_crc = nds_crc16(&s[0x74], 0x8A, 0xFFFF);
            uint16_t old_ext_crc = (uint16_t)s[0xFE] | ((uint16_t)s[0xFF] << 8);
            if (ext_crc != old_ext_crc) {
                s[0xFE] = (uint8_t)(ext_crc & 0xFF);
                s[0xFF] = (uint8_t)((ext_crc >> 8) & 0xFF);
                modified = true;
            }
        }
    }

    if (modified) {
        FILE* wf = fopen(fw_path.c_str(), "wb");
        if (wf) {
            fwrite(fw.data(), 1, fw.size(), wf);
            fclose(wf);
            LOGI("[NDS_BIOS] Configured NDS firmware to Spanish (Castellano) + Home Menu ready + valid CRC16: %s", fw_path.c_str());
            add_telemetry_log("NDS_BIOS", "Firmware NDS configurado en Castellano con menú BIOS e icono de cartucho activo.");
        }
    }
    return true;
}

static void ensure_nds_bios_prepared() {
    if (g_system_dir.empty()) return;
    std::string nds_dir = g_system_dir + "/nds";
    mkdir(nds_dir.c_str(), 0777);
    std::string melonds_ds_dir = g_system_dir + "/melonDS DS";
    mkdir(melonds_ds_dir.c_str(), 0777);

    // 1. If melonDS wrote runtime changes to wfcsettings.bin, sync them into firmware.bin first
    std::string wfc_path = g_system_dir + "/wfcsettings.bin";
    std::string root_fw = g_system_dir + "/firmware.bin";
    struct stat st_wfc, st_fw;
    if (stat(wfc_path.c_str(), &st_wfc) == 0 && (st_wfc.st_size == 131072 || st_wfc.st_size == 262144 || st_wfc.st_size == 524288)) {
        if (stat(root_fw.c_str(), &st_fw) != 0 || st_wfc.st_mtime > st_fw.st_mtime) {
            FILE* src = fopen(wfc_path.c_str(), "rb");
            if (src) {
                std::vector<uint8_t> buf((size_t)st_wfc.st_size);
                if (fread(buf.data(), 1, buf.size(), src) == buf.size()) {
                    FILE* dst = fopen(root_fw.c_str(), "wb");
                    if (dst) {
                        fwrite(buf.data(), 1, buf.size(), dst);
                        fclose(dst);
                    }
                }
                fclose(src);
            }
        }
    }

    // 2. Mirror bios7.bin, bios9.bin, firmware.bin between /system/, /system/nds/, and /system/melonDS DS/
    const char* nds_files[] = { "bios7.bin", "bios9.bin", "firmware.bin" };
    for (const char* fname : nds_files) {
        std::string p_root = g_system_dir + "/" + fname;
        std::string p_nds = nds_dir + "/" + fname;
        std::string p_mds = melonds_ds_dir + "/" + fname;

        std::string existing_src = "";
        struct stat st;
        if (stat(p_root.c_str(), &st) == 0 && st.st_size > 0) existing_src = p_root;
        else if (stat(p_nds.c_str(), &st) == 0 && st.st_size > 0) existing_src = p_nds;
        else if (stat(p_mds.c_str(), &st) == 0 && st.st_size > 0) existing_src = p_mds;

        if (!existing_src.empty()) {
            FILE* src = fopen(existing_src.c_str(), "rb");
            if (src) {
                fseek(src, 0, SEEK_END);
                long sz = ftell(src);
                fseek(src, 0, SEEK_SET);
                if (sz > 0 && sz <= 1048576) {
                    std::vector<uint8_t> data((size_t)sz);
                    if (fread(data.data(), 1, (size_t)sz, src) == (size_t)sz) {
                        const std::string targets[3] = { p_root, p_nds, p_mds };
                        for (const std::string& t : targets) {
                            struct stat st_t;
                            if (t != existing_src && (stat(t.c_str(), &st_t) != 0 || st_t.st_size != sz)) {
                                FILE* dst = fopen(t.c_str(), "wb");
                                if (dst) {
                                    fwrite(data.data(), 1, (size_t)sz, dst);
                                    fclose(dst);
                                }
                            }
                        }
                    }
                }
                fclose(src);
            }
        }
    }

    // 3. Patch and validate User Settings (Spanish language, clear Setup Wizard bit, clear Autostart bit, valid CRC16)
    patch_nds_firmware_file(root_fw);
    patch_nds_firmware_file(nds_dir + "/firmware.bin");
    patch_nds_firmware_file(melonds_ds_dir + "/firmware.bin");
    patch_nds_firmware_file(wfc_path);

    // 4. Ensure wfcsettings.bin is initialized from the patched firmware.bin if missing
    if (stat(root_fw.c_str(), &st_fw) == 0 && st_fw.st_size > 0 && stat(wfc_path.c_str(), &st_wfc) != 0) {
        FILE* src = fopen(root_fw.c_str(), "rb");
        if (src) {
            std::vector<uint8_t> data((size_t)st_fw.st_size);
            if (fread(data.data(), 1, data.size(), src) == data.size()) {
                FILE* dst = fopen(wfc_path.c_str(), "wb");
                if (dst) {
                    fwrite(data.data(), 1, data.size(), dst);
                    fclose(dst);
                }
            }
            fclose(src);
        }
    }
}

static uint8_t resolve_n3ds_language_code(uint8_t* out_country_code = nullptr) {
    std::string lang = g_n3ds_language.empty() ? g_bios_language : g_n3ds_language;
    for (auto &c : lang) c = (char)tolower(c);
    // 3DS SystemLanguage enum (Service::CFG::SystemLanguage):
    // 0 = JP, 1 = EN, 2 = FR, 3 = DE, 4 = IT, 5 = ES (Spanish), 6 = ZH, 7 = KO, 8 = NL, 9 = PT, 10 = RU, 11 = TW
    uint8_t lang_code = 5;    // Default: Castellano (Spanish = 5)
    uint8_t country_code = 77; // Spain (ES = 77 in 3DS CFG country table)
    if (lang == "ja" || lang == "japanese") {
        lang_code = 0; country_code = 1;
    } else if (lang == "en" || lang == "english") {
        lang_code = 1; country_code = 110; // UK/Europe English
    } else if (lang == "fr" || lang == "french") {
        lang_code = 2; country_code = 77;
    } else if (lang == "de" || lang == "german" || lang == "deutsch") {
        lang_code = 3; country_code = 78;
    } else if (lang == "it" || lang == "italian") {
        lang_code = 4; country_code = 83;
    } else if (lang == "nl" || lang == "dutch") {
        lang_code = 8; country_code = 94;
    } else if (lang == "pt" || lang == "portuguese") {
        lang_code = 9; country_code = 98;
    } else if (lang == "ru" || lang == "russian") {
        lang_code = 10; country_code = 100;
    } else {
        lang_code = 5; country_code = 77;
    }
    if (out_country_code) *out_country_code = country_code;
    return lang_code;
}

static bool patch_3ds_nand_config_file(const std::string& cfg_path, uint8_t lang_code, uint8_t country_code) {
    struct stat st;
    if (stat(cfg_path.c_str(), &st) != 0 || st.st_size != 0x8000) {
        return false;
    }
    FILE* f = fopen(cfg_path.c_str(), "rb");
    if (!f) return false;
    std::vector<uint8_t> buf(0x8000);
    if (fread(buf.data(), 1, buf.size(), f) != buf.size()) {
        fclose(f);
        return false;
    }
    fclose(f);

    uint16_t total_entries = (uint16_t)(buf[0] | (buf[1] << 8));
    if (total_entries == 0 || total_entries > 2048) {
        return false;
    }

    bool modified = false;
    bool found_lang_block = false;
    for (uint16_t i = 0; i < total_entries; i++) {
        size_t entry_off = 4 + (size_t)i * 12;
        if (entry_off + 12 > buf.size()) break;

        uint32_t block_id = (uint32_t)buf[entry_off + 0] |
                            ((uint32_t)buf[entry_off + 1] << 8) |
                            ((uint32_t)buf[entry_off + 2] << 16) |
                            ((uint32_t)buf[entry_off + 3] << 24);
        uint32_t data_or_offset = (uint32_t)buf[entry_off + 4] |
                                  ((uint32_t)buf[entry_off + 5] << 8) |
                                  ((uint32_t)buf[entry_off + 6] << 16) |
                                  ((uint32_t)buf[entry_off + 7] << 24);
        uint16_t block_size = (uint16_t)(buf[entry_off + 8] | (buf[entry_off + 9] << 8));

        if (block_id == 0x000A0002) {
            found_lang_block = true;
            // In 3DS NAND config (Service::CFG::Module::GetConfigBlockPointer), blocks with size <= 4
            // store their payload inline at entry_off + 4; blocks with size > 4 store at data_or_offset.
            size_t payload_off = (block_size <= 4) ? (entry_off + 4) : (size_t)data_or_offset;
            if (payload_off < buf.size() && buf[payload_off] != lang_code) {
                buf[payload_off] = lang_code;
                modified = true;
            }
        } else if (block_id == 0x000A0001 && block_size == 2) {
            // SoundOutputMode: ensure Surround/Stereo (1 = Stereo)
            if (buf[entry_off + 4] == 0) {
                buf[entry_off + 4] = 1;
                modified = true;
            }
        } else if (block_id == 0x000B0000 && block_size == 4) {
            // CountryInfo: byte 3 (entry_off + 7) is CountryCode
            if (buf[entry_off + 7] != country_code) {
                buf[entry_off + 7] = country_code;
                modified = true;
            }
        }
    }

    if (modified) {
        FILE* wf = fopen(cfg_path.c_str(), "wb");
        if (wf) {
            fwrite(buf.data(), 1, buf.size(), wf);
            fclose(wf);
            LOGI("[3DS_CFG] Patched 3DS NAND config language=%u (country=%u) in: %s",
                 (unsigned)lang_code, (unsigned)country_code, cfg_path.c_str());
        }
    }
    return found_lang_block;
}

static void ensure_3ds_nand_language_prepared(void* core_handle = nullptr) {
    uint8_t country_code = 77;
    uint8_t lang_code = resolve_n3ds_language_code(&country_code);

    // 1. If a 3DS core (Citra / Azahar) is loaded in memory and has initialized Core::System::s_instance,
    // invoke Service::CFG::Module::SetSystemLanguage(lang_code) directly so the in-memory NAND block
    // and disk file are both updated immediately (even on the very first boot when config was just formatted).
#if defined(__aarch64__)
    if (core_handle != nullptr) {
        void* sys_sym = dlsym(core_handle, "_ZN4Core6System10s_instanceE");
        void* get_mod_sym = dlsym(core_handle, "_ZN7Service3CFG9GetModuleERN4Core6SystemE");
        void* set_lang_sym = dlsym(core_handle, "_ZN7Service3CFG6Module17SetSystemLanguageENS0_14SystemLanguageE");
        if (sys_sym != nullptr && get_mod_sym != nullptr && set_lang_sym != nullptr) {
            // Core::System::s_instance is the global Core::System object itself (size 0x1e60)
            void* sret_buf[2] = { nullptr, nullptr };
            register void* x0_sys asm("x0") = sys_sym;
            register void* x8_sret asm("x8") = (void*)sret_buf;
            asm volatile(
                "blr %2\n"
                : "+r"(x0_sys), "+r"(x8_sret)
                : "r"(get_mod_sym)
                : "x1", "x2", "x3", "x4", "x5", "x6", "x7",
                  "x9", "x10", "x11", "x12", "x13", "x14", "x15", "x16", "x17", "x18",
                  "v0", "v1", "v2", "v3", "v4", "v5", "v6", "v7",
                  "memory", "cc"
            );
            void* cfg_module_ptr = sret_buf[0];
            if (cfg_module_ptr != nullptr) {
                typedef void (*SetSystemLanguageFn)(void*, uint32_t);
                SetSystemLanguageFn set_lang_fn = (SetSystemLanguageFn)set_lang_sym;
                set_lang_fn(cfg_module_ptr, (uint32_t)lang_code);
                LOGI("[3DS_CFG] Applied live Service::CFG::Module::SetSystemLanguage(%u) in memory.", (unsigned)lang_code);
            }
        }
    }
#endif

    // 2. Patch all candidate 3DS NAND config files on disk in both g_save_dir and g_system_dir
    const char* rel_suffix = "/data/00000000000000000000000000000000/sysdata/00010017/00000000/config";
    const char* nand_prefixes[] = {
        "/Citra/nand",
        "/Citra/Citra/nand",
        "/Azahar/nand",
        "/citra-emu/nand",
        "/nand",
        "/3ds/Citra/nand",
        "/3ds/Citra/Citra/nand"
    };

    std::vector<std::string> base_dirs;
    if (!g_save_dir.empty()) {
        base_dirs.push_back(g_save_dir);
    }
    if (!g_system_dir.empty()) {
        base_dirs.push_back(g_system_dir);
    }

    for (const std::string& base : base_dirs) {
        for (const char* prefix : nand_prefixes) {
            std::string candidate = base + prefix + rel_suffix;
            patch_3ds_nand_config_file(candidate, lang_code, country_code);
        }
    }

    // 3. Ensure OpenGL precompiled & transferable shader cache directories exist ONLY inside g_save_dir
    // and ONLY for the active 3DS core (Citra vs Azahar), never in the parent /files/ root directory.
    if (!g_save_dir.empty()) {
        std::string core_lower = g_core_name;
        std::transform(core_lower.begin(), core_lower.end(), core_lower.begin(), ::tolower);
        const bool is_azahar = (core_lower.find("azahar") != std::string::npos);
        const char* active_prefix = is_azahar ? "/Azahar" : "/Citra";
        const char* shader_subpaths[] = {
            "",
            "/shaders",
            "/shaders/opengl",
            "/shaders/opengl/precompiled",
            "/shaders/opengl/precompiled/conventional",
            "/shaders/opengl/precompiled/separate",
            "/shaders/opengl/transferable"
        };
        for (const char* sub : shader_subpaths) {
            std::string full_sdir = g_save_dir + active_prefix + sub;
            mkdir(full_sdir.c_str(), 0777);
        }
    }
}

static void sync_nds_firmware_on_unload() {
    if (g_system_dir.empty()) return;
    ensure_nds_bios_prepared();
}

// Core Function Pointers (dynamic dlopen)
typedef void (*retro_init_t)(void);
typedef void (*retro_deinit_t)(void);
typedef unsigned (*retro_api_version_t)(void);
typedef void (*retro_get_system_info_t)(struct retro_system_info *info);
typedef void (*retro_get_system_av_info_t)(struct retro_system_av_info *info);
typedef void (*retro_set_environment_t)(retro_environment_t);
typedef void (*retro_set_video_refresh_t)(retro_video_refresh_t);
typedef void (*retro_set_audio_sample_t)(retro_audio_sample_t);
typedef void (*retro_set_audio_sample_batch_t)(retro_audio_sample_batch_t);
typedef void (*retro_set_input_poll_t)(retro_input_poll_t);
typedef void (*retro_set_input_state_t)(retro_input_state_t);
typedef void (*retro_set_controller_port_device_t)(unsigned port, unsigned device);
typedef bool (*retro_load_game_t)(const struct retro_game_info *game);
typedef bool (*retro_load_game_special_t)(unsigned game_type, const struct retro_game_info *info, size_t num_info);
typedef void (*retro_unload_game_t)(void);
typedef void (*retro_run_t)(void);
typedef void (*retro_reset_t)(void);
typedef size_t (*retro_serialize_size_t)(void);
typedef bool (*retro_serialize_t)(void *data, size_t size);
typedef bool (*retro_unserialize_t)(const void *data, size_t size);
typedef void* (*retro_get_memory_data_t)(unsigned id);
typedef size_t (*retro_get_memory_size_t)(unsigned id);
typedef void (*retro_cheat_reset_t)(void);
typedef void (*retro_cheat_set_t)(unsigned index, bool enabled, const char *code);

struct CoreFunctions {
    void* handle = nullptr;
    retro_init_t init = nullptr;
    retro_deinit_t deinit = nullptr;
    retro_api_version_t api_version = nullptr;
    retro_get_system_info_t get_system_info = nullptr;
    retro_get_system_av_info_t get_system_av_info = nullptr;
    retro_set_environment_t set_environment = nullptr;
    retro_set_video_refresh_t set_video_refresh = nullptr;
    retro_set_audio_sample_t set_audio_sample = nullptr;
    retro_set_audio_sample_batch_t set_audio_sample_batch = nullptr;
    retro_set_input_poll_t set_input_poll = nullptr;
    retro_set_input_state_t set_input_state = nullptr;
    retro_set_controller_port_device_t set_controller_port_device = nullptr;
    retro_load_game_t load_game = nullptr;
    retro_load_game_special_t load_game_special = nullptr;
    retro_unload_game_t unload_game = nullptr;
    retro_run_t run = nullptr;
    retro_reset_t reset = nullptr;
    retro_serialize_size_t serialize_size = nullptr;
    retro_serialize_t serialize = nullptr;
    retro_unserialize_t unserialize = nullptr;
    retro_get_memory_data_t get_memory_data = nullptr;
    retro_get_memory_size_t get_memory_size = nullptr;
    retro_cheat_reset_t cheat_reset = nullptr;
    retro_cheat_set_t cheat_set = nullptr;
};

static CoreFunctions g_core;
static int g_fbneo_neocdz_subsystem_id = -1;
static std::string g_active_system_tag = "";
static bool g_in_bios_fastboot_preroll = false;
static bool g_is_neogeo_mvs_session = false;
static bool g_is_neogeocd_session = false;
static bool g_neogeo_bios_intro_skipped = false;
static bool g_core_loaded = false;
static bool g_game_loaded = false;
static std::recursive_mutex g_core_mutex; // Protects all core lifecycle calls across threads

static std::string g_last_error = "";
static std::mutex g_error_mutex;

static void set_last_error(const std::string& err) {
    std::lock_guard<std::mutex> lock(g_error_mutex);
    g_last_error = err;
}

// Video State
static const unsigned MAX_FRAME_WIDTH = 1024;
static const unsigned MAX_FRAME_HEIGHT = 768;
static unsigned g_current_width = 160;
static unsigned g_current_height = 144;
static std::atomic<unsigned> g_core_rotation{0}; // Libretro CCW rotation: 0=0°, 1=90° CCW, 2=180°, 3=270° CCW
static std::atomic<float> g_core_aspect_ratio{0.0f};
static std::vector<uint32_t> g_video_frame(MAX_FRAME_WIDTH * MAX_FRAME_HEIGHT, 0xFF0FBC9B); // RGBA8888 in little-endian
static std::vector<uint8_t> g_raw_frame_luminance(MAX_FRAME_WIDTH * MAX_FRAME_HEIGHT, 255); // 0..3 shade or luminance
static std::vector<bool> g_is_color_pixel(MAX_FRAME_WIDTH * MAX_FRAME_HEIGHT, false);
static std::mutex g_video_mutex;
static bool g_new_frame_available = false;
static std::atomic<bool> g_request_hw_capture{false};

static bool g_first_video_frame_logged = false;
static bool g_first_audio_batch_logged = false;

// Audio State (16-bit stereo PCM)
static std::vector<int16_t> g_audio_buffer;
static std::mutex g_audio_mutex;
static const size_t MAX_AUDIO_BUFFER = 44100 * 4; // ~2 sec buffer cap
static std::string g_current_rom_path;

// Rewind State Ring Buffer
static const size_t MAX_REWIND_STATES = 600; // Stores up to ~30-40 seconds of rewind history
static std::deque<std::vector<uint8_t>> g_rewind_buffer;
static std::mutex g_rewind_mutex;

static void clear_rewind_buffer_locked() {
    std::lock_guard<std::mutex> rlock(g_rewind_mutex);
    g_rewind_buffer.clear();
}

// Input State (bitmask matching RETRO_DEVICE_ID_JOYPAD_*)
static uint32_t g_joypad_mask = 0;
static int16_t g_analog_left_x = 0;
static int16_t g_analog_left_y = 0;
static int16_t g_analog_right_x = 0;
static int16_t g_analog_right_y = 0;

// Hardware Accelerated Rendering (OpenGL ES 2.0 / 3.0 via EGL)
static struct retro_hw_render_callback g_hw_render_cb = {};
static bool g_hw_render_enabled = false;
static bool g_hw_context_initialized = false;
static EGLDisplay g_egl_display = EGL_NO_DISPLAY;
static EGLContext g_egl_context = EGL_NO_CONTEXT;
static EGLSurface g_egl_surface = EGL_NO_SURFACE;
static EGLSurface g_pbuffer_surface = EGL_NO_SURFACE;
static EGLConfig g_egl_config = nullptr;
static ANativeWindow* g_native_window = nullptr;
static ANativeWindow* g_pending_window = nullptr;
static std::mutex g_surface_mutex;
static bool g_surface_dirty = false;
static std::atomic<bool> g_variables_dirty{false};

static GLuint g_hw_fbo = 0;
static GLuint g_hw_color_tex = 0;
static GLuint g_hw_depth_rb = 0;
static unsigned g_hw_fbo_width = 0;
static unsigned g_hw_fbo_height = 0;
static std::vector<uint8_t> g_hw_readback_pixels;
static GLuint g_hw_readback_pbos[2] = {0, 0};
static size_t g_hw_pbo_byte_size = 0;
static int g_hw_pbo_index = 0;
static bool g_hw_pbo_primed = false;

static retro_proc_address_t cb_hw_get_proc_address(const char *sym) {
    if (!sym) return nullptr;

    // Check directly in system libraries first: on Android, eglGetProcAddress frequently returns NULL
    // for standard GLES 2.0 / 3.0 functions (e.g. glViewport, glClear, glDrawArrays), causing libretro GLSM/GLideN64 to fail.
    static void *libgles3 = nullptr;
    static void *libgles2 = nullptr;
    static void *libegl = nullptr;
    if (!libgles3) libgles3 = dlopen("libGLESv3.so", RTLD_LAZY | RTLD_GLOBAL);
    if (!libgles2) libgles2 = dlopen("libGLESv2.so", RTLD_LAZY | RTLD_GLOBAL);
    if (!libegl) libegl = dlopen("libEGL.so", RTLD_LAZY | RTLD_GLOBAL);

    void *func = nullptr;
    if (libgles3) func = dlsym(libgles3, sym);
    if (!func && libgles2) func = dlsym(libgles2, sym);
    if (!func && libegl) func = dlsym(libegl, sym);
    if (!func) func = (void *)eglGetProcAddress(sym);
    return (retro_proc_address_t)func;
}

static uintptr_t cb_hw_get_current_framebuffer(void) {
    return (uintptr_t)g_hw_fbo;
}

static bool is_dual_screen_offscreen_system() {
    return g_active_system_tag == "3DS" ||
           g_active_system_tag == "N3DS" ||
           g_active_system_tag == "NINTENDO3DS" ||
           g_active_system_tag == "NINTENDO_3DS" ||
           g_active_system_tag == "CITRA" ||
           g_active_system_tag == "NDS" ||
           g_active_system_tag == "DS" ||
           g_active_system_tag == "NINTENDODS" ||
           g_active_system_tag == "NINTENDO_DS";
}

static bool init_egl_context(enum retro_hw_context_type context_type, unsigned major, unsigned minor) {
    LOGI("[HW_RENDER] Initializing EGL context (type=%d, ver=%u.%u)...", (int)context_type, major, minor);
    add_telemetry_log("HW_RENDER", "Inicializando contexto EGL OpenGL ES para aceleración gráfica 3D...");

    if (g_egl_display == EGL_NO_DISPLAY) {
        g_egl_display = eglGetDisplay(EGL_DEFAULT_DISPLAY);
        if (g_egl_display == EGL_NO_DISPLAY) {
            LOGE("[HW_RENDER] eglGetDisplay failed");
            add_telemetry_log("HW_RENDER ERROR", "eglGetDisplay falló");
            return false;
        }

        EGLint egl_major = 0, egl_minor = 0;
        if (!eglInitialize(g_egl_display, &egl_major, &egl_minor)) {
            LOGE("[HW_RENDER] eglInitialize failed");
            add_telemetry_log("HW_RENDER ERROR", "eglInitialize falló");
            return false;
        }
        LOGI("[HW_RENDER] EGL initialized version %d.%d", egl_major, egl_minor);
    }

    // Clean up any previous context/surfaces if re-initializing on same core
    if (g_egl_context != EGL_NO_CONTEXT) {
        EGLSurface active_surf = (g_egl_surface != EGL_NO_SURFACE) ? g_egl_surface : g_pbuffer_surface;
        if (active_surf != EGL_NO_SURFACE) {
            eglMakeCurrent(g_egl_display, active_surf, active_surf, g_egl_context);
        }
        if (g_hw_fbo != 0) {
            glDeleteFramebuffers(1, &g_hw_fbo);
            g_hw_fbo = 0;
        }
        if (g_hw_color_tex != 0) {
            glDeleteTextures(1, &g_hw_color_tex);
            g_hw_color_tex = 0;
        }
        if (g_hw_depth_rb != 0) {
            glDeleteRenderbuffers(1, &g_hw_depth_rb);
            g_hw_depth_rb = 0;
        }
        if (g_hw_readback_pbos[0] != 0 || g_hw_readback_pbos[1] != 0) {
            glDeleteBuffers(2, g_hw_readback_pbos);
            g_hw_readback_pbos[0] = 0;
            g_hw_readback_pbos[1] = 0;
        }
        g_hw_pbo_byte_size = 0;
        g_hw_pbo_index = 0;
        g_hw_pbo_primed = false;
        eglMakeCurrent(g_egl_display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
        if (g_egl_surface != EGL_NO_SURFACE && g_egl_surface != g_pbuffer_surface) {
            eglDestroySurface(g_egl_display, g_egl_surface);
        }
        g_egl_surface = EGL_NO_SURFACE;
        if (g_pbuffer_surface != EGL_NO_SURFACE) {
            eglDestroySurface(g_egl_display, g_pbuffer_surface);
            g_pbuffer_surface = EGL_NO_SURFACE;
        }
        eglDestroyContext(g_egl_display, g_egl_context);
        g_egl_context = EGL_NO_CONTEXT;
    }

    // Try OpenGL ES 3.x or 2.0 based on context_type
    EGLint renderable_type = EGL_OPENGL_ES2_BIT;
    EGLint gles_version = 2;
    if (context_type == RETRO_HW_CONTEXT_OPENGLES3 ||
        (context_type == RETRO_HW_CONTEXT_OPENGLES_VERSION && major >= 3) ||
        context_type == RETRO_HW_CONTEXT_OPENGL_CORE ||
        context_type == RETRO_HW_CONTEXT_OPENGL) {
        renderable_type = EGL_OPENGL_ES3_BIT_KHR;
        gles_version = 3;
    }

    EGLint config_attribs[] = {
        EGL_SURFACE_TYPE, EGL_WINDOW_BIT | EGL_PBUFFER_BIT,
        EGL_RENDERABLE_TYPE, renderable_type,
        EGL_RED_SIZE, 8,
        EGL_GREEN_SIZE, 8,
        EGL_BLUE_SIZE, 8,
        EGL_ALPHA_SIZE, 8,
        EGL_DEPTH_SIZE, (g_hw_render_cb.depth ? 24 : 0),
        EGL_STENCIL_SIZE, (g_hw_render_cb.stencil ? 8 : 0),
        EGL_NONE
    };

    EGLint num_configs = 0;
    if (!eglChooseConfig(g_egl_display, config_attribs, &g_egl_config, 1, &num_configs) || num_configs == 0) {
        // Fallback with 16-bit depth
        EGLint fallback_attribs[] = {
            EGL_SURFACE_TYPE, EGL_WINDOW_BIT | EGL_PBUFFER_BIT,
            EGL_RENDERABLE_TYPE, EGL_OPENGL_ES2_BIT,
            EGL_RED_SIZE, 8,
            EGL_GREEN_SIZE, 8,
            EGL_BLUE_SIZE, 8,
            EGL_ALPHA_SIZE, 8,
            EGL_DEPTH_SIZE, 16,
            EGL_NONE
        };
        if (!eglChooseConfig(g_egl_display, fallback_attribs, &g_egl_config, 1, &num_configs) || num_configs == 0) {
            LOGE("[HW_RENDER] eglChooseConfig failed to find matching configuration");
            add_telemetry_log("HW_RENDER ERROR", "eglChooseConfig no encontró configuración compatible");
            return false;
        }
        gles_version = 2;
    }

    // Try OpenGL ES 3.0 context creation first to maximize modern GPU pipeline
    EGLint context_attribs_v3[] = {
        EGL_CONTEXT_CLIENT_VERSION, 3,
        EGL_NONE
    };
    g_egl_context = eglCreateContext(g_egl_display, g_egl_config, EGL_NO_CONTEXT, context_attribs_v3);

    // Fallback to OpenGL ES 2.0 if GLES 3 context creation fails
    if (g_egl_context == EGL_NO_CONTEXT) {
        EGLint ctx_fallback[] = { EGL_CONTEXT_CLIENT_VERSION, 2, EGL_NONE };
        g_egl_context = eglCreateContext(g_egl_display, g_egl_config, EGL_NO_CONTEXT, ctx_fallback);
        if (g_egl_context == EGL_NO_CONTEXT) {
            LOGE("[HW_RENDER] eglCreateContext failed with error 0x%x", eglGetError());
            add_telemetry_log("HW_RENDER ERROR", "eglCreateContext falló");
            return false;
        }
    }

    // Try creating real Window Surface if ANativeWindow is present (and not a dual-screen offscreen system like 3DS/NDS)
    {
        std::lock_guard<std::mutex> slock(g_surface_mutex);
        ANativeWindow* target_pending = g_surface_valid.load(std::memory_order_acquire) ? g_pending_window : nullptr;
        if (g_native_window != target_pending) {
            if (target_pending != nullptr) {
                ANativeWindow_acquire(target_pending);
            }
            if (g_native_window != nullptr) {
                ANativeWindow_release(g_native_window);
            }
            g_native_window = target_pending;
        }
        g_surface_dirty = false;
        if (g_native_window != nullptr && !is_dual_screen_offscreen_system()) {
            EGLint visual_id = 0;
            if (eglGetConfigAttrib(g_egl_display, g_egl_config, EGL_NATIVE_VISUAL_ID, &visual_id) && visual_id > 0) {
                ANativeWindow_setBuffersGeometry(g_native_window, 0, 0, visual_id);
            }
            g_egl_surface = eglCreateWindowSurface(g_egl_display, g_egl_config, g_native_window, nullptr);
            if (g_egl_surface != EGL_NO_SURFACE) {
                LOGI("[HW_RENDER] Superficie de ventana EGL creada directamente en ANativeWindow (%p).", g_egl_surface);
                add_telemetry_log("HW_RENDER", "Superficie de ventana EGL vinculada directamente en ANativeWindow.");
            }
        }
    }

    // Create offscreen Pbuffer surface for continuous rendering backing
    if (g_pbuffer_surface == EGL_NO_SURFACE) {
        EGLint pbuffer_attribs[] = {
            EGL_WIDTH, 640,
            EGL_HEIGHT, 480,
            EGL_NONE
        };
        g_pbuffer_surface = eglCreatePbufferSurface(g_egl_display, g_egl_config, pbuffer_attribs);
    }

    if (g_egl_surface == EGL_NO_SURFACE) {
        g_egl_surface = g_pbuffer_surface;
    }

    if (!eglMakeCurrent(g_egl_display, g_egl_surface, g_egl_surface, g_egl_context)) {
        LOGE("[HW_RENDER] eglMakeCurrent failed with error 0x%x", eglGetError());
        add_telemetry_log("HW_RENDER ERROR", "eglMakeCurrent falló");
        return false;
    }

    // Disable forced VSync waiting (eglSwapInterval 0) to avoid 20/30 FPS loop throttling
    eglSwapInterval(g_egl_display, 0);

    LOGI("[HW_RENDER] Contexto EGL y FBO listos. GL_VERSION: %s, GL_RENDERER: %s",
         (const char*)glGetString(GL_VERSION), (const char*)glGetString(GL_RENDERER));

    char hw_log[256];
    snprintf(hw_log, sizeof(hw_log), "Aceleración GLES activa: %s (%s)", (const char*)glGetString(GL_RENDERER), (const char*)glGetString(GL_VERSION));
    add_telemetry_log("HW_RENDER", hw_log);

    return true;
}

static void setup_hw_framebuffer(unsigned width, unsigned height) {
    if (width == 0) width = 640;
    if (height == 0) height = 480;

    unsigned alloc_w = width;
    unsigned alloc_h = height;

    if (g_hw_fbo != 0 && g_hw_fbo_width == alloc_w && g_hw_fbo_height == alloc_h) {
        glBindFramebuffer(GL_FRAMEBUFFER, g_hw_fbo);
        glViewport(0, 0, alloc_w, alloc_h);
        return;
    }

    g_hw_fbo_width = alloc_w;
    g_hw_fbo_height = alloc_h;

    if (g_hw_fbo == 0) {
        glGenFramebuffers(1, &g_hw_fbo);
    }
    glBindFramebuffer(GL_FRAMEBUFFER, g_hw_fbo);

    // Use GL_TEXTURE_2D for GL_COLOR_ATTACHMENT0 so libretro glsm (Mupen64Plus-Next / ParaLLEl N64 / GLideN64)
    // and GL_EXT_copy_image operations see a valid texture object attached to the frontend FBO.
    if (g_hw_color_tex == 0) {
        glGenTextures(1, &g_hw_color_tex);
    }
    glBindTexture(GL_TEXTURE_2D, g_hw_color_tex);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, alloc_w, alloc_h, 0, GL_RGBA, GL_UNSIGNED_BYTE, nullptr);
    if (glGetError() != GL_NO_ERROR) {
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, alloc_w, alloc_h, 0, GL_RGBA, GL_UNSIGNED_BYTE, nullptr);
        while (glGetError() != GL_NO_ERROR) {}
    }
    glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, g_hw_color_tex, 0);
    glBindTexture(GL_TEXTURE_2D, 0);

    if (g_hw_render_cb.depth && g_hw_render_cb.stencil) {
        if (g_hw_depth_rb == 0) glGenRenderbuffers(1, &g_hw_depth_rb);
        glBindRenderbuffer(GL_RENDERBUFFER, g_hw_depth_rb);
        glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH24_STENCIL8, alloc_w, alloc_h);
        if (glGetError() != GL_NO_ERROR) {
            glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT16, alloc_w, alloc_h);
            while (glGetError() != GL_NO_ERROR) {}
            glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, g_hw_depth_rb);
        } else {
            // Bind both GL_DEPTH_ATTACHMENT and GL_STENCIL_ATTACHMENT explicitly so queries to GL_DEPTH_ATTACHMENT succeed
            glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, g_hw_depth_rb);
            glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_STENCIL_ATTACHMENT, GL_RENDERBUFFER, g_hw_depth_rb);
        }
    } else if (g_hw_render_cb.depth) {
        if (g_hw_depth_rb == 0) glGenRenderbuffers(1, &g_hw_depth_rb);
        glBindRenderbuffer(GL_RENDERBUFFER, g_hw_depth_rb);
        glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT24, alloc_w, alloc_h);
        if (glGetError() != GL_NO_ERROR) {
            glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT16, alloc_w, alloc_h);
            while (glGetError() != GL_NO_ERROR) {}
        }
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, g_hw_depth_rb);
    } else if (g_hw_render_cb.stencil) {
        if (g_hw_depth_rb == 0) glGenRenderbuffers(1, &g_hw_depth_rb);
        glBindRenderbuffer(GL_RENDERBUFFER, g_hw_depth_rb);
        glRenderbufferStorage(GL_RENDERBUFFER, GL_STENCIL_INDEX8, alloc_w, alloc_h);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_STENCIL_ATTACHMENT, GL_RENDERBUFFER, g_hw_depth_rb);
    }
    glBindRenderbuffer(GL_RENDERBUFFER, 0);

    GLenum status = glCheckFramebufferStatus(GL_FRAMEBUFFER);
    if (status != GL_FRAMEBUFFER_COMPLETE) {
        LOGE("[HW_RENDER] Framebuffer not complete: 0x%x", status);
    } else {
        LOGI("[HW_RENDER] FBO %u configured (%ux%u, tex=%u, depth=%u)", g_hw_fbo, alloc_w, alloc_h, g_hw_color_tex, g_hw_depth_rb);
    }

    glViewport(0, 0, alloc_w, alloc_h);
    while (glGetError() != GL_NO_ERROR) {}
}

static void bind_safe_teardown_egl_surface(bool reinstall_handlers = true) {
    EGLDisplay dpy = g_egl_display;
    EGLContext ctx = g_egl_context;
    EGLSurface pbuf = g_pbuffer_surface;
    EGLSurface old_win_surf = EGL_NO_SURFACE;
    ANativeWindow* win_to_release = nullptr;
    {
        std::lock_guard<std::mutex> slock(g_surface_mutex);
        if (g_egl_surface != EGL_NO_SURFACE && g_egl_surface != pbuf) {
            old_win_surf = g_egl_surface;
            g_egl_surface = pbuf;
        }
        if (g_native_window != nullptr) {
            win_to_release = g_native_window;
            g_native_window = nullptr;
        }
        g_surface_dirty = (g_pending_window != nullptr && g_surface_valid.load(std::memory_order_acquire));
    }

    if (dpy != EGL_NO_DISPLAY && ctx != EGL_NO_CONTEXT) {
        run_with_crash_guard("bind_safe_teardown_egl_surface", [=]() {
            if (old_win_surf != EGL_NO_SURFACE) {
                if (pbuf != EGL_NO_SURFACE) {
                    eglMakeCurrent(dpy, pbuf, pbuf, ctx);
                } else {
                    eglMakeCurrent(dpy, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
                }
                eglDestroySurface(dpy, old_win_surf);
            } else if (pbuf != EGL_NO_SURFACE) {
                eglMakeCurrent(dpy, pbuf, pbuf, ctx);
            }
        }, reinstall_handlers);
    }

    if (win_to_release != nullptr) {
        ANativeWindow_release(win_to_release);
    }
}

static void destroy_egl_context() {
    bind_safe_teardown_egl_surface();

    if (g_hw_render_cb.context_destroy) {
        run_with_crash_guard("hw_render_cb.context_destroy", []() {
            g_hw_render_cb.context_destroy();
        });
        g_hw_render_cb.context_destroy = nullptr;
    }

    EGLDisplay dpy = g_egl_display;
    EGLContext ctx = EGL_NO_CONTEXT;
    EGLSurface surf = EGL_NO_SURFACE;
    EGLSurface pbuf = EGL_NO_SURFACE;
    ANativeWindow* win_to_release = nullptr;
    GLuint fbo = 0, tex = 0, rb = 0;
    GLuint pbos[2] = {0, 0};

    {
        std::lock_guard<std::mutex> slock(g_surface_mutex);
        ctx = g_egl_context;
        surf = g_egl_surface;
        pbuf = g_pbuffer_surface;
        fbo = g_hw_fbo;
        tex = g_hw_color_tex;
        rb = g_hw_depth_rb;
        pbos[0] = g_hw_readback_pbos[0];
        pbos[1] = g_hw_readback_pbos[1];

        g_hw_fbo = 0;
        g_hw_color_tex = 0;
        g_hw_depth_rb = 0;
        g_hw_readback_pbos[0] = 0;
        g_hw_readback_pbos[1] = 0;
        g_hw_pbo_byte_size = 0;
        g_hw_pbo_index = 0;
        g_hw_pbo_primed = false;
        g_egl_surface = EGL_NO_SURFACE;
        g_pbuffer_surface = EGL_NO_SURFACE;
        g_egl_context = EGL_NO_CONTEXT;

        if (g_native_window != nullptr) {
            win_to_release = g_native_window;
            g_native_window = nullptr;
        }
        g_surface_dirty = (g_pending_window != nullptr && g_surface_valid.load(std::memory_order_acquire));
    }

    if (dpy != EGL_NO_DISPLAY && (ctx != EGL_NO_CONTEXT || surf != EGL_NO_SURFACE || pbuf != EGL_NO_SURFACE)) {
        run_with_crash_guard("destroy_egl_context", [=]() {
            if (ctx != EGL_NO_CONTEXT && pbuf != EGL_NO_SURFACE) {
                eglMakeCurrent(dpy, pbuf, pbuf, ctx);
            }
            if (eglGetCurrentContext() == ctx && ctx != EGL_NO_CONTEXT) {
                if (fbo != 0) glDeleteFramebuffers(1, &fbo);
                if (tex != 0) glDeleteTextures(1, &tex);
                if (rb != 0) glDeleteRenderbuffers(1, &rb);
                if (pbos[0] != 0 || pbos[1] != 0) glDeleteBuffers(2, pbos);
            }
            eglMakeCurrent(dpy, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
            if (surf != EGL_NO_SURFACE && surf != pbuf) {
                eglDestroySurface(dpy, surf);
            }
            if (pbuf != EGL_NO_SURFACE) {
                eglDestroySurface(dpy, pbuf);
            }
            if (ctx != EGL_NO_CONTEXT) {
                eglDestroyContext(dpy, ctx);
            }
        });
    }

    if (win_to_release != nullptr) {
        ANativeWindow_release(win_to_release);
    }

    g_hw_fbo_width = 0;
    g_hw_fbo_height = 0;
    g_hw_context_initialized = false;
    g_hw_render_enabled = false;
    memset(&g_hw_render_cb, 0, sizeof(g_hw_render_cb));
}

// Helper to create 32-bit pixel value for AndroidBitmap RGBA_8888 (Little-Endian: Byte0=R, Byte1=G, Byte2=B, Byte3=A)
static inline uint32_t make_rgba(uint8_t r, uint8_t g, uint8_t b, uint8_t a = 0xFF) {
    return ((uint32_t)a << 24) | ((uint32_t)b << 16) | ((uint32_t)g << 8) | ((uint32_t)r);
}

// Color Palettes for Classic 8-bit GB (DMG)
static const uint32_t PALETTES[6][4] = {
    // 0: Authentic Game Boy LCD (Original DMG Olive Green Matrix)
    { make_rgba(0x8F, 0x9D, 0x70), make_rgba(0x68, 0x78, 0x4B), make_rgba(0x40, 0x4E, 0x2D), make_rgba(0x1E, 0x28, 0x14) },
    // 1: Classic BGB Green (High Contrast Lime)
    { make_rgba(0x9B, 0xBC, 0x0F), make_rgba(0x8B, 0xAC, 0x0F), make_rgba(0x30, 0x62, 0x30), make_rgba(0x0F, 0x38, 0x0F) },
    // 2: Game Boy Pocket (True Grayscale)
    { make_rgba(0xE0, 0xE0, 0xE0), make_rgba(0xA0, 0xA0, 0xA0), make_rgba(0x50, 0x50, 0x50), make_rgba(0x10, 0x10, 0x10) },
    // 3: Warm Sepia
    { make_rgba(0xF5, 0xD6, 0xB4), make_rgba(0xD8, 0xA4, 0x7F), make_rgba(0x8C, 0x5B, 0x3E), make_rgba(0x36, 0x20, 0x13) },
    // 4: Game Boy Light (Teal Backlight)
    { make_rgba(0x00, 0xE5, 0xFF), make_rgba(0x00, 0x9E, 0xB3), make_rgba(0x00, 0x56, 0x66), make_rgba(0x00, 0x22, 0x29) },
    // 5: Cyberpunk / Neon Green
    { make_rgba(0x00, 0xFF, 0xCC), make_rgba(0x00, 0xB3, 0x92), make_rgba(0x00, 0x66, 0x53), make_rgba(0x0D, 0x1B, 0x1E) }
};
static int g_current_palette_id = 0;
static bool g_is_color_game = true;
static bool g_is_gameboy = false;
static int g_audio_sample_rate = 44100;

static void cb_log(enum retro_log_level level, const char *fmt, ...) {
    if (level == RETRO_LOG_DEBUG && g_hw_run_frame_count > 5) {
        return;
    }
    char buf[1024];
    va_list args;
    va_start(args, fmt);
    vsnprintf(buf, sizeof(buf), fmt, args);
    va_end(args);
    size_t len = strlen(buf);
    while (len > 0 && (buf[len - 1] == '\n' || buf[len - 1] == '\r')) {
        buf[--len] = '\0';
    }
    LOGI("[Core] %s", buf);
    if (len > 0) {
        const char* tag = "CORE_INFO";
        if (level == RETRO_LOG_ERROR) tag = "CORE_ERR";
        else if (level == RETRO_LOG_WARN) tag = "CORE_WARN";
        else if (level == RETRO_LOG_DEBUG) tag = "CORE_DBG";
        snprintf(g_last_core_log, sizeof(g_last_core_log), "[%s] %s", tag, buf);
        add_telemetry_log(tag, buf);
    }
}

static bool cb_set_rumble_state(unsigned port, unsigned effect, uint16_t strength) {
    return true;
}

// Re-apply current palette to current frame in memory (Live color swap)
static void reapply_palette_locked() {
    if (g_is_color_game) return;
    const uint32_t* pal = PALETTES[g_current_palette_id % 6];
    size_t total = g_current_width * g_current_height;
    if (g_video_frame.size() < total || g_raw_frame_luminance.size() < total) return;

    for (size_t i = 0; i < total; i++) {
        if (!g_is_color_pixel[i]) {
            uint8_t shade = g_raw_frame_luminance[i] & 3;
            g_video_frame[i] = pal[shade];
        }
    }
}

// -------------------------------------------------------------
// Libretro Environment Callbacks
// -------------------------------------------------------------
static bool cb_environment(unsigned cmd, void *data) {
    char cmd_buf[128];
    snprintf(cmd_buf, sizeof(cmd_buf), "[cb_environment] Recibido cmd=%u", cmd);
    LOGI("%s", cmd_buf);

    switch (cmd) {
        case RETRO_ENVIRONMENT_SET_PIXEL_FORMAT: {
            if (!data) {
                LOGE("[cb_environment] RETRO_ENVIRONMENT_SET_PIXEL_FORMAT recibido con data = NULL");
                add_telemetry_log("ENV", "SET_PIXEL_FORMAT falló: data es NULL");
                return false;
            }
            enum retro_pixel_format fmt = *(enum retro_pixel_format*)data;
            const char* fmt_str = "Desconocido";
            if (fmt == RETRO_PIXEL_FORMAT_0RGB1555) fmt_str = "0RGB1555";
            else if (fmt == RETRO_PIXEL_FORMAT_XRGB8888) fmt_str = "XRGB8888";
            else if (fmt == RETRO_PIXEL_FORMAT_RGB565) fmt_str = "RGB565";

            bool accepted = (fmt == RETRO_PIXEL_FORMAT_RGB565 || fmt == RETRO_PIXEL_FORMAT_XRGB8888 || fmt == RETRO_PIXEL_FORMAT_0RGB1555);
            char log_buf[256];
            snprintf(log_buf, sizeof(log_buf), "RETRO_ENVIRONMENT_SET_PIXEL_FORMAT: formato solicitado=%d (%s), aceptado=%s", (int)fmt, fmt_str, accepted ? "SI" : "NO");
            LOGI("%s", log_buf);
            add_telemetry_log("ENV", log_buf);

            if (accepted) {
                g_pixel_format = fmt;
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_GET_SYSTEM_DIRECTORY: {
            if (data) {
                const char* dir = g_system_dir.empty() ? "/data/local/tmp" : g_system_dir.c_str();
                *(const char**)data = dir;
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_GET_SAVE_DIRECTORY: {
            if (data) {
                const char* dir = g_save_dir.empty() ? "/data/local/tmp" : g_save_dir.c_str();
                *(const char**)data = dir;
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_GET_CAN_DUPE: {
            if (data) {
                *(bool*)data = true;
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_GET_PREFERRED_HW_RENDER:
        case RETRO_ENVIRONMENT_GET_PREFERRED_HW_RENDER_EXPERIMENTAL: {
            if (data) {
                *(unsigned*)data = RETRO_HW_CONTEXT_OPENGLES3;
                LOGI("[HW_RENDER] GET_PREFERRED_HW_RENDER -> RETRO_HW_CONTEXT_OPENGLES3");
                add_telemetry_log("HW_RENDER", "GET_PREFERRED_HW_RENDER -> RETRO_HW_CONTEXT_OPENGLES3");
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_SET_HW_RENDER:
        case RETRO_ENVIRONMENT_SET_HW_RENDER_EXPERIMENTAL: {
            struct retro_hw_render_callback *hw = (struct retro_hw_render_callback *)data;
            if (!hw) {
                LOGE("[HW_RENDER] Fallo: data es NULL");
                return false;
            }

            LOGI("[HW_RENDER] Core solicita HW render (cmd=%u): context_type=%d, ver=%u.%u, depth=%d, stencil=%d, bottom_left=%d", 
                 cmd, (int)hw->context_type, hw->version_major, hw->version_minor,
                 hw->depth ? 1 : 0, hw->stencil ? 1 : 0, hw->bottom_left_origin ? 1 : 0);

            // Solicitamos contexto OpenGL ES 3.0 o superior compatible con Beetle PSX HW / Swanstation
            hw->context_type = RETRO_HW_CONTEXT_OPENGL_ES;
            hw->version_major = 3;
            hw->version_minor = 0;
            hw->cache_context = true;
            hw->get_proc_address = cb_hw_get_proc_address;
            hw->get_current_framebuffer = cb_hw_get_current_framebuffer;

            // Guardamos la estructura de hardware global de la app
            g_hw_render_cb = *hw;
            g_osd_is_hw_render.store(true, std::memory_order_relaxed); // Forzamos indicador GLES3 en el OSD

            // Inicializar contexto EGL OpenGL ES
            if (!init_egl_context(hw->context_type, hw->version_major, hw->version_minor)) {
                LOGE("[HW_RENDER] Error en init_egl_context");
                return false;
            }

            // FBO inicial por defecto
            setup_hw_framebuffer(640, 480);
            g_hw_render_enabled = true;
            g_hw_context_initialized = true;

            // Ensure EGL context is made current on this thread immediately so core load_game can initialize GL
            EGLSurface active_surf = (g_egl_surface != EGL_NO_SURFACE) ? g_egl_surface : g_pbuffer_surface;
            if (g_egl_display != EGL_NO_DISPLAY && g_egl_context != EGL_NO_CONTEXT && active_surf != EGL_NO_SURFACE) {
                eglMakeCurrent(g_egl_display, active_surf, active_surf, g_egl_context);
            }

            LOGI("[HW_RENDER] Contexto EGL y FBO listos. Retornando true.");
            add_telemetry_log("HW_RENDER", "Contexto EGL y FBO listos para HW render.");
            return true;
        }
        case RETRO_ENVIRONMENT_SET_HW_SHARED_CONTEXT:
        case (44 | 0x80000): {
            // Return false so GLES cores render synchronously on the main emulation thread where g_egl_context is bound
            return false;
        }
        case RETRO_ENVIRONMENT_SET_HW_RENDER_CONTEXT_NEGOTIATION_INTERFACE:
        case (45 | 0x80000): {
            // Return false so cores do not attempt Vulkan context negotiation
            return false;
        }
        case RETRO_ENVIRONMENT_GET_INPUT_BITMASKS:
        case RETRO_ENVIRONMENT_GET_INPUT_BITMASKS_STD: {
            if (data) {
                *(bool*)data = true;
            }
            return true;
        }
        case RETRO_ENVIRONMENT_GET_INPUT_DEVICE_CAPABILITIES: {
            if (data) {
                *(uint64_t*)data = (1ULL << RETRO_DEVICE_JOYPAD) | (1ULL << RETRO_DEVICE_ANALOG) | (1ULL << RETRO_DEVICE_POINTER);
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_GET_INPUT_MAX_USERS: {
            if (data) {
                *(unsigned*)data = 4;
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_GET_CORE_ASSETS_DIRECTORY: {
            if (data) {
                const char* dir = g_save_dir.empty() ? "/data/local/tmp" : g_save_dir.c_str();
                *(const char**)data = dir;
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_GET_USERNAME: {
            if (data) {
                *(const char**)data = "Player";
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_GET_LANGUAGE: {
            if (data) {
                std::string bl = g_bios_language;
                std::transform(bl.begin(), bl.end(), bl.begin(), ::tolower);
                unsigned lang = 3; // RETRO_LANGUAGE_SPANISH (3) by default
                if (bl == "english" || bl == "en") lang = 0; // RETRO_LANGUAGE_ENGLISH
                else if (bl == "japanese" || bl == "ja") lang = 1; // RETRO_LANGUAGE_JAPANESE
                else if (bl == "french" || bl == "fr") lang = 2; // RETRO_LANGUAGE_FRENCH
                else if (bl == "german" || bl == "de") lang = 4; // RETRO_LANGUAGE_GERMAN
                else if (bl == "italian" || bl == "it") lang = 5; // RETRO_LANGUAGE_ITALIAN
                *(unsigned*)data = lang;
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_GET_RUMBLE_INTERFACE: {
            if (data) {
                struct RumbleInterface { void* set_rumble_state; };
                ((RumbleInterface*)data)->set_rumble_state = (void*)cb_set_rumble_state;
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_GET_VARIABLE: {
            struct retro_variable *var = (struct retro_variable*)data;
            if (!var || !var->key) return false;
            std::string k(var->key);
            std::string k_lower = k;
            for (auto &c : k_lower) c = (char)tolower(c);

            // Variables de arranque de SwanStation / DuckStation
            if (k == "swanstation_boot_mode" || k == "swanstation_BootMode") {
                var->value = g_skip_bios ? "Fast Boot" : "Normal Boot";
                return true;
            }
            else if (k == "swanstation_fast_boot" || k == "swanstation_FastBoot" || 
                     k == "swanstation_enable_fast_boot" || k == "duckstation_fast_boot") {
                var->value = g_skip_bios ? "true" : "false";
                return true;
            }
            else if (k == "swanstation_show_bios_boot_logo" || k == "swanstation_ShowBIOSBootLogo" || 
                     k == "duckstation_show_boot_logo") {
                var->value = g_skip_bios ? "false" : "true";
                return true;
            }
            else if (k == "swanstation_BIOS_PatchFastBoot") {
                var->value = g_skip_bios ? "true" : "false";
                return true;
            }

            if (k_lower == "picodrive_input1" || k_lower == "picodrive_input2") var->value = "6 button pad";
            else if (k_lower == "picodrive_region") var->value = "Auto";
            else if (k_lower == "picodrive_ramcart") var->value = "disabled";
            else if (k_lower == "picodrive_renderer") var->value = "accurate";
            else if (k_lower == "picodrive_aspect") var->value = "4:3";
            else if (k_lower == "picodrive_bios") var->value = g_skip_bios ? "disabled" : "enabled";
            else if (k_lower == "picodrive_skip_bios") var->value = g_skip_bios ? "enabled" : "disabled";
            else if (k_lower == "genesis_plus_gx_system_region" || k_lower == "genesis_plus_gx_system_hw") var->value = "Auto";
            else if (k_lower == "genesis_plus_gx_add_on") var->value = "auto";
            else if (k_lower == "genesis_plus_gx_cd_latency") {
                bool is_md_msu = (g_active_system_tag == "MEGADRIVE_MSU" || g_active_system_tag == "MD_MSU" || g_active_system_tag == "MSUMD");
                var->value = is_md_msu ? "disabled" : "enabled";
            }
            else if (k_lower == "genesis_plus_gx_force_dtvp" || k_lower == "genesis_plus_gx_overscan") var->value = "disabled";
            else if (k_lower == "genesis_plus_gx_bios") var->value = g_skip_bios ? "disabled" : "enabled";
            else if (k_lower == "genesis_plus_gx_bram") var->value = "per game";
            else if (k_lower == "genesis_plus_gx_ram_cart" || k_lower == "genesis_plus_gx_cart") var->value = "disabled";
            else if (k_lower == "genesis_plus_gx_addr_error") var->value = "enabled";
            else if (k_lower == "picodrive_ramcart") var->value = "disabled";
            else if (k_lower == "genesis_plus_gx_ym2413" || k_lower == "genesis_plus_gx_sms_mapper" || k_lower == "genesis_plus_gx_aspect") var->value = "Auto";
            else if (k_lower == "gearsystem_system" || k_lower == "gearsystem_region" || k_lower == "gearsystem_timing" || k_lower == "gearsystem_mapper") var->value = "Auto";
            else if (k_lower == "gearsystem_bios") var->value = g_skip_bios ? "Disabled" : "Auto";
            else if (k_lower == "gearsystem_overscan") var->value = "Disabled";
            // GBA / GB / GBC BIOS options (mGBA, SameBoy, Gambatte, VBA-Next, Gearboy)
            else if (k_lower == "mgba_skip_bios") var->value = g_skip_bios ? "ON" : "OFF";
            else if (k_lower == "mgba_use_bios") var->value = g_skip_bios ? "OFF" : "ON";
            else if (k_lower == "mgba_bios" || k_lower == "mgba_force_bios" || k_lower == "vbanext_bios" || k_lower == "gba_bios") {
                var->value = (!g_selected_gba_bios.empty() && g_selected_gba_bios != "auto") ? g_selected_gba_bios.c_str() : "gba_bios.bin";
            }
            else if (k_lower == "gambatte_gb_bootloader" || k_lower == "gambatte_gbc_bootloader" || k_lower == "gambatte_bootloader" || k_lower == "gambatte_use_bios" || k_lower == "gambatte_show_gb_bootloader" || k_lower == "gambatte_show_gbc_bootloader") {
                var->value = g_skip_bios ? "disabled" : "enabled";
            }
            else if (k_lower == "sameboy_bootrom" || k_lower == "sameboy_gb_bootrom" || k_lower == "sameboy_gbc_bootrom") {
                var->value = g_skip_bios ? "disabled" : "enabled";
            }
            else if (k_lower == "gearboy_bios" || k_lower == "gearboy_bootloader") {
                var->value = g_skip_bios ? "disabled" : "enabled";
            }
            else if (k_lower.find("gambatte") != std::string::npos && (k_lower.find("bootloader") != std::string::npos || k_lower.find("bios") != std::string::npos || k_lower.find("boot") != std::string::npos)) {
                var->value = g_skip_bios ? "disabled" : "enabled";
            }
            else if (k_lower.find("sameboy") != std::string::npos && (k_lower.find("bootrom") != std::string::npos || k_lower.find("boot") != std::string::npos || k_lower.find("bios") != std::string::npos)) {
                var->value = g_skip_bios ? "disabled" : "enabled";
            }
            else if (k_lower.find("gearboy") != std::string::npos && (k_lower.find("bios") != std::string::npos || k_lower.find("boot") != std::string::npos)) {
                var->value = g_skip_bios ? "disabled" : "enabled";
            }
            else if (k_lower == "melonds_boot_to_menu" || k_lower == "desmume_boot_to_bios") var->value = g_skip_bios ? "disabled" : "enabled";
            // SNES / Snes9x / Snes9x 2010 / bsnes MSU-1 options
            else if (k_lower == "snes9x_2010_msu1_enhanced_audio" || k_lower == "snes9x_msu1_enhanced_audio" || k_lower == "snes9x_msu1" || k_lower == "bsnes_msu1") var->value = "enabled";
            else if (k_lower == "snes9x_2010_audio_interpolation" || k_lower == "snes9x_audio_interpolation") var->value = "gaussian";

            // Sega Saturn (YabaSanshiro, Beetle Saturn, Kronos, Yabause)
            else if (k_lower == "yabasanshiro_multithread") var->value = "disabled";
            else if (k_lower == "yabasanshiro_frameskip") var->value = "disabled";
            else if (k_lower == "yabasanshiro_force_hle_bios" || k_lower == "yabasanshiro_hle_bios") {
                // If real BIOS is missing or user requested skip BIOS, force HLE BIOS so games always boot
                var->value = (g_skip_bios || !g_has_saturn_real_bios) ? "enabled" : "disabled";
            }
            else if (k_lower == "yabasanshiro_addon_cart" || k_lower == "yabasanshiro_cart" || k_lower == "yabasanshiro_cartridge") var->value = "4M_extended_ram";
            else if (k_lower == "yabasanshiro_video_format") var->value = "XRGB8888";
            else if (k_lower == "yabasanshiro_resolution" || k_lower == "yabasanshiro_resolution_mode") {
                var->value = (g_core_resolution_scale >= 3) ? "4x" : (g_core_resolution_scale == 2 ? "2x" : "original");
            }
            else if (k_lower == "yabasanshiro_rbg_resolution_mode" || k_lower == "yabasanshiro_rbg_resolution") {
                var->value = (g_core_resolution_scale >= 3) ? "720p" : (g_core_resolution_scale == 2 ? "2x" : "original");
            }
            else if (k_lower == "yabasanshiro_polygon_mode" || k_lower == "yabasanshiro_polygon_generation") var->value = "perspective_correction";
            else if (k_lower == "yabasanshiro_system_language" || k_lower == "yabasanshiro_language") {
                var->value = g_saturn_language.c_str();
            }
            else if (k_lower == "yabasanshiro_sh2_dynamic_recompiler" || k_lower == "yabasanshiro_sh2coretype") var->value = "dynarec";
            else if (k_lower == "yabasanshiro_rbg_use_compute_shader") var->value = "disabled";
            else if (k_lower == "yabasanshiro_multitap_port1" || k_lower == "yabasanshiro_multitap_port2") var->value = "disabled";
            else if (k_lower == "yabasanshiro_rotate_screen") var->value = "disabled";
            else if (k_lower == "beetle_saturn_region") {
                if (g_saturn_language == "japanese") var->value = "Japan";
                else if (g_saturn_language == "english") var->value = "North America";
                else var->value = "Europe";
            }
            else if (k_lower == "beetle_saturn_autortc") var->value = "enabled";
            else if (k_lower == "beetle_saturn_cart") var->value = "Auto Detect";
            else if (k_lower == "kronos_video_glcraft") var->value = "auto";
            else if (k_lower == "kronos_addon_cart") var->value = "auto";
            else if (k_lower == "kronos_language") var->value = g_saturn_language.c_str();
            else if (k_lower == "yabause_frameskip") var->value = "disabled";

            // PSX (PCSX ReARMed / Beetle PSX / SwanStation / DuckStation) HW & HLE options
            else if (k_lower == "pcsx_rearmed_display_internal_fps") var->value = "disabled";
            else if (k_lower == "pcsx_rearmed_dithering") var->value = "enabled";
            else if (k_lower == "pcsx_rearmed_gpu") var->value = "gles";
            else if (k_lower == "pcsx_rearmed_neon_enhancement") var->value = (g_core_resolution_scale >= 2) ? "enabled" : "disabled";
            else if (k_lower == "pcsx_rearmed_neon_enhancement_enable_speed_hacks") var->value = "enabled";
            else if (k_lower == "pcsx_rearmed_fastboot") var->value = g_skip_bios ? "enabled" : "disabled";
            else if (k_lower == "pcsx_rearmed_hle" || k_lower == "pcsx_rearmed_hle_bios" || k_lower == "pcsx_rearmed_use_hle_bios" || k_lower == "pcsx_rearmed_use_hle") {
                var->value = g_skip_bios ? "enabled" : "disabled";
            }
            else if (k_lower == "pcsx_rearmed_show_bios_bootlogo" || k_lower == "pcsx_rearmed_bootlogo") {
                var->value = g_skip_bios ? "disabled" : "enabled";
            }
            else if (k_lower == "pcsx_rearmed_show_hle_bootlogo" || k_lower == "pcsx_rearmed_hle_bootlogo") var->value = "disabled";
            else if (k_lower == "pcsx_rearmed_bios") {
                if (!g_selected_psx_bios.empty() && g_selected_psx_bios != "auto") {
                    var->value = g_selected_psx_bios.c_str();
                } else {
                    var->value = "scph5501.bin";
                }
            }
            else if (k_lower == "pcsx_rearmed_show_subtitles") var->value = "disabled";
            else if (k_lower == "beetle_psx_fastboot" || k_lower == "beetle_psx_hw_fastboot" || k_lower == "mednafen_psx_fastboot") var->value = g_skip_bios ? "enabled" : "disabled";
            else if (k_lower == "beetle_psx_skip_bios" || k_lower == "beetle_psx_hw_skip_bios") var->value = g_skip_bios ? "enabled" : "disabled";
            else if (k_lower == "beetle_psx_hle" || k_lower == "beetle_psx_hw_hle" || k_lower == "mednafen_psx_hle") var->value = "disabled";
            else if (k_lower == "swanstation_renderer" || k_lower == "swanstation_gpu.renderer" ||
                     k_lower == "swanstation_gpu_renderer" || k_lower == "duckstation_gpu.renderer" ||
                     k_lower == "duckstation_gpu_renderer") {
                var->value = "OpenGL";
            }
            else if (k_lower == "swanstation_resolution_scale" || k_lower == "swanstation_gpu.resolutionscale" ||
                     k_lower == "duckstation_gpu.resolutionscale" || k_lower == "swanstation_gpu_resolutionscale") {
                static char swan_scale_str[8];
                snprintf(swan_scale_str, sizeof(swan_scale_str), "%d", (g_core_resolution_scale >= 1) ? g_core_resolution_scale : 1);
                var->value = swan_scale_str;
            }
            else if (k_lower == "swanstation_color_depth") var->value = "32bpp";
            else if (k_lower == "swanstation_cpu_execution_mode") var->value = "CachedInterpreter";
            else if (k_lower == "swanstation_aspect_ratio") var->value = "4:3";
            else if (k_lower == "swanstation_cdrom_read_speed" || k_lower == "swanstation_cdromreadspeed") var->value = g_skip_bios ? "8x" : "1x";
            else if (k_lower == "swanstation_cdrom_seek_speed" || k_lower == "swanstation_cdromseekspeed") var->value = g_skip_bios ? "Fast" : "Normal";
            else if (k_lower == "swanstation_bios_selection" || k_lower == "duckstation_bios") {
                if (!g_selected_psx_bios.empty() && g_selected_psx_bios != "auto") {
                    var->value = g_selected_psx_bios.c_str();
                } else {
                    var->value = "Auto";
                }
            }
            else if (k_lower == "swanstation_bios_pathntscu") {
                var->value = (!g_selected_psx_bios.empty() && g_selected_psx_bios != "auto") ? g_selected_psx_bios.c_str() : "scph5501.bin";
            }
            else if (k_lower == "swanstation_bios_pathpal") {
                var->value = (!g_selected_psx_bios.empty() && g_selected_psx_bios != "auto") ? g_selected_psx_bios.c_str() : "scph5502.bin";
            }
            else if (k_lower == "swanstation_bios_pathntscj") {
                var->value = (!g_selected_psx_bios.empty() && g_selected_psx_bios != "auto") ? g_selected_psx_bios.c_str() : "scph5500.bin";
            }
            else if (k_lower == "swanstation_show_osd_messages" || k_lower == "swanstation_display_nametag") var->value = "disabled";
            // Sega Dreamcast (Flycast / Reicast) options
            else if (k_lower == "reicast_threaded_rendering" || k_lower == "flycast_threaded_rendering") {
                var->value = "enabled";
            }
            else if (k_lower == "reicast_synchronous_rendering" || k_lower == "flycast_synchronous_rendering") {
                var->value = "enabled";
            }
            else if (k_lower == "reicast_hle_bios" || k_lower == "flycast_hle_bios") {
                if (!g_has_dreamcast_real_bios && !g_system_dir.empty()) {
                    ensure_dreamcast_bios_mirrored();
                }
                bool has_dc_bios = g_has_dreamcast_real_bios;
                if (!has_dc_bios && !g_system_dir.empty()) {
                    struct stat st1, st2, st3;
                    std::string p1 = g_system_dir + "/dc/dc_boot.bin";
                    std::string p2 = g_system_dir + "/dc_boot.bin";
                    std::string p3 = g_system_dir + "/dc/dc_bios.bin";
                    if ((stat(p1.c_str(), &st1) == 0 && st1.st_size >= 1048576) ||
                        (stat(p2.c_str(), &st2) == 0 && st2.st_size >= 1048576) ||
                        (stat(p3.c_str(), &st3) == 0 && st3.st_size >= 1048576)) {
                        has_dc_bios = true;
                    }
                }
                var->value = (has_dc_bios && g_dreamcast_boot_to_bios) ? "disabled" : "enabled";
            }
            else if (k_lower == "reicast_internal_resolution" || k_lower == "flycast_internal_resolution") {
                if (g_core_resolution_scale >= 4) var->value = "2560x1920";
                else if (g_core_resolution_scale == 3) var->value = "1920x1440";
                else if (g_core_resolution_scale == 2) var->value = "1280x960";
                else var->value = "640x480";
            }
            else if (k_lower == "reicast_alpha_sorting" || k_lower == "flycast_alpha_sorting") {
                var->value = "per-triangle (normal)";
            }
            else if (k_lower == "reicast_boot_to_bios" || k_lower == "flycast_boot_to_bios") {
                // Must be "disabled" when launching a game disc so Flycast plays the 3D Dreamcast swirl intro
                // and then boots the game disc (instead of ejecting the disc into the 4-icon BIOS dashboard).
                var->value = "disabled";
            }
            else if (k_lower == "reicast_gdrom_fast_loading" || k_lower == "flycast_gdrom_fast_loading") {
                var->value = "disabled";
            }
            else if (k_lower == "reicast_enable_dsp" || k_lower == "flycast_enable_dsp") {
                var->value = "enabled";
            }
            else if (k_lower == "reicast_div_matching" || k_lower == "flycast_div_matching") {
                var->value = "auto";
            }
            else if (k_lower == "reicast_framerate" || k_lower == "flycast_framerate") {
                var->value = "normal";
            }
            else if (k_lower == "reicast_sh4clock" || k_lower == "flycast_sh4clock") {
                double target_mhz = 200.0 * (double)g_cpu_overclock_multiplier;
                if (target_mhz < 200.0) target_mhz = 200.0;
                if (target_mhz > 500.0) target_mhz = 500.0;
                static char sh4_buf[16];
                snprintf(sh4_buf, sizeof(sh4_buf), "%d", ((int)lround(target_mhz) / 10) * 10);
                var->value = select_closest_numeric_core_option(k, target_mhz, sh4_buf);
            }
            else if (k_lower == "reicast_auto_skip_frame" || k_lower == "flycast_auto_skip_frame" ||
                     k_lower == "reicast_frame_skipping" || k_lower == "flycast_frame_skipping") {
                var->value = "disabled";
            }
            else if (k_lower == "reicast_region" || k_lower == "flycast_region") {
                if ((g_active_system_tag == "NAOMI2" || g_active_system_tag == "NAOMI" ||
                     g_active_system_tag == "SEGA_NAOMI_2" || g_active_system_tag == "NAOMI_2") &&
                    (g_dreamcast_region.empty() || g_dreamcast_region == "Default")) {
                    var->value = "Japan";
                } else {
                    var->value = g_dreamcast_region.c_str();
                }
            }
            else if (k_lower == "reicast_language" || k_lower == "flycast_language") {
                var->value = g_dreamcast_language.c_str();
            }
            else if (k_lower == "reicast_broadcast" || k_lower == "flycast_broadcast") {
                if (g_dreamcast_region == "Europe") var->value = "PAL";
                else if (g_dreamcast_region == "USA" || g_dreamcast_region == "Japan") var->value = "NTSC";
                else var->value = "Default";
            }
            else if (k_lower == "reicast_cable_type" || k_lower == "flycast_cable_type") {
                var->value = "VGA";
            }
            else if (k_lower == "reicast_per_content_vmus" || k_lower == "flycast_per_content_vmus") {
                var->value = "disabled";
            }
            // Nintendo 64 (Mupen64Plus-Next / Parallel-N64) options
            else if (k_lower == "mupen64plus-next-cpucore" || k_lower == "mupen64plus-cpucore") {
                var->value = "cached_interpreter";
            }
            else if (k_lower == "parallel-n64-cpucore") {
                var->value = "dynamic_recompiler";
            }
            else if (k_lower == "mupen64plus-threadedrenderer" || k_lower == "mupen64plus-next-threadedrenderer") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-rdp-plugin" || k_lower == "mupen64plus-next-rdp-plugin" || k_lower == "mupen64plus-gfxplugin" || k_lower == "mupen64plus-next-gfxplugin") {
                var->value = "gliden64";
            }
            else if (k_lower == "mupen64plus-rsp-plugin" || k_lower == "mupen64plus-next-rsp-plugin" || k_lower == "mupen64plus-rspmode" || k_lower == "mupen64plus-next-rspmode") {
                var->value = "hle";
            }
            else if (k_lower == "mupen64plus-bilinearmode" || k_lower == "mupen64plus-next-bilinearmode") {
                var->value = "standard";
            }
            else if (k_lower == "mupen64plus-enablefbemulation" || k_lower == "mupen64plus-next-enablefbemulation") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-enablecopycolortordram" || k_lower == "mupen64plus-next-enablecopycolortordram") {
                var->value = "Off";
            }
            else if (k_lower == "mupen64plus-enablecopydepthtordram" || k_lower == "mupen64plus-next-enablecopydepthtordram") {
                var->value = "Off";
            }
            else if (k_lower == "mupen64plus-enablecopyfromrdram" || k_lower == "mupen64plus-next-enablecopyfromrdram" ||
                     k_lower == "mupen64plus-enablecopycolorfromrdram" || k_lower == "mupen64plus-next-enablecopycolorfromrdram") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-enableshadersstorage" || k_lower == "mupen64plus-next-enableshadersstorage") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-enablecopyauxtordram" || k_lower == "mupen64plus-next-enablecopyauxtordram") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-enabletexturestorage" || k_lower == "mupen64plus-next-enabletexturestorage" ||
                     k_lower == "mupen64plus-enableenhancedtexturestorage" || k_lower == "mupen64plus-next-enableenhancedtexturestorage") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-enableenhancedhighresstorage" || k_lower == "mupen64plus-next-enableenhancedhighresstorage") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-enablehiresaltcrc" || k_lower == "mupen64plus-next-enablehiresaltcrc") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-fragmentdepthwrite" || k_lower == "mupen64plus-next-fragmentdepthwrite" ||
                     k_lower == "mupen64plus-enablefragmentdepthwrite" || k_lower == "mupen64plus-next-enablefragmentdepthwrite") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-correcttexcoords" || k_lower == "mupen64plus-next-correcttexcoords" ||
                     k_lower == "mupen64plus-correcttexrectcoords" || k_lower == "mupen64plus-next-correcttexrectcoords") {
                var->value = "Off";
            }
            else if (k_lower == "mupen64plus-enablelodemulation" || k_lower == "mupen64plus-next-enablelodemulation") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-enablehwlighting" || k_lower == "mupen64plus-next-enablehwlighting") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-enabletexcoordbounds" || k_lower == "mupen64plus-next-enabletexcoordbounds") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-enableinaccuratetexturecoordinates" || k_lower == "mupen64plus-next-enableinaccuratetexturecoordinates") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-ditheringpattern" || k_lower == "mupen64plus-next-ditheringpattern") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-ditheringquantization" || k_lower == "mupen64plus-next-ditheringquantization") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-enabletexturecache" || k_lower == "mupen64plus-next-enabletexturecache") {
                var->value = "True";
            }
            else if (k_lower == "mupen64plus-enablen64depthcompare" || k_lower == "mupen64plus-next-enablen64depthcompare" ||
                     k_lower == "mupen64plus-enablelegacyblending" || k_lower == "mupen64plus-next-enablelegacyblending" ||
                     k_lower == "mupen64plus-frameduping" || k_lower == "mupen64plus-next-frameduping" ||
                     k_lower == "mupen64plus-forcedisableextramem" || k_lower == "mupen64plus-next-forcedisableextramem" ||
                     k_lower == "mupen64plus-ignoretlbexceptions" || k_lower == "mupen64plus-next-ignoretlbexceptions") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-enablenativerestexrects" || k_lower == "mupen64plus-next-enablenativerestexrects") {
                var->value = "Disabled";
            }
            else if (k_lower == "mupen64plus-gliden64inibehaviour" || k_lower == "mupen64plus-next-gliden64inibehaviour") {
                var->value = "disabled";
            }
            else if (k_lower == "mupen64plus-framerate" || k_lower == "mupen64plus-next-framerate") {
                var->value = "Original";
            }
            else if (k_lower == "mupen64plus-virefresh" || k_lower == "mupen64plus-next-virefresh") {
                var->value = "Auto";
            }
            else if (k_lower == "mupen64plus-aspect" || k_lower == "mupen64plus-next-aspect") {
                var->value = "4:3";
            }
            else if (k_lower == "mupen64plus-169screensize" || k_lower == "mupen64plus-next-169screensize") {
                if (g_core_resolution_scale >= 4) var->value = "2560x1440";
                else if (g_core_resolution_scale == 3) var->value = "1920x1080";
                else if (g_core_resolution_scale == 2) var->value = "1280x720";
                else var->value = "640x360";
            }
            else if (k_lower == "mupen64plus-screensize" || k_lower == "mupen64plus-next-screensize" ||
                     k_lower == "mupen64plus-43screensize" || k_lower == "mupen64plus-next-43screensize" ||
                     k_lower == "parallel-n64-screensize") {
                if (g_core_resolution_scale >= 4) var->value = "2560x1920";
                else if (g_core_resolution_scale == 3) var->value = "1920x1440";
                else if (g_core_resolution_scale == 2) var->value = "1280x960";
                else var->value = "640x480";
            }
            else if (k_lower == "mupen64plus-pak1" || k_lower == "mupen64plus-next-pak1") {
                var->value = "memory";
            }
            else if (k_lower == "mupen64plus-pak2" || k_lower == "mupen64plus-next-pak2" ||
                     k_lower == "mupen64plus-pak3" || k_lower == "mupen64plus-next-pak3" ||
                     k_lower == "mupen64plus-pak4" || k_lower == "mupen64plus-next-pak4") {
                var->value = "none";
            }
            else if (k_lower == "mupen64plus-rdramimageditheringmode" || k_lower == "mupen64plus-next-rdramimageditheringmode") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-backgroundmode" || k_lower == "mupen64plus-next-backgroundmode") {
                var->value = "OnePiece";
            }
            else if (k_lower == "mupen64plus-txfiltermode" || k_lower == "mupen64plus-next-txfiltermode") {
                var->value = "None";
            }
            else if (k_lower == "mupen64plus-txenhancementmode" || k_lower == "mupen64plus-next-txenhancementmode") {
                var->value = "None";
            }
            else if (k_lower == "mupen64plus-txfilterignorebg" || k_lower == "mupen64plus-next-txfilterignorebg") {
                var->value = "True";
            }
            else if (k_lower == "mupen64plus-txhiresenable" || k_lower == "mupen64plus-next-txhiresenable") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-txcachecompression" || k_lower == "mupen64plus-next-txcachecompression") {
                var->value = "True";
            }
            else if (k_lower == "mupen64plus-txhiresfullalphachannel" || k_lower == "mupen64plus-next-txhiresfullalphachannel") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-maxhirestxvramlimit" || k_lower == "mupen64plus-next-maxhirestxvramlimit") {
                var->value = "0";
            }
            else if (k_lower == "mupen64plus-maxtxcachesize" || k_lower == "mupen64plus-next-maxtxcachesize") {
                var->value = "1500";
            }
            else if (k_lower == "mupen64plus-multisampling" || k_lower == "mupen64plus-next-multisampling" ||
                     k_lower == "mupen64plus-fxaa" || k_lower == "mupen64plus-next-fxaa" ||
                     k_lower == "mupen64plus-astick-deadzone" || k_lower == "mupen64plus-next-astick-deadzone") {
                var->value = "0";
            }
            else if (k_lower == "mupen64plus-astick-sensitivity" || k_lower == "mupen64plus-next-astick-sensitivity") {
                var->value = "100";
            }
            else if (k_lower == "mupen64plus-r-cbutton" || k_lower == "mupen64plus-next-r-cbutton") {
                var->value = "C1";
            }
            else if (k_lower == "mupen64plus-l-cbutton" || k_lower == "mupen64plus-next-l-cbutton") {
                var->value = "C2";
            }
            else if (k_lower == "mupen64plus-d-cbutton" || k_lower == "mupen64plus-next-d-cbutton") {
                var->value = "C3";
            }
            else if (k_lower == "mupen64plus-u-cbutton" || k_lower == "mupen64plus-next-u-cbutton") {
                var->value = "C4";
            }
            else if (k_lower == "mupen64plus-alt-map" || k_lower == "mupen64plus-next-alt-map") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-enableoverscan" || k_lower == "mupen64plus-next-enableoverscan") {
                var->value = "Disabled";
            }
            else if (k_lower == "mupen64plus-overscantop" || k_lower == "mupen64plus-next-overscantop" ||
                     k_lower == "mupen64plus-overscanleft" || k_lower == "mupen64plus-next-overscanleft" ||
                     k_lower == "mupen64plus-overscanright" || k_lower == "mupen64plus-next-overscanright" ||
                     k_lower == "mupen64plus-overscanbottom" || k_lower == "mupen64plus-next-overscanbottom") {
                var->value = "0";
            }
            else if (k_lower == "mupen64plus-hybridfilter" || k_lower == "mupen64plus-next-hybridfilter") {
                var->value = "False";
            }
            else if (k_lower == "mupen64plus-enablenativeresfactor" || k_lower == "mupen64plus-next-enablenativeresfactor") {
                if (g_core_resolution_scale >= 4) var->value = "4";
                else if (g_core_resolution_scale == 3) var->value = "3";
                else if (g_core_resolution_scale == 2) var->value = "2";
                else var->value = "1";
            }
            else if (k_lower == "parallel-n64-gfxplugin") {
                var->value = "glide64";
            }
            else if (k_lower == "parallel-n64-rspplugin") {
                var->value = "hle";
            }
            else if (k_lower == "parallel-n64-screensize") {
                var->value = (g_core_resolution_scale >= 2) ? "1280x960" : "640x480";
            }
            else if (k_lower == "parallel-n64-framerate") {
                var->value = "original";
            }
            else if (k_lower == "parallel-n64-virefresh") {
                var->value = "auto";
            }
            else if (k_lower == "parallel-n64-audio-buffer-size") {
                var->value = "2048";
            }
            else if (k_lower == "parallel-n64-pak1") {
                var->value = "memory";
            }
            else if (k_lower == "parallel-n64-pak2") {
                var->value = "none";
            }
            else if (k_lower == "parallel-n64-alt-map") {
                var->value = "disabled";
            }
            else if (k_lower == "parallel-n64-send_allist_to_hle_rsp") {
                var->value = "enabled";
            }
            else if (k_lower == "mupen64plus-countperop" || k_lower == "mupen64plus-next-countperop" || k_lower == "parallel-n64-countperop") {
                var->value = (g_cpu_overclock_multiplier > 1.05f) ? "1" : "0";
            }
            else if (k_lower == "mupen64plus-countperopdenempot" || k_lower == "mupen64plus-next-countperopdenempot") {
                var->value = "0";
            }
            // Sony PlayStation (PCSX ReARMed / SwanStation / Beetle PSX) hardware acceleration options
            else if (k_lower == "pcsx_rearmed_gpu") {
                var->value = "neon";
            }
            else if (k_lower == "pcsx_rearmed_neon_enhancement_enable") {
                var->value = (g_core_resolution_scale >= 2) ? "enabled" : "disabled";
            }
            else if (k_lower == "pcsx_rearmed_neon_enhancement_no_main") {
                var->value = "disabled";
            }
            else if (k_lower == "pcsx_rearmed_dups" || k_lower == "pcsx_rearmed_frameskip") {
                var->value = "disabled";
            }
            else if (k_lower == "swanstation_gpu.renderer" || k_lower == "duckstation_gpu.renderer" || k_lower == "swanstation_renderer") {
                var->value = "OpenGL";
            }
            else if (k_lower == "swanstation_gpu.resolutionscale" || k_lower == "duckstation_gpu.resolutionscale" ||
                     k_lower == "swanstation_resolution_scale" || k_lower == "swanstation_gpu_resolutionscale") {
                static char swan_scale_str[8];
                snprintf(swan_scale_str, sizeof(swan_scale_str), "%d", (g_core_resolution_scale >= 1) ? g_core_resolution_scale : 1);
                var->value = swan_scale_str;
            }
            else if (k_lower == "beetle_psx_hw_renderer") {
                var->value = "hardware";
            }
            // Sony PSP (PPSSPP) options: resolution scaling, language (default Spanish), JIT, 64MB RAM
            else if (k_lower == "ppsspp_internal_resolution") {
                if (g_core_resolution_scale >= 4) {
                    var->value = select_core_option_value(k, {"1920x1088", "4x (1920x1088)", "4x"}, "1920x1088");
                } else if (g_core_resolution_scale == 3) {
                    var->value = select_core_option_value(k, {"1440x816", "3x (1440x816)", "3x"}, "1440x816");
                } else if (g_core_resolution_scale == 2) {
                    var->value = select_core_option_value(k, {"960x544", "2x (960x544)", "2x"}, "960x544");
                } else {
                    var->value = select_core_option_value(k, {"480x272", "1x (480x272)", "1x"}, "480x272");
                }
            }
            else if (k_lower == "ppsspp_language") {
                std::string pl = g_psp_language.empty() ? g_bios_language : g_psp_language;
                std::transform(pl.begin(), pl.end(), pl.begin(), ::tolower);
                if (pl == "english" || pl == "en") {
                    var->value = select_core_option_value(k, {"English", "english"}, "English");
                } else if (pl == "french" || pl == "fr") {
                    var->value = select_core_option_value(k, {"French", "french"}, "French");
                } else if (pl == "german" || pl == "de") {
                    var->value = select_core_option_value(k, {"German", "german"}, "German");
                } else if (pl == "italian" || pl == "it") {
                    var->value = select_core_option_value(k, {"Italian", "italian"}, "Italian");
                } else if (pl == "portuguese" || pl == "pt") {
                    var->value = select_core_option_value(k, {"Portuguese", "portuguese"}, "Portuguese");
                } else if (pl == "dutch" || pl == "nl") {
                    var->value = select_core_option_value(k, {"Dutch", "dutch"}, "Dutch");
                } else if (pl == "russian" || pl == "ru") {
                    var->value = select_core_option_value(k, {"Russian", "russian"}, "Russian");
                } else if (pl == "japanese" || pl == "ja") {
                    var->value = select_core_option_value(k, {"Japanese", "japanese"}, "Japanese");
                } else {
                    var->value = select_core_option_value(k, {"Spanish", "spanish", "Automatic"}, "Spanish");
                }
            }
            else if (k_lower == "ppsspp_button_preference") {
                var->value = select_core_option_value(k, {"Cross", "cross", "O", "Circle"}, "Cross");
            }
            else if (k_lower == "ppsspp_fast_memory" || k_lower == "ppsspp_block_transfer_gpu" ||
                     k_lower == "ppsspp_hardware_transform" || k_lower == "ppsspp_vertex_cache") {
                var->value = select_core_option_value(k, {"enabled", "Enabled", "true"}, "enabled");
            }
            else if (k_lower == "ppsspp_psp_model") {
                var->value = select_core_option_value(k, {"psp_2000_3000", "PSP-2000/3000", "psp_1000"}, "psp_2000_3000");
            }
            else if (k_lower == "ppsspp_cpu_core") {
                var->value = select_core_option_value(k, {"JIT", "jit", "IR JIT", "Dynarec (JIT)"}, "JIT");
            }
            else if (k_lower == "melonds_opengl_resolution") {
                var->value = (g_core_resolution_scale >= 2) ? "2x native (512x384)" : "1x native (256x192)";
            }
            else if (k_lower == "melonds_opengl_renderer") {
                var->value = select_core_option_value(k, {"enabled", "Enabled", "opengl", "OpenGL"}, "enabled");
            }
            else if (k_lower == "melonds_opengl_better_polygons" || k_lower == "melondsds_opengl_better_polygons") {
                var->value = select_core_option_value(k, {"enabled", "Enabled", "true"}, "enabled");
            }
            else if (k_lower == "melonds_threaded_renderer" || k_lower == "melonds_jit_enable" || k_lower == "melondsds_jit_enable") {
                // Disable threaded software renderer & JIT to prevent dangling pthread crashes on core unload/reload
                var->value = select_core_option_value(k, {"disabled", "Disabled", "false"}, "disabled");
            }
            else if (k_lower == "melondsds_render_mode") {
                var->value = select_core_option_value(k, {"opengl", "OpenGL", "hardware", "Hardware"}, "opengl");
            }
            else if (k_lower == "melondsds_resolution_scale" || k_lower == "melondsds_opengl_resolution") {
                static char mds_scale_str[8];
                snprintf(mds_scale_str, sizeof(mds_scale_str), "%d", (g_core_resolution_scale >= 1) ? g_core_resolution_scale : 1);
                var->value = select_core_option_value(k, {mds_scale_str, "2x", "1x"}, mds_scale_str);
            }
            else if (k_lower == "melonds_use_fw_settings" || k_lower == "melondsds_use_firmware_settings") {
                var->value = select_core_option_value(k, {"enabled", "Enabled", "true"}, "enabled");
            }
            else if (k_lower == "melondsds_override_fw_settings") {
                var->value = select_core_option_value(k, {"disabled", "Disabled", "false"}, "disabled");
            }
            else if (k_lower == "melonds_language" || k_lower == "melonds_firmware_language" ||
                     k_lower == "melondsds_language" || k_lower == "melondsds_firmware_language" ||
                     k_lower == "desmume_firmware_language") {
                std::string bl = g_bios_language;
                std::transform(bl.begin(), bl.end(), bl.begin(), ::tolower);
                if (bl == "english" || bl == "en") {
                    var->value = select_core_option_value(k, {"English", "english", "en", "1"}, "English");
                } else if (bl == "french" || bl == "fr") {
                    var->value = select_core_option_value(k, {"French", "french", "fr", "2"}, "French");
                } else if (bl == "german" || bl == "de") {
                    var->value = select_core_option_value(k, {"German", "german", "de", "3"}, "German");
                } else if (bl == "italian" || bl == "it") {
                    var->value = select_core_option_value(k, {"Italian", "italian", "it", "4"}, "Italian");
                } else if (bl == "japanese" || bl == "ja") {
                    var->value = select_core_option_value(k, {"Japanese", "japanese", "ja", "0"}, "Japanese");
                } else {
                    var->value = select_core_option_value(k, {"Spanish", "spanish", "es", "Español", "Castellano", "5"}, "Spanish");
                }
            }
            // Dolphin (GameCube / Wii) language & performance options
            // Note: Dolphin Libretro uses DiscIO::Language enum stringified values:
            // "0"=Japanese, "1"=English, "2"=German, "3"=French, "4"=Spanish, "5"=Italian, "6"=Dutch
            else if (k_lower == "dolphin_language" || k_lower == "dolphin_system_language") {
                std::string bl = g_bios_language;
                std::transform(bl.begin(), bl.end(), bl.begin(), ::tolower);
                if (bl == "english" || bl == "en") {
                    var->value = select_core_option_value(k, {"1", "English", "english"}, "1");
                } else if (bl == "french" || bl == "fr") {
                    var->value = select_core_option_value(k, {"3", "French", "french"}, "3");
                } else if (bl == "german" || bl == "de") {
                    var->value = select_core_option_value(k, {"2", "German", "german"}, "2");
                } else if (bl == "italian" || bl == "it") {
                    var->value = select_core_option_value(k, {"5", "Italian", "italian"}, "5");
                } else if (bl == "japanese" || bl == "ja") {
                    var->value = select_core_option_value(k, {"0", "Japanese", "japanese"}, "0");
                } else {
                    var->value = select_core_option_value(k, {"4", "Spanish", "spanish", "Español"}, "4");
                }
            }
            else if (k_lower == "dolphin_load_custom_textures" || k_lower == "dolphin_hires_textures") {
                if (g_active_system_tag == "GCHD") {
                    var->value = select_core_option_value(k, {"enabled", "Enabled", "On", "on", "true", "True", "1"}, "enabled");
                } else {
                    var->value = select_core_option_value(k, {"disabled", "Disabled", "Off", "off", "false", "False", "0"}, "disabled");
                }
            }
            else if (k_lower == "dolphin_cache_custom_textures" || k_lower == "dolphin_prefetch_custom_textures") {
                var->value = select_core_option_value(k, {"disabled", "Disabled", "Off", "off", "false", "False", "0"}, "disabled");
            }
            else if (k_lower == "dolphin_efb_scale" || k_lower == "dolphin_internal_resolution") {
                int eff_scale = g_core_resolution_scale;
                if (eff_scale <= 1 && g_active_system_tag == "GCHD") {
                    eff_scale = 2; // Default 2x EFB scale (720p/1056p) when launching from GameCube HD if at 1x
                }
                if (eff_scale >= 4) {
                    var->value = select_core_option_value(k, {"x4 (2560 x 2112)", "x4", "4x", "4"}, "x4 (2560 x 2112)");
                } else if (eff_scale == 3) {
                    var->value = select_core_option_value(k, {"x3 (1920 x 1584)", "x3", "3x", "3"}, "x3 (1920 x 1584)");
                } else if (eff_scale == 2) {
                    var->value = select_core_option_value(k, {"x2 (1280 x 1056)", "x2", "2x", "2"}, "x2 (1280 x 1056)");
                } else {
                    var->value = select_core_option_value(k, {"x1 (640 x 528)", "x1", "1x", "1"}, "x1 (640 x 528)");
                }
            }
            else if (k_lower == "dolphin_dump_textures") var->value = "disabled";
            else if (k_lower == "dolphin_dsp_hle") var->value = "enabled";
            else if (k_lower == "dolphin_dsp_jit") var->value = "enabled";
            else if (k_lower == "dolphin_dsp_mode") var->value = "HLE";
            else if (k_lower == "dolphin_cpu_core") var->value = "1";
            else if (k_lower == "dolphin_fastmem") var->value = (g_active_system_tag == "TRIFORCE") ? "disabled" : "enabled";
            else if (k_lower == "dolphin_fast_disc_speed") var->value = "enabled";
            else if (k_lower == "dolphin_pal60") var->value = "enabled";
            else if (k_lower == "dolphin_progressive_scan") var->value = "enabled";
            else if (k_lower == "dolphin_skip_gc_bios") var->value = g_skip_bios ? "enabled" : "disabled";
            else if (k_lower == "dolphin_cheats_enabled") var->value = "enabled";
            else if (k_lower == "dolphin_sensor_bar_position") {
                if (g_wii_sensor_bar == "top" || g_wii_sensor_bar == "arriba") {
                    var->value = select_core_option_value(k, {"Top", "top", "1"}, "Top");
                } else {
                    var->value = select_core_option_value(k, {"Bottom", "bottom", "0"}, "Bottom");
                }
            }
            else if (k_lower == "dolphin_wiimote_mode") {
                if (g_wii_wiimote_mode == "real_wiimote" || g_wii_wiimote_mode == "real") {
                    var->value = select_core_option_value(k, {"Real", "real", "1"}, "Real");
                } else {
                    var->value = select_core_option_value(k, {"Emulated", "emulated", "0"}, "Emulated");
                }
            }
            else if (k_lower == "dolphin_wiimote_continuous_scanning") {
                var->value = (g_wii_wiimote_mode == "real_wiimote" || g_wii_wiimote_mode == "real") ? "enabled" : "disabled";
            }
            else if (k_lower == "melonds_console_mode" || k_lower == "melondsds_console_type") {
                var->value = select_core_option_value(k, {"DS", "ds", "NDS", "nds"}, "DS");
            }
            else if (k_lower == "melonds_touch_mode") {
                var->value = select_core_option_value(k, {"Touch", "touch", "Pointer", "pointer", "Auto", "auto"}, "Touch");
            }
            else if (k_lower == "melondsds_touch_mode") {
                var->value = select_core_option_value(k, {"pointer", "Pointer", "touch", "Touch", "auto", "Auto"}, "pointer");
            }
            else if (k_lower == "desmume_pointer_type") {
                var->value = select_core_option_value(k, {"touch", "Touch", "pointer"}, "touch");
            }
            else if (k_lower == "melonds_screen_layout") {
                var->value = select_core_option_value(k, {"Top/Bottom", "top-bottom", "Top-Bottom"}, "Top/Bottom");
            }
            else if (k_lower == "melondsds_screen_layout1" || k_lower == "melondsds_screen_layout") {
                var->value = select_core_option_value(k, {"top-bottom", "Top/Bottom", "top/bottom"}, "top-bottom");
            }
            else if (k_lower == "desmume_screens_layout") {
                var->value = select_core_option_value(k, {"top/bottom", "Top/Bottom", "top-bottom"}, "top/bottom");
            }
            else if (k_lower == "melonds_screen_gap" || k_lower == "melondsds_screen_gap" || k_lower == "desmume_screens_gap") {
                var->value = "0";
            }
            else if (k_lower == "desmume_internal_resolution") {
                var->value = (g_core_resolution_scale >= 2) ? "512x384" : "256x192";
            }
            else if (k_lower == "melonds_boot_directly" || k_lower == "melonds_directboot" || k_lower == "melondsds_boot_mode" || k_lower == "desmume_boot_into_bios") {
                if (k_lower == "melondsds_boot_mode") {
                    var->value = select_core_option_value(k, g_skip_bios ? std::initializer_list<const char*>{"Direct", "direct"} : std::initializer_list<const char*>{"Native", "native", "BIOS", "bios"}, g_skip_bios ? "Direct" : "Native");
                } else if (k_lower == "desmume_boot_into_bios") {
                    var->value = g_skip_bios ? "disabled" : "enabled";
                } else {
                    var->value = g_skip_bios ? "enabled" : "disabled";
                }
            }
            else if (k_lower == "citra_layout_option" || k_lower == "azahar_layout_option") {
                var->value = select_core_option_value(k, {"Default Top-Bottom Screen", "Top-Bottom", "top-bottom"}, "Default Top-Bottom Screen");
            }
            else if (k_lower == "citra_touch_touchscreen" || k_lower == "citra_mouse_touchscreen" ||
                     k_lower == "azahar_touch_touchscreen" || k_lower == "azahar_mouse_touchscreen" ||
                     k_lower == "citra_use_cpu_jit" || k_lower == "citra_use_hw_shaders" ||
                     k_lower == "citra_use_shader_jit" || k_lower == "citra_use_virtual_sd" ||
                     k_lower == "citra_use_hw_shader_cache" ||
                     k_lower == "azahar_use_cpu_jit" || k_lower == "azahar_use_hw_shaders" ||
                     k_lower == "azahar_use_shader_jit" || k_lower == "azahar_use_virtual_sd" ||
                     k_lower == "azahar_use_hw_shader_cache") {
                var->value = "enabled";
            }
            else if (k_lower == "citra_is_new_3ds" || k_lower == "azahar_is_new_3ds") {
                // Only enable New 3DS mode (804 MHz) for New 3DS titles; standard Old 3DS games (like Super Mario 3D Land)
                // run at 268 MHz and otherwise burn 3x host CPU cycles in idle VBlank spin-loops!
                std::string rom_lower = g_current_rom_path;
                std::transform(rom_lower.begin(), rom_lower.end(), rom_lower.begin(), ::tolower);
                bool is_n3ds_exclusive = rom_lower.find("xenoblade") != std::string::npos ||
                                         rom_lower.find("isaac") != std::string::npos ||
                                         rom_lower.find("minecraft") != std::string::npos ||
                                         rom_lower.find("fire emblem warriors") != std::string::npos ||
                                         rom_lower.find("hyrule warriors") != std::string::npos ||
                                         rom_lower.find("monster hunter 4") != std::string::npos ||
                                         rom_lower.find("monster hunter generations") != std::string::npos ||
                                         rom_lower.find("monster hunter xx") != std::string::npos ||
                                         rom_lower.find("super smash bros") != std::string::npos;
                var->value = is_n3ds_exclusive ? "enabled" : "disabled";
            }
            else if (k_lower == "citra_cpu_scale" || k_lower == "azahar_cpu_scale") {
                // Citra Android sweet spot: 75% ARM11 clock eliminates busy-wait VBlank spin overhead on mobile CPUs
                // while maintaining full 60 FPS internal game speed; honors user CPU overclock setting dynamically.
                if (g_cpu_overclock_multiplier > 1.05f) {
                    double target_pct = (double)g_cpu_overclock_multiplier * 100.0;
                    static char citra_pct_buf[16];
                    snprintf(citra_pct_buf, sizeof(citra_pct_buf), "%d%%", (((int)lround(target_pct)) / 10) * 10);
                    var->value = select_closest_numeric_core_option(k, target_pct, citra_pct_buf);
                } else if (g_cpu_overclock_multiplier < 0.95f) {
                    int pct = ((int)(g_cpu_overclock_multiplier * 100.0f) / 10) * 10;
                    if (pct < 25) pct = 25;
                    static char citra_low_buf[16];
                    snprintf(citra_low_buf, sizeof(citra_low_buf), "%d%%", pct);
                    var->value = select_core_option_value(k, {citra_low_buf, "75%", "70%", "60%"}, "75%");
                } else {
                    var->value = select_core_option_value(k, {"75%", "70%", "80%", "100%"}, "75%");
                }
            }
            else if (k_lower == "citra_texture_filter" || k_lower == "azahar_texture_filter") {
                var->value = "none";
            }
            else if (k_lower == "citra_texture_sampling" || k_lower == "azahar_texture_sampling") {
                var->value = select_core_option_value(k, {"GameControlled", "NearestNeighbor"}, "GameControlled");
            }
            else if (k_lower == "citra_use_acc_mul" || k_lower == "azahar_use_acc_mul" ||
                     k_lower == "citra_use_acc_geo_shaders" || k_lower == "azahar_use_acc_geo_shaders" ||
                     k_lower == "citra_render_touchscreen" || k_lower == "azahar_render_touchscreen" ||
                     k_lower == "citra_custom_textures" || k_lower == "azahar_custom_textures" ||
                     k_lower == "citra_dump_textures" || k_lower == "azahar_dump_textures" ||
                     k_lower == "citra_use_gdbstub" || k_lower == "azahar_use_gdbstub") {
                var->value = "disabled";
            }
            else if (k_lower == "citra_region_value" || k_lower == "azahar_region_value" || k_lower == "panda3ds_system_region") {
                // Prevent Citra's GetSystemLanguage() -> UpdatePreferredRegionCode() (which only runs when region_value == -1 / "Auto")
                // from overwriting our configured Spanish/European system language back to English (1)!
                std::string lang = g_n3ds_language.empty() ? g_bios_language : g_n3ds_language;
                std::transform(lang.begin(), lang.end(), lang.begin(), ::tolower);
                std::string rom_lower = g_current_rom_path;
                std::transform(rom_lower.begin(), rom_lower.end(), rom_lower.begin(), ::tolower);
                if (lang == "ja" || lang == "japanese") {
                    var->value = select_core_option_value(k, {"Japan", "JPN", "japan"}, "Japan");
                } else if (rom_lower.find("(usa)") != std::string::npos || rom_lower.find("(u)") != std::string::npos) {
                    var->value = select_core_option_value(k, {"USA", "usa", "Europe"}, "USA");
                } else {
                    var->value = select_core_option_value(k, {"Europe", "EUR", "europe"}, "Europe");
                }
            }
            else if (k_lower == "citra_analog_function" || k_lower == "azahar_analog_function") {
                var->value = select_core_option_value(k, {"C-Stick", "C-Stick and Touchscreen Pointer"}, "C-Stick");
            }
            else if (k_lower == "citra_deadzone" || k_lower == "azahar_deadzone") {
                var->value = "10";
            }
            else if (k_lower == "citra_use_libretro_save_path" || k_lower == "azahar_use_libretro_save_path") {
                var->value = "LibRetro Default";
            }
            else if (k_lower == "citra_resolution_factor" || k_lower == "azahar_resolution_factor" ||
                     k_lower == "panda3ds_resolution_scale") {
                if (g_core_resolution_scale >= 4) {
                    var->value = select_core_option_value(k, {"4x", "4x (1600x960)", "4"}, "4x");
                } else if (g_core_resolution_scale == 3) {
                    var->value = select_core_option_value(k, {"3x", "3x (1200x720)", "3"}, "3x");
                } else if (g_core_resolution_scale == 2) {
                    var->value = select_core_option_value(k, {"2x", "2x (800x480)", "2"}, "2x");
                } else {
                    var->value = select_core_option_value(k, {"1x (Native)", "1x", "1"}, "1x (Native)");
                }
            }
            else if (k_lower == "panda3ds_dsp_emulation") {
                var->value = select_core_option_value(k, {"HLE", "hle", "LLE", "Null"}, "HLE");
            }
            else if (k_lower == "panda3ds_use_shader_jit" || k_lower == "panda3ds_accelerate_shaders" ||
                     k_lower == "panda3ds_use_fastmem" || k_lower == "panda3ds_use_audio" ||
                     k_lower == "panda3ds_enable_aac" || k_lower == "panda3ds_use_virtual_sd") {
                var->value = select_core_option_value(k, {"enabled", "Enabled", "true"}, "enabled");
            }
            else if (k_lower == "panda3ds_accurate_shader_mul" || k_lower == "panda3ds_ubershader_lighting") {
                var->value = select_core_option_value(k, {"disabled", "Disabled", "false"}, "disabled");
            }
            else if (k_lower == "citra_language" || k_lower == "azahar_language" || k_lower == "panda3ds_system_language") {
                std::string lang = g_n3ds_language.empty() ? g_bios_language : g_n3ds_language;
                std::transform(lang.begin(), lang.end(), lang.begin(), ::tolower);
                if (k_lower == "panda3ds_system_language") {
                    if (lang == "en" || lang == "english") var->value = select_core_option_value(k, {"en", "English", "english"}, "en");
                    else if (lang == "fr" || lang == "french") var->value = select_core_option_value(k, {"fr", "French", "french"}, "fr");
                    else if (lang == "de" || lang == "german" || lang == "deutsch") var->value = select_core_option_value(k, {"de", "German", "german"}, "de");
                    else if (lang == "it" || lang == "italian") var->value = select_core_option_value(k, {"it", "Italian", "italian"}, "it");
                    else if (lang == "ja" || lang == "japanese") var->value = select_core_option_value(k, {"ja", "Japanese", "japanese"}, "ja");
                    else if (lang == "pt" || lang == "portuguese") var->value = select_core_option_value(k, {"pt", "Portuguese", "portuguese"}, "pt");
                    else if (lang == "nl" || lang == "dutch") var->value = select_core_option_value(k, {"nl", "Dutch", "dutch"}, "nl");
                    else if (lang == "ru" || lang == "russian") var->value = select_core_option_value(k, {"ru", "Russian", "russian"}, "ru");
                    else var->value = select_core_option_value(k, {"es", "Spanish", "spanish"}, "es");
                } else {
                    if (lang == "en" || lang == "english") var->value = select_core_option_value(k, {"English", "english", "en"}, "English");
                    else if (lang == "fr" || lang == "french") var->value = select_core_option_value(k, {"French", "french", "fr"}, "French");
                    else if (lang == "de" || lang == "german" || lang == "deutsch") var->value = select_core_option_value(k, {"German", "german", "de"}, "German");
                    else if (lang == "it" || lang == "italian") var->value = select_core_option_value(k, {"Italian", "italian", "it"}, "Italian");
                    else if (lang == "ja" || lang == "japanese") var->value = select_core_option_value(k, {"Japanese", "japanese", "ja"}, "Japanese");
                    else if (lang == "pt" || lang == "portuguese") var->value = select_core_option_value(k, {"Portuguese", "portuguese", "pt"}, "Portuguese");
                    else if (lang == "nl" || lang == "dutch") var->value = select_core_option_value(k, {"Dutch", "dutch", "nl"}, "Dutch");
                    else if (lang == "ru" || lang == "russian") var->value = select_core_option_value(k, {"Russian", "russian", "ru"}, "Russian");
                    else var->value = select_core_option_value(k, {"Spanish", "spanish", "es"}, "Spanish");
                }
            }
            else if (k_lower == "opera_high_resolution") {
                var->value = (g_core_resolution_scale >= 2) ? "enabled" : "disabled";
            }
            else if (k_lower == "neocd_loadskip" || k_lower == "neocd_skip_cd_loading") {
                var->value = select_core_option_value(
                    k,
                    g_skip_bios ? std::initializer_list<const char*>{"On", "on", "enabled", "Enabled", "true", "True"}
                                : std::initializer_list<const char*>{"Off", "off", "disabled", "Disabled", "false", "False"},
                    g_skip_bios ? "On" : "Off"
                );
            }
            else if (k_lower == "neocd_cdspeedhack") {
                var->value = select_core_option_value(k, {"On", "on", "enabled", "Enabled", "true", "True"}, "On");
            }
            else if (k_lower == "neocd_per_content_saves") {
                var->value = select_core_option_value(k, {"On", "on", "enabled", "Enabled", "true", "True"}, "On");
            }
            else if (k_lower == "neocd_cpu_overclock") {
                var->value = select_closest_numeric_core_option(k, 100.0 * (double)g_cpu_overclock_multiplier,
                    (g_cpu_overclock_multiplier >= 1.9f) ? "200%" :
                    (g_cpu_overclock_multiplier >= 1.4f) ? "150%" :
                    (g_cpu_overclock_multiplier >= 1.15f) ? "125%" : "100%");
            }
            // CPU Overclock core options across NES, SNES, Mega Drive, 32X, PCE, SGX, Lynx, Arcade, PSX, GameCube/Wii, PSP
            else if (k_lower == "fceumm_overclocking") {
                if (g_cpu_overclock_multiplier >= 2.45f) {
                    var->value = select_core_option_value(k, {"2x-VBlank", "2x-Postrender"}, "2x-VBlank");
                } else if (g_cpu_overclock_multiplier > 1.05f) {
                    var->value = select_core_option_value(k, {"2x-Postrender", "2x-VBlank"}, "2x-Postrender");
                } else {
                    var->value = select_core_option_value(k, {"disabled", "Disabled"}, "disabled");
                }
            }
            else if (k_lower == "nestopia_overclock") {
                var->value = (g_cpu_overclock_multiplier > 1.05f)
                    ? select_core_option_value(k, {"2x", "enabled", "Enabled"}, "2x")
                    : select_core_option_value(k, {"1x", "disabled", "Disabled"}, "1x");
            }
            else if (k_lower == "mesen_overclock") {
                if (g_cpu_overclock_multiplier >= 2.95f) var->value = select_core_option_value(k, {"Very High", "High", "Medium"}, "Very High");
                else if (g_cpu_overclock_multiplier >= 1.95f) var->value = select_core_option_value(k, {"High", "Medium", "Low"}, "High");
                else if (g_cpu_overclock_multiplier >= 1.45f) var->value = select_core_option_value(k, {"Medium", "Low"}, "Medium");
                else if (g_cpu_overclock_multiplier > 1.05f) var->value = select_core_option_value(k, {"Low", "Medium"}, "Low");
                else var->value = select_core_option_value(k, {"None", "Disabled", "disabled"}, "None");
            }
            else if (k_lower == "snes9x_overclock_cycles" || k_lower == "snes9x_2010_overclock_cycles") {
                if (g_cpu_overclock_multiplier >= 2.65f) var->value = select_core_option_value(k, {"max", "Max"}, "max");
                else if (g_cpu_overclock_multiplier >= 1.65f) var->value = select_core_option_value(k, {"compatible", "Compatible"}, "compatible");
                else if (g_cpu_overclock_multiplier > 1.05f) var->value = select_core_option_value(k, {"light", "Light"}, "light");
                else var->value = select_core_option_value(k, {"disabled", "Disabled"}, "disabled");
            }
            else if (k_lower == "snes9x_2010_overclock") {
                if (g_cpu_overclock_multiplier >= 3.5f) var->value = select_core_option_value(k, {"40 MHz"}, "40 MHz");
                else if (g_cpu_overclock_multiplier >= 2.5f) var->value = select_core_option_value(k, {"30 MHz"}, "30 MHz");
                else if (g_cpu_overclock_multiplier >= 1.75f) var->value = select_core_option_value(k, {"20 MHz"}, "20 MHz");
                else if (g_cpu_overclock_multiplier >= 1.35f) var->value = select_core_option_value(k, {"15 MHz"}, "15 MHz");
                else if (g_cpu_overclock_multiplier > 1.05f) var->value = select_core_option_value(k, {"12 MHz", "11 MHz"}, "12 MHz");
                else var->value = select_core_option_value(k, {"10 MHz (Default)", "10 MHz"}, "10 MHz (Default)");
            }
            else if (k_lower == "snes9x_overclock_superfx") {
                double target_pct = 100.0 * (double)g_cpu_overclock_multiplier;
                static char sfx_buf[16];
                snprintf(sfx_buf, sizeof(sfx_buf), "%d%%", (((int)lround(target_pct)) / 50) * 50);
                var->value = select_closest_numeric_core_option(k, target_pct, (g_cpu_overclock_multiplier <= 1.05f) ? "100%" : sfx_buf);
            }
            else if (k_lower == "genesis_plus_gx_overclock") {
                double target_pct = 100.0 * (double)g_cpu_overclock_multiplier;
                if (target_pct < 100.0) target_pct = 100.0;
                if (target_pct > 500.0) target_pct = 500.0;
                static char gpgx_buf[16];
                snprintf(gpgx_buf, sizeof(gpgx_buf), "%d", (((int)lround(target_pct)) / 25) * 25);
                var->value = select_closest_numeric_core_option(k, target_pct, gpgx_buf);
            }
            else if (k_lower == "picodrive_overclk68k") {
                if (g_cpu_overclock_multiplier <= 1.05f) {
                    var->value = select_core_option_value(k, {"disabled", "Disabled", "100%", "100"}, "disabled");
                } else {
                    double target_pct = 100.0 * (double)g_cpu_overclock_multiplier;
                    static char pico_buf[16];
                    snprintf(pico_buf, sizeof(pico_buf), "%d%%", (((int)lround(target_pct)) / 25) * 25);
                    var->value = select_closest_numeric_core_option(k, target_pct, pico_buf);
                }
            }
            else if (k_lower == "pce_fast_ocmultiplier" || k_lower == "pce_fast.ocmultiplier" ||
                     k_lower == "sgx_ocmultiplier" || k_lower == "handy_overclock") {
                int mult_int = (int)lroundf(g_cpu_overclock_multiplier);
                if (mult_int < 1) mult_int = 1;
                if (mult_int > 4) mult_int = 4;
                static char oc_int_buf[16];
                snprintf(oc_int_buf, sizeof(oc_int_buf), "%d", mult_int);
                var->value = select_closest_numeric_core_option(k, (double)mult_int, oc_int_buf);
            }
            else if (k_lower == "fbneo-cpu-speed-adjust") {
                double target_pct = 100.0 * (double)g_cpu_overclock_multiplier;
                if (target_pct < 100.0) target_pct = 100.0;
                if (target_pct > 400.0) target_pct = 400.0;
                static char fbneo_buf[16];
                snprintf(fbneo_buf, sizeof(fbneo_buf), "%d%%", (int)lround(target_pct));
                var->value = select_closest_numeric_core_option(k, target_pct, fbneo_buf);
            }
            else if (k_lower == "swanstation_cpu_overclock") {
                double target_pct = 100.0 * (double)g_cpu_overclock_multiplier;
                if (target_pct < 100.0) target_pct = 100.0;
                if (target_pct > 400.0) target_pct = 400.0;
                static char swan_oc_buf[16];
                snprintf(swan_oc_buf, sizeof(swan_oc_buf), "%d", (((int)lround(target_pct)) / 5) * 5);
                var->value = select_closest_numeric_core_option(k, target_pct, swan_oc_buf);
            }
            else if (k_lower == "pcsx_rearmed_psxclock") {
                if (g_cpu_overclock_multiplier <= 1.05f) {
                    var->value = select_closest_numeric_core_option(k, 57.0, "57");
                } else {
                    double target_clk = 57.0 * (double)g_cpu_overclock_multiplier;
                    if (target_clk > 100.0) target_clk = 100.0;
                    static char pcsx_buf[16];
                    snprintf(pcsx_buf, sizeof(pcsx_buf), "%d", (int)lround(target_clk));
                    var->value = select_closest_numeric_core_option(k, target_clk, pcsx_buf);
                }
            }
            else if (k_lower == "beetle_psx_cpu_overclock" || k_lower == "beetle_psx_hw_cpu_overclock") {
                if (g_cpu_overclock_multiplier <= 1.05f) {
                    var->value = select_core_option_value(k, {"1x(native)", "100%"}, "1x(native)");
                } else {
                    var->value = select_closest_numeric_core_option(k, 100.0 * (double)g_cpu_overclock_multiplier, "200%");
                }
            }
            else if (k_lower == "dolphin_cpu_clock_rate") {
                if (core_option_uses_percentage_scale(k)) {
                    double target_pct = 100.0 * (double)g_cpu_overclock_multiplier;
                    static char dol_pct_buf[16];
                    snprintf(dol_pct_buf, sizeof(dol_pct_buf), "%d%%", (((int)lround(target_pct)) / 25) * 25);
                    var->value = select_closest_numeric_core_option(k, target_pct, (g_cpu_overclock_multiplier <= 1.05f) ? "100%" : dol_pct_buf);
                } else {
                    static char dol_flt_buf[16];
                    snprintf(dol_flt_buf, sizeof(dol_flt_buf), "%.1f", (double)g_cpu_overclock_multiplier);
                    var->value = select_closest_numeric_core_option(k, (double)g_cpu_overclock_multiplier, (g_cpu_overclock_multiplier <= 1.05f) ? "1.0" : dol_flt_buf);
                }
            }
            else if (k_lower == "ppsspp_locked_cpu_speed") {
                if (g_cpu_overclock_multiplier <= 1.05f) {
                    var->value = select_core_option_value(k, {"disabled", "Disabled"}, "disabled");
                } else {
                    double target_mhz = 333.0 * (double)g_cpu_overclock_multiplier;
                    if (target_mhz > 999.0) target_mhz = 999.0;
                    static char psp_clk_buf[16];
                    snprintf(psp_clk_buf, sizeof(psp_clk_buf), "%dMHz", (int)lround(target_mhz));
                    var->value = select_closest_numeric_core_option(k, target_mhz, psp_clk_buf);
                }
            }
            else {
                var->value = nullptr;
                // Check captured core default options before giving up
                std::lock_guard<std::mutex> lock(g_core_default_vars_mutex);
                auto it = g_core_default_vars.find(k);
                if (it != g_core_default_vars.end()) {
                    var->value = it->second.c_str();
                } else {
                    auto it_lower = g_core_default_vars.find(k_lower);
                    if (it_lower != g_core_default_vars.end()) {
                        var->value = it_lower->second.c_str();
                    }
                }
            }

            // Log detailed info on RETRO_ENVIRONMENT_GET_VARIABLE queries
            bool is_bios_or_boot_related = (k_lower.find("bios") != std::string::npos ||
                                            k_lower.find("boot") != std::string::npos ||
                                            k_lower.find("skip") != std::string::npos ||
                                            k_lower.find("path") != std::string::npos ||
                                            k_lower.find("region") != std::string::npos ||
                                            k_lower.find("mode") != std::string::npos ||
                                            k_lower.find("system") != std::string::npos);

            if (var->value != nullptr) {
                if (k_lower.rfind("mupen64plus", 0) == 0 || k_lower.rfind("parallel", 0) == 0) {
                    char n64_log[256];
                    snprintf(n64_log, sizeof(n64_log), "N64_VAR: '%s' -> '%s'", k.c_str(), var->value);
                    LOGI("[N64_VAR] %s", n64_log);
                    add_telemetry_log("N64_VAR", n64_log);
                } else if (is_bios_or_boot_related) {
                    LOGI("[GET_VAR_BIOS] Key: '%s' => Value: '%s' (skip_bios=%s, psx_bios='%s', gba_bios='%s')",
                         k.c_str(), var->value, g_skip_bios ? "true" : "false", g_selected_psx_bios.c_str(), g_selected_gba_bios.c_str());

                    char telemetry_msg[512];
                    snprintf(telemetry_msg, sizeof(telemetry_msg),
                             "VAR_BIOS: '%s' -> '%s' [skip_bios=%s, psx_bios='%s', gba_bios='%s']",
                             k.c_str(), var->value, g_skip_bios ? "true" : "false", g_selected_psx_bios.c_str(), g_selected_gba_bios.c_str());
                    add_telemetry_log("GET_VAR_BIOS", telemetry_msg);
                } else {
                    LOGI("[GET_VAR] Key: '%s' => Value: '%s'", k.c_str(), var->value);
                }
            } else {
                if (k_lower.rfind("mupen64plus", 0) == 0 || k_lower.rfind("parallel", 0) == 0) {
                    char n64_log[256];
                    snprintf(n64_log, sizeof(n64_log), "N64_VAR_UNHANDLED: '%s' -> NULL", k.c_str());
                    LOGW("[N64_VAR_UNHANDLED] %s", n64_log);
                    add_telemetry_log("N64_VAR_WARN", n64_log);
                } else if (is_bios_or_boot_related) {
                    LOGW("[GET_VAR_BIOS_UNHANDLED] Key: '%s' => NULL (skip_bios=%s, psx_bios='%s', gba_bios='%s')",
                         k.c_str(), g_skip_bios ? "true" : "false", g_selected_psx_bios.c_str(), g_selected_gba_bios.c_str());

                    char telemetry_msg[512];
                    snprintf(telemetry_msg, sizeof(telemetry_msg),
                             "VAR_BIOS_UNHANDLED: '%s' -> NULL [skip_bios=%s, psx_bios='%s', gba_bios='%s']",
                             k.c_str(), g_skip_bios ? "true" : "false", g_selected_psx_bios.c_str(), g_selected_gba_bios.c_str());
                    add_telemetry_log("GET_VAR_BIOS_WARN", telemetry_msg);
                } else {
                    LOGI("[GET_VAR] Key: '%s' => NULL (unhandled)", k.c_str());
                }
            }

            return var->value != nullptr;
        }
        case RETRO_ENVIRONMENT_GET_LOG_INTERFACE: {
            if (data) {
                struct retro_log_callback *cb = (struct retro_log_callback*)data;
                cb->log = cb_log;
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_GET_AUDIO_VIDEO_ENABLE:
        case (35 | 0x80000): {
            if (data) {
                *(int*)data = 1 | 2; // video & audio enabled
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_GET_VARIABLE_UPDATE: {
            if (data) {
                *(bool*)data = g_variables_dirty.exchange(false, std::memory_order_relaxed);
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_SET_SYSTEM_AV_INFO: {
            if (data) {
                const struct retro_system_av_info *av = (const struct retro_system_av_info*)data;
                char log_buf[256];
                snprintf(log_buf, sizeof(log_buf), "RETRO_ENVIRONMENT_SET_SYSTEM_AV_INFO: base_width=%u, base_height=%u, max_width=%u, max_height=%u, fps=%.2f, sample_rate=%.2f",
                         av->geometry.base_width, av->geometry.base_height, av->geometry.max_width, av->geometry.max_height, av->timing.fps, av->timing.sample_rate);
                LOGI("%s", log_buf);
                add_telemetry_log("ENV", log_buf);

                if (av->geometry.base_width > 0 && av->geometry.base_height > 0) {
                    g_current_width = av->geometry.base_width;
                    g_current_height = av->geometry.base_height;
                }
                if (av->geometry.aspect_ratio > 0.05f) {
                    g_core_aspect_ratio.store(av->geometry.aspect_ratio, std::memory_order_relaxed);
                }
                if (av->timing.fps >= 15.0 && av->timing.fps <= 60.05) {
                    g_target_fps = av->timing.fps;
                } else if (av->timing.fps > 60.05) {
                    g_target_fps = 60.0;
                }
                if (av->timing.sample_rate > 8000.0 && av->timing.sample_rate < 96000.0) {
                    g_audio_sample_rate = (int)av->timing.sample_rate;
                }
                if (g_hw_render_enabled && eglGetCurrentContext() == g_egl_context && g_egl_context != EGL_NO_CONTEXT && g_hw_fbo == 0) {
                    unsigned target_w = av->geometry.base_width > 0 ? av->geometry.base_width : 640;
                    unsigned target_h = av->geometry.base_height > 0 ? av->geometry.base_height : 480;
                    setup_hw_framebuffer(target_w, target_h);
                }
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_SET_GEOMETRY: {
            if (data) {
                const struct retro_game_geometry *geom = (const struct retro_game_geometry*)data;
                char log_buf[256];
                snprintf(log_buf, sizeof(log_buf), "RETRO_ENVIRONMENT_SET_GEOMETRY: base_width=%u, base_height=%u, max_width=%u, max_height=%u, aspect=%.4f",
                         geom->base_width, geom->base_height, geom->max_width, geom->max_height, geom->aspect_ratio);
                LOGI("%s", log_buf);
                add_telemetry_log("ENV", log_buf);

                // Do not shrink g_current_width / g_hw_fbo mid-frame when HW render is active;
                // cb_video_refresh receives the true rendered resolution of the FBO.
                if (!g_hw_render_enabled && geom->base_width > 0 && geom->base_height > 0) {
                    g_current_width = geom->base_width;
                    g_current_height = geom->base_height;
                }
                if (geom->aspect_ratio > 0.05f) {
                    g_core_aspect_ratio.store(geom->aspect_ratio, std::memory_order_relaxed);
                }
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_GET_CORE_OPTIONS_VERSION: {
            if (data) {
                *(unsigned*)data = 1;
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_SET_ROTATION: {
            if (data) {
                unsigned rot = (*(const unsigned*)data) % 4;
                g_core_rotation.store(rot, std::memory_order_relaxed);
                char rot_buf[64];
                snprintf(rot_buf, sizeof(rot_buf), "SET_ROTATION: %u (%u deg CCW)", rot, rot * 90);
                LOGI("[ENV] %s", rot_buf);
                add_telemetry_log("ENV", rot_buf);
            }
            return true;
        }
        case RETRO_ENVIRONMENT_SET_MESSAGE:
        case RETRO_ENVIRONMENT_SET_MESSAGE_EXT:
        case RETRO_ENVIRONMENT_SET_PERFORMANCE_LEVEL:
        case RETRO_ENVIRONMENT_SET_INPUT_DESCRIPTORS:
        case RETRO_ENVIRONMENT_SET_CONTROLLER_INFO: {
            return true;
        }
        case RETRO_ENVIRONMENT_SET_SUBSYSTEM_INFO: {
            if (data) {
                const struct retro_subsystem_info *sub = (const struct retro_subsystem_info*)data;
                for (unsigned i = 0; i < 64 && sub[i].ident != nullptr; i++) {
                    if (strcmp(sub[i].ident, "neocdz") == 0) {
                        g_fbneo_neocdz_subsystem_id = (int)sub[i].id;
                        LOGI("[SUBSYSTEM] Captured FBNeo 'neocdz' subsystem ID = %d (%s)", g_fbneo_neocdz_subsystem_id, sub[i].desc ? sub[i].desc : "");
                    }
                }
            }
            return true;
        }
        case RETRO_ENVIRONMENT_SET_AUDIO_BUFFER_STATUS_CALLBACK: {
            // Return false because the frontend does not invoke the audio buffer status callback per frame;
            // returning true causes Flycast to see 0% audio buffer occupancy and skip/rush frames.
            return false;
        }
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_DISPLAY:
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_UPDATE_DISPLAY_CALLBACK:
        case RETRO_ENVIRONMENT_SET_DISK_CONTROL_INTERFACE:
        case RETRO_ENVIRONMENT_SET_DISK_CONTROL_EXT_INTERFACE:
        case RETRO_ENVIRONMENT_SET_SERIALIZATION_QUIRKS:
        case RETRO_ENVIRONMENT_SET_SUPPORT_ACHIEVEMENTS:
        case RETRO_ENVIRONMENT_SET_MINIMUM_AUDIO_LATENCY:
        case RETRO_ENVIRONMENT_SET_SUPPORT_NO_GAME: {
            return true;
        }
        case RETRO_ENVIRONMENT_SET_MEMORY_MAPS: {
            if (data) {
                ra_on_core_memory_maps((const struct retro_memory_map*)data);
            }
            return true;
        }
        case RETRO_ENVIRONMENT_SET_VARIABLES: {
            if (data) {
                const struct retro_variable *vars = (const struct retro_variable*)data;
                std::lock_guard<std::mutex> lock(g_core_default_vars_mutex);
                while (vars && vars->key) {
                    std::string key = vars->key;
                    std::string val_str = vars->value ? vars->value : "";
                    size_t semi = val_str.find(';');
                    std::string options_part = val_str;
                    if (semi != std::string::npos) {
                        size_t start = val_str.find_first_not_of(" \t", semi + 1);
                        options_part = (start != std::string::npos) ? val_str.substr(start) : "";
                    }
                    std::vector<std::string> parsed_vals;
                    size_t pos = 0;
                    while (pos < options_part.size()) {
                        size_t pipe = options_part.find('|', pos);
                        std::string item = (pipe != std::string::npos)
                            ? options_part.substr(pos, pipe - pos)
                            : options_part.substr(pos);
                        size_t end = item.find_last_not_of(" \t\r\n");
                        if (end != std::string::npos) {
                            item = item.substr(0, end + 1);
                        }
                        if (!item.empty()) {
                            parsed_vals.push_back(item);
                        }
                        if (pipe == std::string::npos) break;
                        pos = pipe + 1;
                    }
                    if (!parsed_vals.empty()) {
                        g_core_default_vars[key] = parsed_vals[0];
                        g_core_option_values[key] = parsed_vals;
                    }
                    vars++;
                }
            }
            return true;
        }
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS: {
            if (data) {
                const struct retro_core_option_definition_compat *defs = (const struct retro_core_option_definition_compat*)data;
                std::lock_guard<std::mutex> lock(g_core_default_vars_mutex);
                while (defs && defs->key) {
                    if (defs->default_value) {
                        g_core_default_vars[defs->key] = defs->default_value;
                    }
                    std::vector<std::string> vals;
                    for (int i = 0; i < 128 && defs->values[i].value != nullptr; ++i) {
                        vals.emplace_back(defs->values[i].value);
                    }
                    if (!vals.empty()) {
                        g_core_option_values[defs->key] = std::move(vals);
                    }
                    defs++;
                }
            }
            return true;
        }
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_INTL: {
            if (data) {
                const struct retro_core_options_intl_compat *intl = (const struct retro_core_options_intl_compat*)data;
                if (intl && intl->us) {
                    const struct retro_core_option_definition_compat *defs = intl->us;
                    std::lock_guard<std::mutex> lock(g_core_default_vars_mutex);
                    while (defs && defs->key) {
                        if (defs->default_value) {
                            g_core_default_vars[defs->key] = defs->default_value;
                        }
                        std::vector<std::string> vals;
                        for (int i = 0; i < 128 && defs->values[i].value != nullptr; ++i) {
                            vals.emplace_back(defs->values[i].value);
                        }
                        if (!vals.empty()) {
                            g_core_option_values[defs->key] = std::move(vals);
                        }
                        defs++;
                    }
                }
            }
            return true;
        }
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_V2: {
            if (data) {
                const struct retro_core_options_v2_compat *v2 = (const struct retro_core_options_v2_compat*)data;
                if (v2 && v2->definitions) {
                    const struct retro_core_option_v2_definition_compat *defs = v2->definitions;
                    std::lock_guard<std::mutex> lock(g_core_default_vars_mutex);
                    while (defs && defs->key) {
                        if (defs->default_value) {
                            g_core_default_vars[defs->key] = defs->default_value;
                        }
                        std::vector<std::string> vals;
                        for (int i = 0; i < 128 && defs->values[i].value != nullptr; ++i) {
                            vals.emplace_back(defs->values[i].value);
                        }
                        if (!vals.empty()) {
                            g_core_option_values[defs->key] = std::move(vals);
                        }
                        defs++;
                    }
                }
            }
            return true;
        }
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_V2_INTL: {
            if (data) {
                const struct retro_core_options_v2_intl_compat *v2_intl = (const struct retro_core_options_v2_intl_compat*)data;
                if (v2_intl && v2_intl->us && v2_intl->us->definitions) {
                    const struct retro_core_option_v2_definition_compat *defs = v2_intl->us->definitions;
                    std::lock_guard<std::mutex> lock(g_core_default_vars_mutex);
                    while (defs && defs->key) {
                        if (defs->default_value) {
                            g_core_default_vars[defs->key] = defs->default_value;
                        }
                        std::vector<std::string> vals;
                        for (int i = 0; i < 128 && defs->values[i].value != nullptr; ++i) {
                            vals.emplace_back(defs->values[i].value);
                        }
                        if (!vals.empty()) {
                            g_core_option_values[defs->key] = std::move(vals);
                        }
                        defs++;
                    }
                }
            }
            return true;
        }
        default:
            return false;
    }
}

static void cb_video_refresh(const void *data, unsigned width, unsigned height, size_t pitch) {
    if (width == 0 || height == 0) return;
    if (g_in_bios_fastboot_preroll) {
        g_current_width = width;
        g_current_height = height;
        return;
    }

    bool is_hw_frame = (data == RETRO_HW_FRAME_BUFFER_VALID || data == (const void*)-1 || (g_hw_render_enabled && data == nullptr));

    // Telemetry OSD capture (resolution & HW mode; FPS & frame time are updated once per nativeRunFrame)
    g_osd_fb_width.store(width, std::memory_order_relaxed);
    g_osd_fb_height.store(height, std::memory_order_relaxed);
    g_osd_is_hw_render.store(is_hw_frame || g_hw_render_enabled, std::memory_order_relaxed);

    if (!g_first_video_frame_logged) {
        g_first_video_frame_logged = true;
        const char* fmt_str = "Desconocido";
        if (g_pixel_format == RETRO_PIXEL_FORMAT_0RGB1555) fmt_str = "0RGB1555";
        else if (g_pixel_format == RETRO_PIXEL_FORMAT_XRGB8888) fmt_str = "XRGB8888";
        else if (g_pixel_format == RETRO_PIXEL_FORMAT_RGB565) fmt_str = "RGB565";

        char log_buf[256];
        snprintf(log_buf, sizeof(log_buf), "[VIDEO_CB] Primer frame recibido: ancho=%u, alto=%u, HW=%s, pitch=%zu, formato=%d (%s)",
                 width, height, is_hw_frame ? "SI" : "NO",
                 pitch, (int)g_pixel_format, fmt_str);
        LOGI("%s", log_buf);
        add_telemetry_log("VIDEO_CB", log_buf);
    }

    // 3D Hardware Accelerated Pipeline (when core reports valid HW FBO)
    if (is_hw_frame) {
        if (width > 0 && height > 0) {
            g_current_width = width;
            g_current_height = height;
            if (g_hw_fbo == 0) {
                setup_hw_framebuffer(width, height);
            }
        } else {
            g_current_width = (g_hw_fbo_width > 0) ? g_hw_fbo_width : 640;
            g_current_height = (g_hw_fbo_height > 0) ? g_hw_fbo_height : 480;
        }
        g_new_frame_available = true;

        int src_w = (width > 0) ? (int)width : (int)g_current_width;
        int src_h = (height > 0) ? (int)height : (int)g_current_height;
        if (g_hw_fbo_width > 0 && src_w > (int)g_hw_fbo_width) src_w = (int)g_hw_fbo_width;
        if (g_hw_fbo_height > 0 && src_h > (int)g_hw_fbo_height) src_h = (int)g_hw_fbo_height;

        bool can_present_to_window = !g_stopping_emulation.load(std::memory_order_acquire) &&
                                     g_surface_valid.load(std::memory_order_acquire) &&
                                     g_egl_display != EGL_NO_DISPLAY &&
                                     g_egl_surface != EGL_NO_SURFACE &&
                                     g_egl_surface != g_pbuffer_surface;

        if (can_present_to_window) {
            g_last_phase.store("BEFORE_VIDEO_REFRESH_BLIT", std::memory_order_relaxed);
            if (g_hw_fbo != 0 && g_native_window != nullptr) {
                int win_w = ANativeWindow_getWidth(g_native_window);
                int win_h = ANativeWindow_getHeight(g_native_window);
                if (win_w <= 0) win_w = src_w;
                if (win_h <= 0) win_h = src_h;

                GLint prev_read_fbo = 0, prev_draw_fbo = 0;
                GLint prev_viewport[4] = {0, 0, (GLint)g_hw_fbo_width, (GLint)g_hw_fbo_height};
                GLboolean prev_color_mask[4] = {GL_TRUE, GL_TRUE, GL_TRUE, GL_TRUE};
                GLfloat prev_clear_color[4] = {0.0f, 0.0f, 0.0f, 1.0f};
                glGetIntegerv(GL_READ_FRAMEBUFFER_BINDING, &prev_read_fbo);
                glGetIntegerv(GL_DRAW_FRAMEBUFFER_BINDING, &prev_draw_fbo);
                glGetIntegerv(GL_VIEWPORT, prev_viewport);
                glGetBooleanv(GL_COLOR_WRITEMASK, prev_color_mask);
                glGetFloatv(GL_COLOR_CLEAR_VALUE, prev_clear_color);

                GLboolean scissor_enabled = glIsEnabled(GL_SCISSOR_TEST);
                if (scissor_enabled) glDisable(GL_SCISSOR_TEST);

                GLboolean depth_enabled = glIsEnabled(GL_DEPTH_TEST);
                if (depth_enabled) glDisable(GL_DEPTH_TEST);

                GLboolean stencil_enabled = glIsEnabled(GL_STENCIL_TEST);
                if (stencil_enabled) glDisable(GL_STENCIL_TEST);

                GLboolean blend_enabled = glIsEnabled(GL_BLEND);
                if (blend_enabled) glDisable(GL_BLEND);

                GLboolean dither_enabled = glIsEnabled(GL_DITHER);
                if (dither_enabled) glDisable(GL_DITHER);

                GLboolean cull_enabled = glIsEnabled(GL_CULL_FACE);
                if (cull_enabled) glDisable(GL_CULL_FACE);

                GLboolean rast_discard_enabled = glIsEnabled(GL_RASTERIZER_DISCARD);
                if (rast_discard_enabled) glDisable(GL_RASTERIZER_DISCARD);

                glColorMask(GL_TRUE, GL_TRUE, GL_TRUE, GL_TRUE);
                glBindFramebuffer(GL_READ_FRAMEBUFFER, g_hw_fbo);
                glReadBuffer(GL_COLOR_ATTACHMENT0);
                glBindFramebuffer(GL_DRAW_FRAMEBUFFER, 0);
                glViewport(0, 0, win_w, win_h);

                while (glGetError() != GL_NO_ERROR) {}

                if (g_hw_render_cb.bottom_left_origin) {
                    glBlitFramebuffer(0, 0, src_w, src_h,
                                      0, 0, win_w, win_h,
                                      GL_COLOR_BUFFER_BIT, GL_LINEAR);
                } else {
                    glBlitFramebuffer(0, src_h, src_w, 0,
                                      0, 0, win_w, win_h,
                                      GL_COLOR_BUFFER_BIT, GL_LINEAR);
                }

                GLenum blit_err = glGetError();
                if (blit_err != GL_NO_ERROR) {
                    // Fallback to GL_NEAREST if GPU driver rejects GL_LINEAR during blit to native window
                    if (g_hw_render_cb.bottom_left_origin) {
                        glBlitFramebuffer(0, 0, src_w, src_h,
                                          0, 0, win_w, win_h,
                                          GL_COLOR_BUFFER_BIT, GL_NEAREST);
                    } else {
                        glBlitFramebuffer(0, src_h, src_w, 0,
                                          0, 0, win_w, win_h,
                                          GL_COLOR_BUFFER_BIT, GL_NEAREST);
                    }
                    while (glGetError() != GL_NO_ERROR) {}
                }

                // Force Alpha = 1.0 (0xFF) on FBO 0 so PSX cores (SwanStation / Beetle PSX HW) that
                // store the PS1 0RGB1555 mask bit (0) in the alpha channel are never composited as transparent/black.
                glColorMask(GL_FALSE, GL_FALSE, GL_FALSE, GL_TRUE);
                glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
                glClear(GL_COLOR_BUFFER_BIT);

                glColorMask(prev_color_mask[0], prev_color_mask[1], prev_color_mask[2], prev_color_mask[3]);
                glClearColor(prev_clear_color[0], prev_clear_color[1], prev_clear_color[2], prev_clear_color[3]);

                if (rast_discard_enabled) glEnable(GL_RASTERIZER_DISCARD);
                if (cull_enabled) glEnable(GL_CULL_FACE);
                if (dither_enabled) glEnable(GL_DITHER);
                if (blend_enabled) glEnable(GL_BLEND);
                if (stencil_enabled) glEnable(GL_STENCIL_TEST);
                if (depth_enabled) glEnable(GL_DEPTH_TEST);
                if (scissor_enabled) glEnable(GL_SCISSOR_TEST);

                if (!g_stopping_emulation.load(std::memory_order_acquire) && g_surface_valid.load(std::memory_order_acquire)) {
                    g_last_phase.store("BEFORE_EGL_SWAP", std::memory_order_relaxed);
                    eglSwapBuffers(g_egl_display, g_egl_surface);
                    g_last_phase.store("AFTER_EGL_SWAP", std::memory_order_relaxed);
                }

                // Restore core framebuffer and viewport state so cache_context cores (SwanStation, etc.) stay in sync
                GLuint restore_read = (prev_read_fbo != 0) ? (GLuint)prev_read_fbo : g_hw_fbo;
                GLuint restore_draw = (prev_draw_fbo != 0) ? (GLuint)prev_draw_fbo : g_hw_fbo;
                glBindFramebuffer(GL_READ_FRAMEBUFFER, restore_read);
                glBindFramebuffer(GL_DRAW_FRAMEBUFFER, restore_draw);
                glViewport(prev_viewport[0], prev_viewport[1], prev_viewport[2], prev_viewport[3]);
            } else if (!g_stopping_emulation.load(std::memory_order_acquire) && g_surface_valid.load(std::memory_order_acquire)) {
                g_last_phase.store("BEFORE_EGL_SWAP", std::memory_order_relaxed);
                eglSwapBuffers(g_egl_display, g_egl_surface);
                g_last_phase.store("AFTER_EGL_SWAP", std::memory_order_relaxed);
            }
        }

        // On-demand capture from g_hw_fbo into g_video_frame when explicitly requested OR when no native window surface is attached (e.g. NDS/3DS dual-screen software canvas)
        bool has_bound_window_surface = (g_egl_surface != EGL_NO_SURFACE && g_egl_surface != g_pbuffer_surface);
        bool explicit_capture = g_request_hw_capture.exchange(false);
        if (!g_stopping_emulation.load(std::memory_order_acquire) && g_hw_fbo != 0 && src_w > 0 && src_h > 0 && (explicit_capture || !has_bound_window_surface)) {
            size_t w = (size_t)src_w;
            size_t h = (size_t)src_h;
            size_t total_pixels = w * h;
            size_t total_bytes = total_pixels * sizeof(uint32_t);

            GLint prev_read_fbo = 0, prev_draw_fbo = 0;
            GLint prev_pack_pbo = 0, prev_pack_row_len = 0, prev_pack_align = 4;
            glGetIntegerv(GL_READ_FRAMEBUFFER_BINDING, &prev_read_fbo);
            glGetIntegerv(GL_DRAW_FRAMEBUFFER_BINDING, &prev_draw_fbo);
            glGetIntegerv(GL_PIXEL_PACK_BUFFER_BINDING, &prev_pack_pbo);
            glGetIntegerv(GL_PACK_ROW_LENGTH, &prev_pack_row_len);
            glGetIntegerv(GL_PACK_ALIGNMENT, &prev_pack_align);

            if (prev_pack_row_len != 0) glPixelStorei(GL_PACK_ROW_LENGTH, 0);
            glPixelStorei(GL_PACK_ALIGNMENT, 4);

            glBindFramebuffer(GL_READ_FRAMEBUFFER, g_hw_fbo);
            glReadBuffer(GL_COLOR_ATTACHMENT0);
            glBindBuffer(GL_PIXEL_PACK_BUFFER, 0);

            static std::vector<uint32_t> s_hw_readback_buf;
            if (s_hw_readback_buf.size() < total_pixels) {
                s_hw_readback_buf.resize(total_pixels);
            }
            glReadPixels(0, 0, (GLsizei)w, (GLsizei)h, GL_RGBA, GL_UNSIGNED_BYTE, s_hw_readback_buf.data());
            const uint32_t* mapped_pixels = s_hw_readback_buf.data();
            bool used_async_pbo = false;

            // Validate that we did not read an uninitialized all-zero frame
            bool has_nonzero = false;
            if (mapped_pixels != nullptr) {
                for (size_t i = 0; i < total_pixels; i += 32) {
                    if ((mapped_pixels[i] & 0x00FFFFFFU) != 0) {
                        has_nonzero = true;
                        break;
                    }
                }
            }

            if (mapped_pixels != nullptr && (has_nonzero || g_video_frame.empty())) {
                std::lock_guard<std::mutex> vlock(g_video_mutex);
                if (g_video_frame.size() != total_pixels) {
                    g_video_frame.resize(total_pixels);
                }
                g_current_width = (unsigned)w;
                g_current_height = (unsigned)h;

                for (size_t y = 0; y < h; y++) {
                    size_t src_y = g_hw_render_cb.bottom_left_origin ? (h - 1 - y) : y;
                    const uint32_t* src_row = mapped_pixels + (src_y * w);
                    uint32_t* dst_row = &g_video_frame[y * w];
                    size_t x = 0;
                    // Copy 2 pixels (64 bits) at a time with forced opaque alpha mask
                    for (; x + 1 < w; x += 2) {
                        uint64_t pair;
                        memcpy(&pair, src_row + x, sizeof(uint64_t));
                        pair |= 0xFF000000FF000000ULL;
                        memcpy(dst_row + x, &pair, sizeof(uint64_t));
                    }
                    for (; x < w; x++) {
                        dst_row[x] = src_row[x] | 0xFF000000U;
                    }
                }
                g_new_frame_available = true;
            }

            if (used_async_pbo) {
                glUnmapBuffer(GL_PIXEL_PACK_BUFFER);
            }
            glBindBuffer(GL_PIXEL_PACK_BUFFER, (GLuint)prev_pack_pbo);
            if (prev_pack_row_len != 0) glPixelStorei(GL_PACK_ROW_LENGTH, prev_pack_row_len);
            glPixelStorei(GL_PACK_ALIGNMENT, prev_pack_align);

            GLuint restore_read = (prev_read_fbo != 0) ? (GLuint)prev_read_fbo : g_hw_fbo;
            GLuint restore_draw = (prev_draw_fbo != 0) ? (GLuint)prev_draw_fbo : g_hw_fbo;
            glBindFramebuffer(GL_READ_FRAMEBUFFER, restore_read);
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, restore_draw);
        }

        // Grow FBO after blitting only if the core reported a larger internal resolution than currently allocated
        if (width > 0 && height > 0 && (width > g_hw_fbo_width || height > g_hw_fbo_height)) {
            setup_hw_framebuffer(std::max(width, g_hw_fbo_width), std::max(height, g_hw_fbo_height));
        }

        return;
    }

    std::lock_guard<std::mutex> lock(g_video_mutex);
    size_t total_pixels = width * height;
    if (g_video_frame.size() < total_pixels) {
        g_video_frame.resize(total_pixels);
        g_raw_frame_luminance.resize(total_pixels);
        g_is_color_pixel.resize(total_pixels);
    }
    g_current_width = width;
    g_current_height = height;

    if (!data) {
        LOGW("[VIDEO_CB] WARNING: Video buffer data is NULL and HW render is not active");
        return;
    }

    const uint32_t* pal = PALETTES[g_current_palette_id % 6];

    if (g_pixel_format == RETRO_PIXEL_FORMAT_XRGB8888) {
        size_t actual_pitch = pitch ? pitch : (width * sizeof(uint32_t));
        const uint8_t *src_bytes = (const uint8_t*)data;
        for (unsigned y = 0; y < height; y++) {
            const uint32_t *src_row = (const uint32_t*)(src_bytes + (y * actual_pitch));
            size_t row_idx = y * width;
            for (unsigned x = 0; x < width; x++) {
                uint32_t pixel = src_row[x];
                uint32_t r = (pixel >> 16) & 0xFF;
                uint32_t g = (pixel >> 8) & 0xFF;
                uint32_t b = pixel & 0xFF;

                if (!g_is_color_game) {
                    uint32_t lum = (r * 299 + g * 587 + b * 114) / 1000;
                    uint8_t shade = 3 - ((lum * 4) / 256);
                    if (shade > 3) shade = 3;
                    g_raw_frame_luminance[row_idx + x] = shade;
                    g_is_color_pixel[row_idx + x] = false;
                    g_video_frame[row_idx + x] = pal[shade];
                } else {
                    g_is_color_pixel[row_idx + x] = true;
                    g_video_frame[row_idx + x] = make_rgba(r, g, b);
                }
            }
        }
    } else if (g_pixel_format == RETRO_PIXEL_FORMAT_RGB565) {
        size_t actual_pitch = pitch ? pitch : (width * sizeof(uint16_t));
        const uint8_t *src_bytes = (const uint8_t*)data;
        for (unsigned y = 0; y < height; y++) {
            const uint16_t *src_row = (const uint16_t*)(src_bytes + (y * actual_pitch));
            size_t row_idx = y * width;
            for (unsigned x = 0; x < width; x++) {
                uint16_t p = src_row[x];
                uint32_t r = ((p >> 11) & 0x1F) * 255 / 31;
                uint32_t g = ((p >> 5) & 0x3F) * 255 / 63;
                uint32_t b = (p & 0x1F) * 255 / 31;

                if (!g_is_color_game) {
                    uint32_t lum = (r * 299 + g * 587 + b * 114) / 1000;
                    uint8_t shade = 3 - ((lum * 4) / 256);
                    if (shade > 3) shade = 3;
                    g_raw_frame_luminance[row_idx + x] = shade;
                    g_is_color_pixel[row_idx + x] = false;
                    g_video_frame[row_idx + x] = pal[shade];
                } else {
                    g_is_color_pixel[row_idx + x] = true;
                    g_video_frame[row_idx + x] = make_rgba(r, g, b);
                }
            }
        }
    } else if (g_pixel_format == RETRO_PIXEL_FORMAT_0RGB1555) {
        size_t actual_pitch = pitch ? pitch : (width * sizeof(uint16_t));
        const uint8_t *src_bytes = (const uint8_t*)data;
        for (unsigned y = 0; y < height; y++) {
            const uint16_t *src_row = (const uint16_t*)(src_bytes + (y * actual_pitch));
            size_t row_idx = y * width;
            for (unsigned x = 0; x < width; x++) {
                uint16_t p = src_row[x];
                uint32_t r = ((p >> 10) & 0x1F) * 255 / 31;
                uint32_t g = ((p >> 5) & 0x1F) * 255 / 31;
                uint32_t b = (p & 0x1F) * 255 / 31;

                if (!g_is_color_game) {
                    uint32_t lum = (r * 299 + g * 587 + b * 114) / 1000;
                    uint8_t shade = 3 - ((lum * 4) / 256);
                    if (shade > 3) shade = 3;
                    g_raw_frame_luminance[row_idx + x] = shade;
                    g_is_color_pixel[row_idx + x] = false;
                    g_video_frame[row_idx + x] = pal[shade];
                } else {
                    g_is_color_pixel[row_idx + x] = true;
                    g_video_frame[row_idx + x] = make_rgba(r, g, b);
                }
            }
        }
    }

    // Suppress any residual SNK Neo Geo MVS hardware self-test (POST) green/zero garbage or grey crosshatch frames
    // during early boot so the transition into the NEO-GEO logo or game title is 100% clean black.
    if (g_is_neogeo_mvs_session && !g_neogeo_bios_intro_skipped &&
        g_total_frames_executed.load(std::memory_order_relaxed) < 65ULL && total_pixels > 1024) {
        size_t step = total_pixels / 64;
        if (step == 0) step = 1;
        int green_post_count = 0;
        int uniform_grey_count = 0;
        int sampled = 0;
        for (size_t idx = (total_pixels / 8); idx < (total_pixels * 7) / 8 && sampled < 64; idx += step) {
            uint32_t px = g_video_frame[idx];
            int r = (int)(px & 0xFF);
            int g = (int)((px >> 8) & 0xFF);
            int b = (int)((px >> 16) & 0xFF);
            // Bright green MVS VRAM/RAM zero-test or dark green MVS crosshatch grid
            if ((g >= 110 && r < 70 && b < 70 && g > r + 45 && g > b + 45) ||
                (g >= 32 && g <= 115 && r < 20 && b < 20 && g > r + 20)) {
                green_post_count++;
            }
            // Initial MVS grey flash (uniform mid-grey ~170..210, not the bright white >=235 Neo Geo splash)
            if (r >= 135 && r <= 215 && std::abs(r - g) <= 8 && std::abs(g - b) <= 8) {
                uniform_grey_count++;
            }
            sampled++;
        }
        if (green_post_count >= 10 || uniform_grey_count >= 48) {
            std::fill(g_video_frame.begin(), g_video_frame.begin() + total_pixels, 0xFF000000U);
        }
    }

    g_new_frame_available = true;

    // If a core requested SET_HW_RENDER (so SurfaceView is mounted and active) but delivers
    // software frames into `data` (e.g. SwanStation software fallback or BIOS/FMV frames),
    // upload `g_video_frame` to `g_hw_color_tex`, blit to FBO 0, and swap `g_egl_surface`!
    if (g_hw_render_enabled && g_egl_display != EGL_NO_DISPLAY && g_egl_context != EGL_NO_CONTEXT &&
        g_egl_surface != EGL_NO_SURFACE && g_egl_surface != g_pbuffer_surface && g_native_window != nullptr) {
        if (eglGetCurrentContext() != g_egl_context || eglGetCurrentSurface(EGL_DRAW) != g_egl_surface) {
            eglMakeCurrent(g_egl_display, g_egl_surface, g_egl_surface, g_egl_context);
        }
        if (g_hw_fbo == 0 || g_hw_fbo_width < width || g_hw_fbo_height < height) {
            setup_hw_framebuffer(std::max(width, g_hw_fbo_width), std::max(height, g_hw_fbo_height));
        }
        if (g_hw_fbo != 0 && g_hw_color_tex != 0) {
            int win_w = ANativeWindow_getWidth(g_native_window);
            int win_h = ANativeWindow_getHeight(g_native_window);
            if (win_w <= 0) win_w = (int)width;
            if (win_h <= 0) win_h = (int)height;

            GLboolean scissor_enabled = glIsEnabled(GL_SCISSOR_TEST);
            if (scissor_enabled) glDisable(GL_SCISSOR_TEST);
            GLboolean depth_enabled = glIsEnabled(GL_DEPTH_TEST);
            if (depth_enabled) glDisable(GL_DEPTH_TEST);
            GLboolean blend_enabled = glIsEnabled(GL_BLEND);
            if (blend_enabled) glDisable(GL_BLEND);

            glBindTexture(GL_TEXTURE_2D, g_hw_color_tex);
            glPixelStorei(GL_UNPACK_ALIGNMENT, 4);
            glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, (GLsizei)width, (GLsizei)height, GL_RGBA, GL_UNSIGNED_BYTE, g_video_frame.data());
            glBindTexture(GL_TEXTURE_2D, 0);

            glColorMask(GL_TRUE, GL_TRUE, GL_TRUE, GL_TRUE);
            glBindFramebuffer(GL_READ_FRAMEBUFFER, g_hw_fbo);
            glReadBuffer(GL_COLOR_ATTACHMENT0);
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, 0);
            glViewport(0, 0, win_w, win_h);

            while (glGetError() != GL_NO_ERROR) {}
            // g_video_frame rows are top-down (row 0 = top), so flip Y when blitting to window FBO 0
            glBlitFramebuffer(0, (int)height, (int)width, 0,
                              0, 0, win_w, win_h,
                              GL_COLOR_BUFFER_BIT, GL_LINEAR);
            if (glGetError() != GL_NO_ERROR) {
                glBlitFramebuffer(0, (int)height, (int)width, 0,
                                  0, 0, win_w, win_h,
                                  GL_COLOR_BUFFER_BIT, GL_NEAREST);
                while (glGetError() != GL_NO_ERROR) {}
            }

            glColorMask(GL_FALSE, GL_FALSE, GL_FALSE, GL_TRUE);
            glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
            glClear(GL_COLOR_BUFFER_BIT);
            glColorMask(GL_TRUE, GL_TRUE, GL_TRUE, GL_TRUE);

            if (blend_enabled) glEnable(GL_BLEND);
            if (depth_enabled) glEnable(GL_DEPTH_TEST);
            if (scissor_enabled) glEnable(GL_SCISSOR_TEST);

            eglSwapBuffers(g_egl_display, g_egl_surface);
            glBindFramebuffer(GL_FRAMEBUFFER, g_hw_fbo);
        }
    }
}

static void cb_audio_sample(int16_t left, int16_t right) {
    if (g_in_bios_fastboot_preroll) return;
    if (!g_first_audio_batch_logged) {
        g_first_audio_batch_logged = true;
        char log_buf[256];
        snprintf(log_buf, sizeof(log_buf), "[AUDIO_CB] Audio recibido (single): sample_rate=%d",
                 g_audio_sample_rate);
        LOGI("%s", log_buf);
        add_telemetry_log("AUDIO_CB", log_buf);
    }

    std::lock_guard<std::mutex> lock(g_audio_mutex);
    if (g_audio_buffer.size() + 2 <= MAX_AUDIO_BUFFER) {
        g_audio_buffer.push_back(left);
        g_audio_buffer.push_back(right);
    }
}

static size_t cb_audio_sample_batch(const int16_t *data, size_t frames) {
    if (!data || frames == 0) return 0;
    if (g_in_bios_fastboot_preroll) return frames;

    if (!g_first_audio_batch_logged) {
        g_first_audio_batch_logged = true;
        char log_buf[256];
        snprintf(log_buf, sizeof(log_buf), "[AUDIO_CB] Audio recibido (batch): frames=%zu, sample_rate=%d",
                 frames, g_audio_sample_rate);
        LOGI("%s", log_buf);
        add_telemetry_log("AUDIO_CB", log_buf);
    }

    std::lock_guard<std::mutex> lock(g_audio_mutex);
    size_t samples = frames * 2;
    if (g_audio_buffer.size() + samples <= MAX_AUDIO_BUFFER) {
        g_audio_buffer.insert(g_audio_buffer.end(), data, data + samples);
    }
    return frames;
}

static void cb_input_poll(void) {}

#ifndef RETRO_DEVICE_ID_POINTER_X
#define RETRO_DEVICE_ID_POINTER_X 0
#define RETRO_DEVICE_ID_POINTER_Y 1
#define RETRO_DEVICE_ID_POINTER_PRESSED 2
#endif
#ifndef RETRO_DEVICE_ID_POINTER_COUNT
#define RETRO_DEVICE_ID_POINTER_COUNT 3
#endif

static int16_t g_pointer_x = 0;
static int16_t g_pointer_y = 0;
static bool g_pointer_pressed = false;
static std::atomic<int> g_pointer_hold_frames{0};

static int16_t cb_input_state(unsigned port, unsigned device, unsigned index, unsigned id) {
    unsigned base_device = device & RETRO_DEVICE_MASK;

    if (base_device == RETRO_DEVICE_POINTER) {
        bool active = g_pointer_pressed || (g_pointer_hold_frames.load(std::memory_order_relaxed) > 0);
        if (id == RETRO_DEVICE_ID_POINTER_COUNT) {
            return active ? 1 : 0;
        }
        if (index > 0) return 0;
        if (id == RETRO_DEVICE_ID_POINTER_X) return g_pointer_x;
        if (id == RETRO_DEVICE_ID_POINTER_Y) return g_pointer_y;
        if (id == RETRO_DEVICE_ID_POINTER_PRESSED) return active ? 1 : 0;
        return 0;
    }

    if (port != 0) return 0;

    if (base_device == RETRO_DEVICE_JOYPAD) {
        if (id == RETRO_DEVICE_ID_JOYPAD_MASK) {
            return (int16_t)(g_joypad_mask & 0xFFFF);
        }
        if (id < 16) {
            return (g_joypad_mask & (1U << id)) ? 1 : 0;
        }
        return 0;
    }
    if (base_device == RETRO_DEVICE_ANALOG) {
        if (index == RETRO_DEVICE_INDEX_ANALOG_LEFT) {
            if (id == RETRO_DEVICE_ID_ANALOG_X) return g_analog_left_x;
            if (id == RETRO_DEVICE_ID_ANALOG_Y) return g_analog_left_y;
        } else if (index == RETRO_DEVICE_INDEX_ANALOG_RIGHT) {
            if (id == RETRO_DEVICE_ID_ANALOG_X) return g_analog_right_x;
            if (id == RETRO_DEVICE_ID_ANALOG_Y) return g_analog_right_y;
        } else if (index == RETRO_DEVICE_INDEX_ANALOG_BUTTON) {
            if (id < 16) {
                return (g_joypad_mask & (1U << id)) ? 32767 : 0;
            }
        }
        if (id == RETRO_DEVICE_ID_JOYPAD_L2 || id == RETRO_DEVICE_ID_JOYPAD_R2 ||
            id == RETRO_DEVICE_ID_JOYPAD_L || id == RETRO_DEVICE_ID_JOYPAD_R) {
            return (g_joypad_mask & (1U << id)) ? 32767 : 0;
        }
    }
    return 0;
}

// -------------------------------------------------------------
// Core Management Helpers (Must be called under g_core_mutex or safely)
// -------------------------------------------------------------
static bool is_dolphin_core_active() {
    std::string ln = g_core_name;
    std::transform(ln.begin(), ln.end(), ln.begin(), ::tolower);
    std::string lp = g_core_path;
    std::transform(lp.begin(), lp.end(), lp.begin(), ::tolower);
    return ln.find("dolphin") != std::string::npos || lp.find("dolphin") != std::string::npos;
}

static bool g_dolphin_loaded_needs_run = false;

static void teardown_dolphin_game_safely(bool was_loaded) {
    // 1. Bind offscreen Pbuffer surface WITHOUT overwriting Dolphin's active Fastmem SIGSEGV handler
    // while EmuThread may still be executing JIT code on its background CPU thread.
    if (g_hw_render_enabled && g_egl_display != EGL_NO_DISPLAY && g_egl_context != EGL_NO_CONTEXT) {
        bind_safe_teardown_egl_surface(/*reinstall_handlers=*/false);
    }

    if (was_loaded && g_core_loaded) {
        // 2. Workaround for libdolphin_libretro_android.so upstream lifecycle bug:
        // retro_load_game() leaves Core::s_state = Starting (4) and does not launch EmuThread until
        // the first retro_run() call (which transitions 4 -> 2 Running).
        // However, retro_unload_game() only calls Core::Stop()/Core::Shutdown() if s_state == Running (2)!
        // If a game is unloaded before the first retro_run() (e.g. cancelled during Triforce BIOS intro or load),
        // s_state stays stuck at 4 (Starting) and the NEXT retro_load_game() crashes with SIGSEGV at 0x0 inside
        // SConfig::SetRunningGameMetadata() -> Core::UpdateTitle().
        // Running 1 silent boot tick before retro_unload_game() transitions Starting (4) -> Running (2) so
        // retro_unload_game() executes Core::Stop() + Core::Shutdown() and resets s_state cleanly to 0.
        if (g_dolphin_loaded_needs_run && g_core.run != nullptr) {
            add_telemetry_log("CORE", "Dolphin: sincronizando arranque antes de descargar para liberar estado interno...");
            g_last_phase.store("DOLPHIN_PRE_UNLOAD_TICK", std::memory_order_relaxed);
            bool prev_preroll = g_in_bios_fastboot_preroll;
            g_in_bios_fastboot_preroll = true;
            try {
                g_core.run();
            } catch (...) {
                add_telemetry_log("CORE ERROR", "Excepción en sincronización previa al cierre de Dolphin.");
            }
            g_in_bios_fastboot_preroll = prev_preroll;
            g_dolphin_loaded_needs_run = false;
        }

        // 3. Call retro_unload_game() WITHOUT stealing Dolphin's Fastmem SIGSEGV handler first,
        // so EmuThread can complete its final instructions and join cleanly inside Core::Stop()/Core::Shutdown().
        if (g_core.unload_game != nullptr) {
            g_last_phase.store("UNLOAD_GAME", std::memory_order_relaxed);
            add_telemetry_log("CORE", "Dolphin: deteniendo CPU y descargando juego...");
            run_with_crash_guard("dolphin: core.unload_game", []() {
                g_core.unload_game();
            }, /*reinstall_handlers=*/false);
            add_telemetry_log("CORE", "Dolphin: retro_unload_game() finalizado.");
        }
    }
    g_dolphin_loaded_needs_run = false;

    // 4. Now that Dolphin's EmuThread is joined and Fastmem is inactive, safely reinstall our fatal signal
    // handlers before tearing down GL context callbacks and EGL resources.
    install_fatal_signal_handlers(true);

    if (was_loaded && g_hw_render_cb.context_destroy) {
        g_last_phase.store("CONTEXT_DESTROY", std::memory_order_relaxed);
        run_with_crash_guard("dolphin: hw_render_cb.context_destroy", []() {
            g_hw_render_cb.context_destroy();
        }, /*reinstall_handlers=*/true);
        g_hw_render_cb.context_destroy = nullptr;
    }
}

static void unload_dynamic_core() {
    std::lock_guard<std::recursive_mutex> lock(g_core_mutex);
    if (g_core.handle) {
        void* handle_to_close = g_core.handle;
        bool is_dolphin = is_dolphin_core_active();
        add_telemetry_log("CORE", is_dolphin ? "Descargando núcleo Dolphin..." : "Descargando núcleo dinámico...");

        if (is_dolphin) {
            bool was_loaded = g_game_loaded;
            g_game_loaded = false;
            teardown_dolphin_game_safely(was_loaded);
        } else {
            // 1. Ensure EGL context is current on a safe offscreen Pbuffer surface (never a detaching ANativeWindow)
            if (g_hw_render_enabled && g_egl_display != EGL_NO_DISPLAY && g_egl_context != EGL_NO_CONTEXT) {
                bind_safe_teardown_egl_surface();
            }

            // 2. Destroy GL HW render context BEFORE retro_unload_game / retro_deinit while GL context and core VIDCore are still valid!
            // (Critical for YabaSanshiro / Sega Saturn where retro_unload_game frees VIDCore without clearing its internal init flag,
            // which would cause a subsequent context_destroy() call to dereference a NULL VIDCore pointer).
            if (g_hw_render_cb.context_destroy) {
                g_last_phase.store("CONTEXT_DESTROY", std::memory_order_relaxed);
                run_with_crash_guard("hw_render_cb.context_destroy", []() {
                    g_hw_render_cb.context_destroy();
                });
                g_hw_render_cb.context_destroy = nullptr;
            }

            // 3. Safely unload game with crash guard while GL context is still active
            if (g_game_loaded && g_core.unload_game) {
                g_last_phase.store("UNLOAD_GAME", std::memory_order_relaxed);
                run_with_crash_guard("unload_dynamic_core: core.unload_game", []() {
                    g_core.unload_game();
                });
                sync_nds_firmware_on_unload();
            }
            g_game_loaded = false;
        }

        // 4. Safely deinitialize core with crash guard
        if (g_core.deinit) {
            g_last_phase.store("CORE_DEINIT", std::memory_order_relaxed);
            run_with_crash_guard("unload_dynamic_core: core.deinit", []() {
                g_core.deinit();
            });
        }

        // 5. Cleanly destroy EGL context and GL resources
        g_last_phase.store("DESTROY_EGL", std::memory_order_relaxed);
        destroy_egl_context();

        // 6. Close shared library cleanly (guard dlclose, and skip dlclose for Dolphin to prevent Bionic TLS/EGL crash on exit/relaunch)
        if (!is_dolphin && handle_to_close != nullptr) {
            g_last_phase.store("DLCLOSE", std::memory_order_relaxed);
            run_with_crash_guard("unload_dynamic_core: dlclose", [handle_to_close]() {
                dlclose(handle_to_close);
            });
        }

        g_core = CoreFunctions();
        g_core_loaded = false;
        g_core_path = "";
        g_core_name = "No Core Loaded";
        g_core_version = "-";
        g_core_extensions = "gb|gbc|zip|7z";
        LOGI("Dynamic libretro core unloaded%s.", is_dolphin ? " (Dolphin library kept mapped safely)" : " and dlclosed");
        add_telemetry_log("CORE", "Dynamic core unloaded.");
    } else {
        g_last_phase.store("DESTROY_EGL", std::memory_order_relaxed);
        destroy_egl_context();
    }
    g_core_path = "";
    g_core_loaded = false;
    g_game_loaded = false;
    g_is_gameboy = false;
    g_osd_fb_width.store(0, std::memory_order_relaxed);
    g_osd_fb_height.store(0, std::memory_order_relaxed);
    g_osd_fps.store(0.0f, std::memory_order_relaxed);
    g_osd_frame_time_ms.store(0.0f, std::memory_order_relaxed);
    g_osd_core_load_pct.store(0.0f, std::memory_order_relaxed);
    g_osd_is_hw_render.store(false, std::memory_order_relaxed);
    g_pixel_format = RETRO_PIXEL_FORMAT_RGB565;
    g_current_width = 0;
    g_current_height = 0;
    g_core_rotation.store(0, std::memory_order_relaxed);
    g_core_aspect_ratio.store(0.0f, std::memory_order_relaxed);
    g_first_video_frame_logged = false;
    g_first_audio_batch_logged = false;
    g_in_bios_fastboot_preroll = false;
    g_is_neogeo_mvs_session = false;
    g_is_neogeocd_session = false;
    g_neogeo_bios_intro_skipped = false;
    g_fbneo_neocdz_subsystem_id = -1;
    g_hw_run_frame_count = 0;
    g_total_frames_executed.store(0, std::memory_order_relaxed);
    strncpy(g_last_core_log, "None", sizeof(g_last_core_log) - 1);
    g_last_core_log[sizeof(g_last_core_log) - 1] = '\0';
    g_joypad_mask = 0;
    g_analog_left_x = 0;
    g_analog_left_y = 0;
    g_analog_right_x = 0;
    g_analog_right_y = 0;
    {
        std::lock_guard<std::mutex> alock(g_audio_mutex);
        g_audio_buffer.clear();
    }
    clear_rewind_buffer_locked();
    {
        std::lock_guard<std::mutex> dlock(g_core_default_vars_mutex);
        g_core_default_vars.clear();
        g_core_option_values.clear();
    }
    ra_on_unload_game_or_core();
    g_last_phase.store("CORE_UNLOADED", std::memory_order_relaxed);
}

static bool load_dynamic_core(const char* core_path) {
    if (!core_path || strlen(core_path) == 0) return false;
    std::lock_guard<std::recursive_mutex> lock(g_core_mutex);

    g_stopping_emulation.store(false, std::memory_order_release);
    // Always perform a clean unload + dlclose before loading a core so 3D/dynarec cores
    // (YabaSanshiro, Flycast, Mupen64Plus, SwanStation, melonDS) start with clean GL and thread state.
    unload_dynamic_core();
    g_variables_dirty.store(false, std::memory_order_relaxed);
    g_last_phase.store("BEFORE_DLOPEN", std::memory_order_relaxed);

    void* handle = dlopen(core_path, RTLD_NOW | RTLD_LOCAL);
    if (!handle) {
        // Fallback: If dlopen failed (e.g. noexec mount on internal storage), try by filename in APK nativeLibraryDir
        std::string p(core_path);
        size_t last_slash = p.find_last_of('/');
        std::string filename = (last_slash != std::string::npos) ? p.substr(last_slash + 1) : p;
        handle = dlopen(filename.c_str(), RTLD_NOW | RTLD_LOCAL);
        if (!handle && filename.rfind("lib", 0) != 0) {
            std::string prefixed = "lib" + filename;
            handle = dlopen(prefixed.c_str(), RTLD_NOW | RTLD_LOCAL);
        }
    }
    if (!handle) {
        const char* err = dlerror();
        LOGE("Failed to dlopen core at %s: %s", core_path, err ? err : "unknown error");
        char buf[512];
        snprintf(buf, sizeof(buf), "Error al cargar núcleo (%s): %s", core_path, err ? err : "error desconocido");
        set_last_error(std::string(buf));
        add_telemetry_log("CORE ERROR", buf);
        return false;
    }

    CoreFunctions funcs;
    funcs.handle = handle;
    funcs.init = (retro_init_t)dlsym(handle, "retro_init");
    funcs.deinit = (retro_deinit_t)dlsym(handle, "retro_deinit");
    funcs.api_version = (retro_api_version_t)dlsym(handle, "retro_api_version");
    funcs.get_system_info = (retro_get_system_info_t)dlsym(handle, "retro_get_system_info");
    funcs.get_system_av_info = (retro_get_system_av_info_t)dlsym(handle, "retro_get_system_av_info");
    funcs.set_environment = (retro_set_environment_t)dlsym(handle, "retro_set_environment");
    funcs.set_video_refresh = (retro_set_video_refresh_t)dlsym(handle, "retro_set_video_refresh");
    funcs.set_audio_sample = (retro_set_audio_sample_t)dlsym(handle, "retro_set_audio_sample");
    funcs.set_audio_sample_batch = (retro_set_audio_sample_batch_t)dlsym(handle, "retro_set_audio_sample_batch");
    funcs.set_input_poll = (retro_set_input_poll_t)dlsym(handle, "retro_set_input_poll");
    funcs.set_input_state = (retro_set_input_state_t)dlsym(handle, "retro_set_input_state");
    funcs.set_controller_port_device = (retro_set_controller_port_device_t)dlsym(handle, "retro_set_controller_port_device");
    funcs.load_game = (retro_load_game_t)dlsym(handle, "retro_load_game");
    funcs.load_game_special = (retro_load_game_special_t)dlsym(handle, "retro_load_game_special");
    funcs.unload_game = (retro_unload_game_t)dlsym(handle, "retro_unload_game");
    funcs.run = (retro_run_t)dlsym(handle, "retro_run");
    funcs.reset = (retro_reset_t)dlsym(handle, "retro_reset");
    funcs.serialize_size = (retro_serialize_size_t)dlsym(handle, "retro_serialize_size");
    funcs.serialize = (retro_serialize_t)dlsym(handle, "retro_serialize");
    funcs.unserialize = (retro_unserialize_t)dlsym(handle, "retro_unserialize");
    funcs.get_memory_data = (retro_get_memory_data_t)dlsym(handle, "retro_get_memory_data");
    funcs.get_memory_size = (retro_get_memory_size_t)dlsym(handle, "retro_get_memory_size");
    funcs.cheat_reset = (retro_cheat_reset_t)dlsym(handle, "retro_cheat_reset");
    funcs.cheat_set = (retro_cheat_set_t)dlsym(handle, "retro_cheat_set");

    if (!funcs.init || !funcs.load_game || !funcs.run || !funcs.set_environment) {
        LOGE("Core at %s is missing essential Libretro exports.", core_path);
        add_telemetry_log("CORE ERROR", "Core missing essential Libretro functions.");
        dlclose(handle);
        return false;
    }

    g_core = funcs;
    g_fbneo_neocdz_subsystem_id = -1;
    g_core_loaded = true;
    g_core_path = core_path;

    g_core.set_environment(cb_environment);
    g_core.set_video_refresh(cb_video_refresh);
    g_core.set_audio_sample(cb_audio_sample);
    g_core.set_audio_sample_batch(cb_audio_sample_batch);
    g_core.set_input_poll(cb_input_poll);
    g_core.set_input_state(cb_input_state);

    // Prepare only the BIOS/directories relevant to the core being loaded to avoid unnecessary disk I/O
    {
        std::string cp_lower = g_core_path;
        for (auto &c : cp_lower) c = (char)tolower(c);
        if (cp_lower.find("yabasanshiro") != std::string::npos || cp_lower.find("saturn") != std::string::npos ||
            cp_lower.find("kronos") != std::string::npos || cp_lower.find("yabause") != std::string::npos ||
            g_active_system_tag == "SATURN" || g_active_system_tag == "SS") {
            ensure_saturn_bios_mirrored();
        } else if (cp_lower.find("flycast") != std::string::npos || cp_lower.find("reicast") != std::string::npos ||
                   g_active_system_tag == "DREAMCAST" || g_active_system_tag == "DC" ||
                   g_active_system_tag == "NAOMI" || g_active_system_tag == "NAOMI2" ||
                   g_active_system_tag == "ATOMISWAVE") {
            ensure_dreamcast_bios_mirrored();
        } else if (cp_lower.find("melon") != std::string::npos || cp_lower.find("desmume") != std::string::npos ||
                   g_active_system_tag == "NDS" || g_active_system_tag == "DS") {
            ensure_nds_bios_prepared();
        } else if (cp_lower.find("fbneo") != std::string::npos || cp_lower.find("neocd") != std::string::npos ||
                   cp_lower.find("mame") != std::string::npos || g_active_system_tag == "NEOGEO" ||
                   g_active_system_tag == "NEOGEOCD" || g_active_system_tag == "NEOCD" || g_active_system_tag == "ARCADE") {
            ensure_neogeo_bios_mirrored();
        } else if (cp_lower.find("mupen") != std::string::npos || cp_lower.find("parallel") != std::string::npos ||
                   g_active_system_tag == "N64") {
            ensure_n64_dirs();
        }
    }

    g_last_phase.store("BEFORE_CORE_INIT", std::memory_order_relaxed);
    g_core.init();
    g_last_phase.store("AFTER_CORE_INIT", std::memory_order_relaxed);

    if (g_core.get_system_info) {
        struct retro_system_info sys_info;
        memset(&sys_info, 0, sizeof(sys_info));
        g_core.get_system_info(&sys_info);
        if (sys_info.library_name) g_core_name = sys_info.library_name;
        if (sys_info.library_version) g_core_version = sys_info.library_version;
        if (sys_info.valid_extensions) g_core_extensions = sys_info.valid_extensions;
        LOGI("Loaded Libretro core: %s (v%s, ext: %s)", g_core_name.c_str(), g_core_version.c_str(), g_core_extensions.c_str());
        char buf[256];
        snprintf(buf, sizeof(buf), "Loaded Core: %s v%s (%s)", g_core_name.c_str(), g_core_version.c_str(), g_core_extensions.c_str());
        add_telemetry_log("CORE", buf);
    }

    return true;
}

// -------------------------------------------------------------
// JNI Exported Functions for NativeLibretro.kt
// -------------------------------------------------------------
extern "C" {

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeInit(JNIEnv *env, jobject thiz, jstring systemDir, jstring saveDir) {
    if (systemDir) {
        const char *s = env->GetStringUTFChars(systemDir, nullptr);
        g_system_dir = s;
        env->ReleaseStringUTFChars(systemDir, s);
    }
    if (saveDir) {
        const char *s = env->GetStringUTFChars(saveDir, nullptr);
        g_save_dir = s;
        env->ReleaseStringUTFChars(saveDir, s);
    }
    {
        extern void ra_init_jni(JNIEnv *env);
        ra_init_jni(env);
    }
    install_fatal_signal_handlers();
    LOGI("NativeLibretro initialized: systemDir=%s, saveDir=%s", g_system_dir.c_str(), g_save_dir.c_str());
    add_telemetry_log("INIT", "Frontend ready. Waiting for Libretro .so core.");
}

JNIEXPORT jboolean JNICALL
Java_com_example_NativeLibretro_nativeLoadCore(JNIEnv *env, jobject thiz, jstring corePath) {
    if (!corePath) return JNI_FALSE;
    g_stopping_emulation.store(false, std::memory_order_release);
    const char *path = env->GetStringUTFChars(corePath, nullptr);
    bool ok = load_dynamic_core(path);
    env->ReleaseStringUTFChars(corePath, path);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jobject JNICALL
Java_com_example_NativeLibretro_nativeGetCoreInfo(JNIEnv *env, jobject thiz) {
    std::lock_guard<std::recursive_mutex> lock(g_core_mutex);
    jclass cls = env->FindClass("com/aistudio/sega32x/emulator/CoreInfo");
    if (!cls) {
        env->ExceptionClear();
        cls = env->FindClass("com/example/CoreInfo");
    }
    if (!cls) return nullptr;
    jmethodID ctor = env->GetMethodID(cls, "<init>", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Z)V");
    if (!ctor) return nullptr;

    jstring jname = env->NewStringUTF(g_core_name.c_str());
    jstring jversion = env->NewStringUTF(g_core_version.c_str());
    jstring jext = env->NewStringUTF(g_core_extensions.c_str());
    jboolean jdyn = g_core_loaded ? JNI_TRUE : JNI_FALSE;

    return env->NewObject(cls, ctor, jname, jversion, jext, jdyn);
}

JNIEXPORT jboolean JNICALL
Java_com_example_NativeLibretro_nativeLoadGame(JNIEnv *env, jobject thiz, jbyteArray romData, jstring romPath) {
    const char* c_path = nullptr;
    if (romPath) {
        c_path = env->GetStringUTFChars(romPath, nullptr);
    }

    LOGI("[NATIVE] nativeLoadGame invocado con path: %s", c_path ? c_path : "NULL");
    char init_log[512];
    snprintf(init_log, sizeof(init_log), "nativeLoadGame invocado con path: %s", c_path ? c_path : "NULL");
    add_telemetry_log("NATIVE", init_log);

    std::lock_guard<std::recursive_mutex> lock(g_core_mutex);
    g_stopping_emulation.store(false, std::memory_order_release);
    g_first_video_frame_logged = false;
    g_first_audio_batch_logged = false;
    {
        std::lock_guard<std::mutex> vlock(g_video_mutex);
        g_video_frame.clear();
        g_raw_frame_luminance.clear();
        g_is_color_pixel.clear();
        g_current_width = 0;
        g_current_height = 0;
        g_core_rotation.store(0, std::memory_order_relaxed);
        g_core_aspect_ratio.store(0.0f, std::memory_order_relaxed);
        g_new_frame_available = false;
    }

    if (!g_core_loaded || !g_core.load_game) {
        LOGE("Cannot load game: No Libretro core is loaded!");
        add_telemetry_log("BLOCKED", "Execution rejected: No Libretro core loaded.");
        if (c_path) env->ReleaseStringUTFChars(romPath, c_path);
        return JNI_FALSE;
    }

    jsize size = 0;
    jbyte* bytes = nullptr;
    if (romData) {
        size = env->GetArrayLength(romData);
        bytes = env->GetByteArrayElements(romData, nullptr);
    }

    // Auto-detect N64 byte order and convert .v64 / .n64 to .z64 Big-Endian (0x80371240) in place
    bool is_n64_rom = false;
    if (c_path) {
        std::string p(c_path);
        size_t dot_pos = p.find_last_of('.');
        if (dot_pos != std::string::npos) {
            std::string path_ext = p.substr(dot_pos);
            for (auto &c : path_ext) c = tolower(c);
            if (path_ext == ".z64" || path_ext == ".n64" || path_ext == ".v64") {
                is_n64_rom = true;
            }
        }
    }
    if (bytes != nullptr && size >= 4) {
        uint8_t b0 = (uint8_t)bytes[0];
        uint8_t b1 = (uint8_t)bytes[1];
        uint8_t b2 = (uint8_t)bytes[2];
        uint8_t b3 = (uint8_t)bytes[3];

        if (b0 == 0x37 && b1 == 0x80 && b2 == 0x40 && b3 == 0x12) {
            is_n64_rom = true;
            LOGI("N64: Auto-detect .v64 format (0x37804012). Performing 16-bit byte-swap to Big-Endian .z64...");
            add_telemetry_log("N64", "Convirtiendo ROM N64 de formato .v64 a .z64 (Big-Endian)...");
            for (jsize i = 0; i + 1 < size; i += 2) {
                jbyte tmp = bytes[i];
                bytes[i] = bytes[i + 1];
                bytes[i + 1] = tmp;
            }
        } else if (b0 == 0x40 && b1 == 0x12 && b2 == 0x37 && b3 == 0x80) {
            is_n64_rom = true;
            LOGI("N64: Auto-detect .n64 Little-Endian format (0x40123780). Performing 32-bit byte-swap to Big-Endian .z64...");
            add_telemetry_log("N64", "Convirtiendo ROM N64 de formato .n64 a .z64 (Big-Endian)...");
            for (jsize i = 0; i + 3 < size; i += 4) {
                jbyte b0_t = bytes[i];
                jbyte b1_t = bytes[i + 1];
                jbyte b2_t = bytes[i + 2];
                jbyte b3_t = bytes[i + 3];
                bytes[i] = b3_t;
                bytes[i + 1] = b2_t;
                bytes[i + 2] = b1_t;
                bytes[i + 3] = b0_t;
            }
        } else if (b0 == 0x80 && b1 == 0x37 && b2 == 0x12 && b3 == 0x40) {
            is_n64_rom = true;
            LOGI("N64: Valid Big-Endian .z64 header detected (0x80371240).");
            add_telemetry_log("N64", "Header N64 válido .z64 (Big-Endian 0x80371240) detectado.");
        }
    }

    bool success = false;
    g_is_color_game = true;
    g_is_gameboy = (g_core_name.find("Gambatte") != std::string::npos || g_core_name.find("gambatte") != std::string::npos);
    if (g_is_gameboy) {
        g_is_color_game = false;
        if (c_path) {
            std::string p(c_path);
            size_t dot_pos = p.find_last_of('.');
            if (dot_pos != std::string::npos) {
                std::string ext = p.substr(dot_pos);
                for (auto &c : ext) c = tolower(c);
                if (ext == ".gbc") {
                    g_is_color_game = true;
                }
            }
        }
        if (bytes && size > 0x143) {
            uint8_t cgb_flag = (uint8_t)bytes[0x143];
            if (cgb_flag == 0x80 || cgb_flag == 0xC0) {
                g_is_color_game = true;
            }
        }
    }

    std::string ext = is_n64_rom ? ".z64" : ".rom";
    if (c_path && !is_n64_rom) {
        std::string p(c_path);
        size_t dot_pos = p.find_last_of('.');
        if (dot_pos != std::string::npos) {
            ext = p.substr(dot_pos);
        }
    }
    for (auto &c : ext) c = tolower(c);

    // If extension is generic, compressed, or missing, inspect uncompressed ROM bytes to set the exact extension
    if (ext == ".7z" || ext == ".zip" || ext == ".rom" || ext == ".bin") {
        if (size >= 0x2000 && bytes != nullptr) {
            const char* tmr = "TMR SEGA";
            if ((size >= 0x7FF8 && memcmp(bytes + 0x7FF0, tmr, 8) == 0) ||
                (size >= 0x3FF8 && memcmp(bytes + 0x3FF0, tmr, 8) == 0) ||
                (size >= 0x1FF8 && memcmp(bytes + 0x1FF0, tmr, 8) == 0)) {
                if (g_core_name.find("gear") != std::string::npos && c_path && strstr(c_path, ".gg")) {
                    ext = ".gg";
                } else {
                    ext = ".sms";
                }
                LOGI("Auto-detected Master System / Game Gear ROM signature ('TMR SEGA'), using extension: %s", ext.c_str());
            } else if (size >= 0x104 && memcmp(bytes + 0x100, "SEGA", 4) == 0) {
                ext = ".md";
                LOGI("Auto-detected Sega Genesis ROM signature ('SEGA'), using extension: .md");
            } else if (size >= 4 && memcmp(bytes, "NES\x1A", 4) == 0) {
                ext = ".nes";
            }
        }
        // Fallback based on active core if still an archive or generic extension
        if (ext == ".7z" || ext == ".zip" || ext == ".rom" || ext == ".bin") {
            std::string core_lower = g_core_name;
            for (auto &c : core_lower) c = tolower(c);

            if (core_lower.find("gear") != std::string::npos) {
                ext = (c_path && strstr(c_path, ".gg")) ? ".gg" : ".sms";
            } else if (core_lower.find("genesis") != std::string::npos || core_lower.find("picodrive") != std::string::npos || core_lower.find("blastem") != std::string::npos) {
                if (c_path && strstr(c_path, ".32x")) ext = ".32x";
                else if (c_path && strstr(c_path, ".sms")) ext = ".sms";
                else if (c_path && strstr(c_path, ".gg")) ext = ".gg";
                else ext = ".md";
            } else if (core_lower.find("snes") != std::string::npos || core_lower.find("bsnes") != std::string::npos) {
                ext = ".sfc";
            } else if (core_lower.find("gambatte") != std::string::npos || core_lower.find("sameboy") != std::string::npos || core_lower.find("tgbdual") != std::string::npos) {
                ext = (c_path && strstr(c_path, ".gbc")) ? ".gbc" : ".gb";
            } else if (core_lower.find("fceumm") != std::string::npos || core_lower.find("nestopia") != std::string::npos || core_lower.find("quicknes") != std::string::npos) {
                ext = ".nes";
            } else if (core_lower.find("mgba") != std::string::npos || core_lower.find("gpsp") != std::string::npos || core_lower.find("vba") != std::string::npos) {
                ext = ".gba";
            } else if (core_lower.find("pce") != std::string::npos || core_lower.find("mednafen") != std::string::npos) {
                if (core_lower.find("supergrafx") != std::string::npos) ext = ".sgx";
                else if (core_lower.find("ngp") != std::string::npos) ext = ".ngc";
                else if (core_lower.find("wswan") != std::string::npos) ext = ".wsc";
                else ext = ".pce";
            } else if (core_lower.find("mupen") != std::string::npos || core_lower.find("parallel") != std::string::npos || core_lower.find("n64") != std::string::npos) {
                ext = ".z64";
            } else if (core_lower.find("citra") != std::string::npos || core_lower.find("azahar") != std::string::npos || core_lower.find("panda3ds") != std::string::npos || core_lower.find("3ds") != std::string::npos) {
                ext = ".3ds";
            } else if (core_lower.find("melonds") != std::string::npos || core_lower.find("desmume") != std::string::npos || core_lower.find("nds") != std::string::npos) {
                ext = ".nds";
            } else if (core_lower.find("swanstation") != std::string::npos || core_lower.find("duckstation") != std::string::npos || core_lower.find("pcsx") != std::string::npos || core_lower.find("flycast") != std::string::npos || core_lower.find("reicast") != std::string::npos) {
                ext = ".chd";
            }
        }
    }

    std::string base_dir = !g_system_dir.empty() ? g_system_dir : (!g_save_dir.empty() ? g_save_dir : "/sdcard");
    std::string original_filename = "loaded_game" + ext;
    if (c_path != nullptr && strlen(c_path) > 0) {
        std::string p(c_path);
        size_t slash_pos = p.find_last_of('/');
        if (slash_pos != std::string::npos) {
            original_filename = p.substr(slash_pos + 1);
        } else {
            original_filename = p;
        }
        if (is_n64_rom) {
            size_t dot_p = original_filename.find_last_of('.');
            if (dot_p != std::string::npos) {
                original_filename = original_filename.substr(0, dot_p) + ".z64";
            } else {
                original_filename += ".z64";
            }
        }
    }
    std::string temp_rom_path = base_dir + "/" + original_filename;

    std::string final_path = c_path ? c_path : "";
    bool use_direct_path = false;
    std::string path_ext = "";
    if (c_path != nullptr && strlen(c_path) > 0) {
        std::string p(c_path);
        size_t dot_pos = p.find_last_of('.');
        if (dot_pos != std::string::npos) {
            path_ext = p.substr(dot_pos);
            for (auto &c : path_ext) c = tolower(c);
        }
        // Redirect MSU/PCM dummy files to the actual companion .sfc/.smc or .cue file
        if (path_ext == ".msu" || path_ext == ".pcm") {
            std::string base_without_ext = p.substr(0, dot_pos);
            std::string dir_path = p.substr(0, p.find_last_of('/') + 1);

            std::string sfc_candidate = base_without_ext + ".sfc";
            std::string smc_candidate = base_without_ext + ".smc";
            std::string cue_candidate = base_without_ext + ".cue";
            struct stat st_sfc, st_smc, st_cue;

            if (stat(sfc_candidate.c_str(), &st_sfc) == 0 && S_ISREG(st_sfc.st_mode) && st_sfc.st_size > 0) {
                final_path = sfc_candidate;
                path_ext = ".sfc";
                LOGI("MSU1: Redirected .msu/.pcm path to companion .sfc file: %s", final_path.c_str());
            } else if (stat(smc_candidate.c_str(), &st_smc) == 0 && S_ISREG(st_smc.st_mode) && st_smc.st_size > 0) {
                final_path = smc_candidate;
                path_ext = ".smc";
                LOGI("MSU1: Redirected .msu/.pcm path to companion .smc file: %s", final_path.c_str());
            } else if (stat(cue_candidate.c_str(), &st_cue) == 0 && S_ISREG(st_cue.st_mode) && st_cue.st_size > 0) {
                final_path = cue_candidate;
                path_ext = ".cue";
                LOGI("MSU-MD: Redirected .msu path to companion .cue file: %s", final_path.c_str());
            } else {
                DIR* dir = opendir(dir_path.c_str());
                if (dir) {
                    struct dirent* entry;
                    while ((entry = readdir(dir)) != nullptr) {
                        std::string fname(entry->d_name);
                        size_t fdot = fname.find_last_of('.');
                        if (fdot != std::string::npos) {
                            std::string fext = fname.substr(fdot);
                            for (auto &c : fext) c = tolower(c);
                            if (fext == ".sfc" || fext == ".smc" || fext == ".fig" || fext == ".swc") {
                                final_path = dir_path + fname;
                                path_ext = fext;
                                LOGI("MSU1: Found %s in directory, redirecting path to: %s", fext.c_str(), final_path.c_str());
                                break;
                            } else if (fext == ".cue") {
                                final_path = dir_path + fname;
                                path_ext = ".cue";
                                LOGI("MSU-MD: Found .cue in directory, redirecting path to: %s", final_path.c_str());
                                break;
                            }
                        }
                    }
                    closedir(dir);
                }
            }
        }

        // Never use direct path for compressed archives (.zip, .7z) as we already extracted the raw uncompressed bytes in Java and passed them!
        // EXCEPT for Capcom Arcade / FBNeo cores where the raw ZIP must be delivered intact.
        bool is_arcade_core = (g_core_name.find("FinalBurn") != std::string::npos || g_core_name.find("fbneo") != std::string::npos);
        if ((path_ext != ".zip" && path_ext != ".7z") || is_arcade_core) {
            struct stat st;
            if (stat(final_path.c_str(), &st) == 0 && S_ISREG(st.st_mode)) {
                use_direct_path = true;
            }
        }
        if (is_n64_rom) {
            struct stat st;
            if (final_path.length() > 0 && stat(final_path.c_str(), &st) == 0 && S_ISREG(st.st_mode)) {
                use_direct_path = true;
            } else {
                use_direct_path = false;
            }
        }
    }

    struct stat st_direct;
    bool is_cpath_valid = false;
    if (final_path.length() > 0 && stat(final_path.c_str(), &st_direct) == 0 && S_ISREG(st_direct.st_mode)) {
        FILE* check_readable = fopen(final_path.c_str(), "rb");
        if (check_readable) {
            fclose(check_readable);
            is_cpath_valid = true;
        } else {
            LOGW("[DISK_CHECK] stat() succeeded but fopen() failed for %s (errno=%d: %s). Falling back to temp_rom_path.",
                 final_path.c_str(), errno, strerror(errno));
            use_direct_path = false;
        }
    } else {
        use_direct_path = false;
    }

    if (is_cpath_valid) {
        use_direct_path = true;
        LOGI("⚡ [ZERO-COPY NATIVE] Direct file confirmed readable on disk: %s (use_direct_path = true)", final_path.c_str());
        add_telemetry_log("NATIVE_PERF", "⚡ [ZERO-COPY NATIVE] Direct real disk path active.");
    }

    if (!use_direct_path && bytes && size > 0) {
        FILE* f = fopen(temp_rom_path.c_str(), "wb");
        if (f) {
            fwrite(bytes, 1, size, f);
            fclose(f);
            LOGI("Wrote temporary ROM (%zu bytes) to real disk path: %s", (size_t)size, temp_rom_path.c_str());
        } else {
            LOGE("Failed to write temporary ROM to: %s", temp_rom_path.c_str());
        }
    }

    struct retro_game_info game;
    memset(&game, 0, sizeof(game));

    struct retro_system_info sys_info;
    memset(&sys_info, 0, sizeof(sys_info));
    if (g_core.get_system_info) {
        try {
            g_core.get_system_info(&sys_info);
        } catch (...) {
            LOGE("Exception querying get_system_info");
        }
    }

    if (use_direct_path) {
        g_current_rom_path = final_path;
    } else {
        g_current_rom_path = temp_rom_path;
    }

    // Flycast determines DC_PLATFORM_NAOMI2 (3) vs DC_PLATFORM_NAOMI (2) vs DC_PLATFORM_ATOMISWAVE (4)
    // inside naomi_cart_GetPlatform(game.path) by looking up the filename stem in its internal MAME Games[] table.
    // If a NAOMI 2 ROM is named e.g. "VirtuaStriker3.bin" instead of MAME's "vstrik3c.bin" / "vstrik3.bin",
    // naomi_cart_GetGame() returns NULL and Flycast falls back to DC_PLATFORM_NAOMI (2), loading naomi.zip (NAOMI 1 BIOS)
    // which rejects the NAOMI 2 cartridge with "NAOMI ERROR 01: THIS GAME IS NOT ACCEPTABLE BY MAIN BOARD".
    // Resolve NAOMI 2 / Atomiswave raw cartridges (.bin/.dat/.lst) via a zero-copy POSIX symlink in <system_dir>/naomi2_launch/
    // and provision Flycast's built-in 128-byte NAOMI 2 EEPROM dumps (which Flycast's DecryptedCartridge .bin loader skips).
    if (!g_current_rom_path.empty() && !g_system_dir.empty()) {
        std::string core_chk = g_core_name;
        for (auto &c : core_chk) c = (char)tolower(c);
        std::string path_lower = g_current_rom_path;
        for (auto &c : path_lower) c = (char)tolower(c);

        bool is_flycast = (core_chk.find("flycast") != std::string::npos || core_chk.find("reicast") != std::string::npos);
        bool is_naomi2_sys = (g_active_system_tag == "NAOMI2" || g_active_system_tag == "SEGA_NAOMI_2" || g_active_system_tag == "NAOMI_2" ||
                              path_lower.find("/naomi2/") != std::string::npos || path_lower.find("/naomi_2/") != std::string::npos ||
                              path_lower.find("/sega_naomi_2/") != std::string::npos || path_lower.find("/sega naomi 2/") != std::string::npos);
        bool is_aw_sys = (g_active_system_tag == "ATOMISWAVE" || path_lower.find("/atomiswave/") != std::string::npos);

        if (is_flycast && (is_naomi2_sys || is_aw_sys || g_active_system_tag == "NAOMI")) {
            size_t last_slash = g_current_rom_path.find_last_of('/');
            std::string fname = (last_slash != std::string::npos) ? g_current_rom_path.substr(last_slash + 1) : g_current_rom_path;
            std::string parent_dir = (last_slash != std::string::npos) ? g_current_rom_path.substr(0, last_slash) : "";
            size_t last_dot = fname.find_last_of('.');
            std::string stem = (last_dot != std::string::npos) ? fname.substr(0, last_dot) : fname;
            std::string fext = (last_dot != std::string::npos) ? fname.substr(last_dot) : "";
            std::string stem_lower = stem;
            for (auto &c : stem_lower) c = (char)tolower((unsigned char)c);
            std::string ext_lower = fext;
            for (auto &c : ext_lower) c = (char)tolower((unsigned char)c);

            bool is_raw_cart_ext = (ext_lower == ".bin" || ext_lower == ".dat" || ext_lower == ".lst");

            // Inspect the binary ROM header (first 0x200 bytes) for Sega NAOMI 2 hardware signature ("Naomi2" at 0x00)
            // and the 4-byte Sega Serial ID at 0x134..0x137 to provision the mandatory 128-byte EEPROM dump.
            uint8_t rom_hdr[0x200];
            bool has_rom_hdr = false;
            memset(rom_hdr, 0, sizeof(rom_hdr));
            if (ext_lower == ".bin" || ext_lower == ".dat") {
                FILE* rf = fopen(g_current_rom_path.c_str(), "rb");
                if (rf) {
                    size_t nread = fread(rom_hdr, 1, sizeof(rom_hdr), rf);
                    fclose(rf);
                    if (nread >= 0x140) {
                        has_rom_hdr = true;
                        if (memcmp(rom_hdr, "Naomi2", 6) == 0) {
                            is_naomi2_sys = true;
                        }
                    }
                }
            }

            std::string target_mame_stem;

            if (is_naomi2_sys && is_raw_cart_ext) {
                static const char* kNaomi2MameStems[] = {
                    "vstrik3", "vstrik3c", "vstrik3co", "wldrider",
                    "vf4", "vf4b", "vf4o", "vf4cart",
                    "vf4evo", "vf4evoa", "vf4evob", "vf4evoct",
                    "vf4tuned", "vf4tuneda", "vf4tunedd",
                    "kingrt66", "kingrt66p", "soulsurf", "beachspi",
                    "clubkrt", "clubkrta", "clubkrtc", "clubkrto",
                    "clubkprz", "clubkpzb", "clubkpzbp",
                    "clubk2k3", "clubk2kp", "clubk2kpa",
                    "clubkcyc", "clubkcyco",
                    "initd", "initdo", "initdexp", "initdexpo",
                    "initdv2j", "initdv2ja", "initdv2jo", "initdv2e",
                    "initdv3j", "initdv3jb", "initdv3e", "inidv3cy", "inidv3ca"
                };
                bool already_valid_naomi2 = false;
                for (const char* s : kNaomi2MameStems) {
                    if (stem_lower == s) {
                        already_valid_naomi2 = true;
                        break;
                    }
                }
                if (!already_valid_naomi2) {
                    // Flycast's naomi_cart_GetPlatform() only checks if the filename stem is a NAOMI 2 entry in Games[]
                    // so it returns 3 (DC_PLATFORM_NAOMI2); DecryptedCartridge then loads the raw .bin directly.
                    target_mame_stem = "vstrik3c";
                }
            } else if (is_aw_sys && is_raw_cart_ext) {
                static const char* kAwMameStems[] = {
                    "anmlbskt", "anmlbskta", "basschal", "basschalo", "blokpong", "claychal",
                    "demofist", "dirtypig", "dolphin", "fotns", "ftspeed", "ggisuka", "ggx15",
                    "guiltygear", "kofnw", "kofnwj", "kofxi", "kov7sprt", "maxspeed", "mslug6",
                    "ngbc", "ngbcj", "rangrmsn", "rumblef", "rumblef2", "rumblefp", "salmankt",
                    "samsho6", "samsptk", "sprtshot", "sushi", "vfurlong", "xtrmhnt2", "xtrmhunt"
                };
                bool already_valid_aw = false;
                for (const char* s : kAwMameStems) {
                    if (stem_lower == s) {
                        already_valid_aw = true;
                        break;
                    }
                }
                if (!already_valid_aw) {
                    target_mame_stem = "dolphin";
                }
            }

            std::string launch_dir = g_system_dir + "/naomi2_launch";
            std::string effective_stem = stem;

            if (!target_mame_stem.empty()) {
                mkdir(launch_dir.c_str(), 0777);

                // Symlink sibling files from parent directory (for .lst/.bin or companion files) and BIOS zips
                if (!parent_dir.empty()) {
                    DIR* pd = opendir(parent_dir.c_str());
                    if (pd) {
                        struct dirent* de;
                        while ((de = readdir(pd)) != nullptr) {
                            if (de->d_name[0] == '.') continue;
                            std::string src_sib = parent_dir + "/" + de->d_name;
                            std::string dst_sib = launch_dir + "/" + de->d_name;
                            unlink(dst_sib.c_str());
                            symlink(src_sib.c_str(), dst_sib.c_str());
                        }
                        closedir(pd);
                    }
                }
                const char* bios_zips[] = { "naomi2.zip", "naomi.zip", "awbios.zip" };
                for (const char* bz : bios_zips) {
                    std::string bz_src = g_system_dir + "/" + bz;
                    std::string bz_dst = launch_dir + "/" + bz;
                    unlink(bz_dst.c_str());
                    symlink(bz_src.c_str(), bz_dst.c_str());
                }

                std::string link_path = launch_dir + "/" + target_mame_stem + fext;
                unlink(link_path.c_str());
                if (symlink(g_current_rom_path.c_str(), link_path.c_str()) == 0) {
                    FILE* tf = fopen(link_path.c_str(), "rb");
                    if (tf) {
                        fclose(tf);
                        effective_stem = target_mame_stem;
                        char n2_log[512];
                        snprintf(n2_log, sizeof(n2_log),
                                 "⚡ [NAOMI2 PLATFORM FIX] Symlink '%s' -> '%s%s' activo para forzar placa Sega NAOMI 2 (naomi2.zip)",
                                 fname.c_str(), target_mame_stem.c_str(), fext.c_str());
                        LOGI("%s", n2_log);
                        add_telemetry_log("NAOMI2", n2_log);
                        g_current_rom_path = link_path;
                    }
                }
            }

            // Flycast's DecryptedCartridge (.bin/.dat) loader skips setting naomi_default_eeprom = game->eeprom_dump.
            // Without the 128-byte EEPROM dump, NAOMI 2 games whose ROM header has players=0 (e.g. Virtua Fighter 4 "BDM\0")
            // get an invalid zeroed EEPROM and hang right after the NAOMI 2 BIOS screen.
            // Provision the exact 128-byte EEPROM dump from Flycast's internal table based on the 4-byte Sega Serial ID at 0x134..0x137.
            if (has_rom_hdr) {
                static const uint8_t kEepromBDM[128] = {
                    0xb7,0x15,0x10,0x42,0x44,0x4d,0x00,0x18,0x10,0x1a,0x01,0x01,0x01,0x00,0x11,0x11,
                    0x11,0x11,0xb7,0x15,0x10,0x42,0x44,0x4d,0x00,0x18,0x10,0x1a,0x01,0x01,0x01,0x00,
                    0x11,0x11,0x11,0x11,0x88,0xd9,0x78,0x92,0x5b,0x81,0x92,0x25,0x2e,0x4f,0x83,0x55,
                    0xe9,0xe1,0xe3,0xcf,0x3f,0xfb,0x81,0xcf,0x3e,0xc8,0xf1,0x04,0x43,0x15,0x3c,0xa6,
                    0x2a,0x1e,0x5e,0x01,0x20,0x23,0xd2,0xc1,0x0d,0xdc,0x97,0xd9,0x20,0x95,0x0f,0x9a,
                    0x08,0x69,0xb6,0x8b,0x20,0xf6,0x8e,0x89,0x67,0x48,0x8b,0x0b,0x73,0x77,0xd7,0x6e,
                    0x34,0x72,0x7f,0x7f,0x99,0xd0,0x70,0xd4,0x96,0xe1,0xcb,0x87,0xc2,0x2a,0x8a,0x19,
                    0xb9,0xa0,0xf0,0xfe,0xc5,0x30,0x91,0x26,0x1f,0x6f,0x90,0x43,0xb3,0x3d,0x3f,0x05
                };
                static const uint8_t kEepromBFB[128] = {
                    0x77,0x7c,0x10,0x42,0x46,0x42,0x00,0x09,0x10,0x1a,0x01,0x01,0x01,0x00,0x11,0x11,
                    0x11,0x11,0x77,0x7c,0x10,0x42,0x46,0x42,0x00,0x09,0x10,0x1a,0x01,0x01,0x01,0x00,
                    0x11,0x11,0x11,0x11
                };
                static const uint8_t kEepromBHX[128] = {
                    0x1f,0x33,0x10,0x42,0x48,0x58,0x00,0x18,0x10,0x1a,0x01,0x01,0x01,0x00,0x11,0x11,
                    0x11,0x11,0x1f,0x33,0x10,0x42,0x48,0x58,0x00,0x18,0x10,0x1a,0x01,0x01,0x01,0x00,
                    0x11,0x11,0x11,0x11,0x1d,0xd1,0xe2,0xd1,0x88,0x16,0x8f,0x46,0xb4,0x78,0x34,0xa2,
                    0xc5,0xa3,0xe8,0x39,0x68,0x31,0x39,0xa2,0xc5,0xa3,0x6c,0x8b,0x4f,0x1d,0x47,0xbe,
                    0x08,0x50,0xb7,0x56,0x4f,0x34,0x1d,0x67,0x67,0xa2,0xed,0xa6,0xe3,0x26,0x27,0x65,
                    0x5d,0x10,0x69,0xc9,0x66,0xd9,0x3f,0x7e,0xaa,0xfc,0x23,0xb9,0x0f,0xe9,0x40,0xfc,
                    0x94,0xdf,0xe4,0xaf,0x03,0x6f,0x80,0x33,0x2d,0x0c,0xe2,0x4c,0x51,0x8d,0x91,0xd9,
                    0x21,0x7c,0x9c,0xc8,0xc3,0xae,0xe8,0x4d,0xeb,0x10,0x67,0x9a,0xd7,0x02,0x67,0xd6
                };
                static const uint8_t kEepromBEE0[128] = {
                    0x15,0xf8,0x10,0x42,0x45,0x45,0x30,0x09,0x00,0x1a,0x01,0x01,0x01,0x00,0x11,0x11,
                    0x11,0x11,0x15,0xf8,0x10,0x42,0x45,0x45,0x30,0x09,0x00,0x1a,0x01,0x01,0x01,0x00,
                    0x11,0x11,0x11,0x11,0x38,0xa2,0x24,0x24,0x38,0xa2,0x24,0x24,0x17,0x05,0x01,0x00,
                    0x4b,0x4f,0x52,0x36,0x36,0x00,0x76,0x98,0x32,0x54,0x98,0x10,0x12,0x45,0x01,0x00,
                    0x00,0x80,0x00,0x80,0x00,0x80,0x00,0x80,0x00,0x80,0x00,0x80,0x00,0x80,0x00,0x00,
                    0x17,0x05,0x01,0x00,0x4b,0x4f,0x52,0x36,0x36,0x00,0x76,0x98,0x32,0x54,0x98,0x10,
                    0x12,0x45,0x01,0x00,0x00,0x80,0x00,0x80,0x00,0x80,0x00,0x80,0x00,0x80,0x00,0x80,
                    0x00,0x80,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00
                };
                static const uint8_t kEepromBDB1[128] = {
                    0x0d,0xc2,0x10,0x42,0x44,0x42,0x31,0x18,0x00,0x00,0x01,0x01,0x01,0x00,0x22,0x11,
                    0x11,0x11,0x0d,0xc2,0x10,0x42,0x44,0x42,0x31,0x18,0x00,0x00,0x01,0x01,0x01,0x00,
                    0x22,0x11,0x11,0x11,0xae,0xc3,0x20,0x20,0xae,0xc3,0x20,0x20,0x25,0x52,0x00,0x00,
                    0x05,0x00,0x00,0x00,0x00,0x00,0x00,0x30,0xc0,0x30,0xc0,0x08,0x00,0x00,0x00,0x00,
                    0x01,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x01,0x00,0x00,0x25,0x52,0x00,0x00,
                    0x05,0x00,0x00,0x00,0x00,0x00,0x00,0x30,0xc0,0x30,0xc0,0x08,0x00,0x00,0x00,0x00,
                    0x01,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x01,0x00,0x00,0x00,0x00,0x00,0x00,
                    0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00
                };
                static const uint8_t kEepromBGR0[128] = {
                    0xbd,0x5d,0x10,0x42,0x47,0x52,0x30,0x09,0x30,0x00,0x01,0x01,0x01,0x00,0x11,0x11,
                    0x11,0x11,0xbd,0x5d,0x10,0x42,0x47,0x52,0x30,0x09,0x30,0x00,0x01,0x01,0x01,0x00,
                    0x11,0x11,0x11,0x11,0xab,0xab,0x20,0x20,0xab,0xab,0x20,0x20,0x25,0x52,0x00,0x00,
                    0x08,0x00,0x00,0x00,0x00,0x00,0x00,0x30,0xc0,0x30,0xc0,0x48,0x40,0x00,0x92,0x01,
                    0x32,0x00,0xd0,0x07,0x00,0x00,0x00,0x00,0xc0,0xa8,0x01,0x01,0x25,0x52,0x00,0x00,
                    0x08,0x00,0x00,0x00,0x00,0x00,0x00,0x30,0xc0,0x30,0xc0,0x48,0x40,0x00,0x92,0x01,
                    0x32,0x00,0xd0,0x07,0x00,0x00,0x00,0x00,0xc0,0xa8,0x01,0x01,0x09,0x00,0x09,0x00,
                    0x09,0x00,0x0b,0x00,0x0a,0x00,0x0b,0x00,0x0a,0x00,0x0a,0x00,0x07,0x00,0x08,0x00
                };
                static const uint8_t kEepromBHL0[128] = {
                    0x73,0x25,0x10,0x42,0x48,0x4c,0x30,0x09,0x00,0x1a,0x01,0x01,0x01,0x00,0x11,0x11,
                    0x11,0x11,0x73,0x25,0x10,0x42,0x48,0x4c,0x30,0x09,0x00,0x1a,0x01,0x01,0x01,0x00,
                    0x11,0x11,0x11,0x11,0x13,0x67,0x20,0x20,0x13,0x67,0x20,0x20,0x25,0x52,0x00,0x00,
                    0x08,0x00,0x00,0x00,0x00,0x00,0x00,0x30,0xc0,0x30,0xc0,0xc8,0x40,0x00,0x92,0x01,
                    0x1e,0x0a,0xd0,0x07,0x00,0x00,0x00,0x00,0xc0,0xa8,0x01,0x01,0x25,0x52,0x00,0x00,
                    0x08,0x00,0x00,0x00,0x00,0x00,0x00,0x30,0xc0,0x30,0xc0,0xc8,0x40,0x00,0x92,0x01,
                    0x1e,0x0a,0xd0,0x07,0x00,0x00,0x00,0x00,0xc0,0xa8,0x01,0x01,0x00,0x00,0x00,0x00,
                    0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00
                };

                const uint8_t* eeprom_blob = nullptr;
                const uint8_t* serial_id = &rom_hdr[0x134];
                if (memcmp(serial_id, "BDM\0", 4) == 0) eeprom_blob = kEepromBDM;
                else if (memcmp(serial_id, "BFB\0", 4) == 0) eeprom_blob = kEepromBFB;
                else if (memcmp(serial_id, "BHX\0", 4) == 0) eeprom_blob = kEepromBHX;
                else if (memcmp(serial_id, "BEE0", 4) == 0) eeprom_blob = kEepromBEE0;
                else if (memcmp(serial_id, "BDB1", 4) == 0) eeprom_blob = kEepromBDB1;
                else if (memcmp(serial_id, "BGR0", 4) == 0) eeprom_blob = kEepromBGR0;
                else if (memcmp(serial_id, "BHL0", 4) == 0) eeprom_blob = kEepromBHL0;

                if (eeprom_blob != nullptr) {
                    auto write_eeprom_if_mismatch = [&](const std::string& eep_path) {
                        bool need_write = true;
                        FILE* ef = fopen(eep_path.c_str(), "rb");
                        if (ef) {
                            uint8_t existing[128];
                            size_t r = fread(existing, 1, 128, ef);
                            fclose(ef);
                            if (r == 128 && memcmp(&existing[3], serial_id, 4) == 0 && existing[8] != 0) {
                                need_write = false;
                            }
                        }
                        if (need_write) {
                            FILE* wf = fopen(eep_path.c_str(), "wb");
                            if (wf) {
                                fwrite(eeprom_blob, 1, 128, wf);
                                fclose(wf);
                            }
                        }
                    };

                    if (!g_save_dir.empty()) {
                        std::string reicast_save = g_save_dir + "/reicast";
                        std::string flycast_save = g_save_dir + "/flycast";
                        mkdir(reicast_save.c_str(), 0777);
                        mkdir(flycast_save.c_str(), 0777);
                        write_eeprom_if_mismatch(reicast_save + "/" + effective_stem + ".eeprom");
                        write_eeprom_if_mismatch(flycast_save + "/" + effective_stem + ".eeprom");
                        write_eeprom_if_mismatch(g_save_dir + "/" + effective_stem + ".eeprom");
                        if (effective_stem != stem) {
                            write_eeprom_if_mismatch(reicast_save + "/" + stem + ".eeprom");
                            write_eeprom_if_mismatch(flycast_save + "/" + stem + ".eeprom");
                            write_eeprom_if_mismatch(g_save_dir + "/" + stem + ".eeprom");
                        }
                    }
                    if (!g_system_dir.empty()) {
                        std::string dc_sys = g_system_dir + "/dc";
                        mkdir(dc_sys.c_str(), 0777);
                        write_eeprom_if_mismatch(dc_sys + "/" + effective_stem + ".eeprom");
                        write_eeprom_if_mismatch(g_system_dir + "/" + effective_stem + ".eeprom");
                        write_eeprom_if_mismatch(launch_dir + "/" + effective_stem + ".eeprom");
                    }
                    char eep_log[256];
                    snprintf(eep_log, sizeof(eep_log),
                             "⚡ [NAOMI2 EEPROM] EEPROM inicial de 128 bytes inyectada para Serial ID '%c%c%c%c' (%s.eeprom)",
                             serial_id[0], serial_id[1], serial_id[2],
                             serial_id[3] ? serial_id[3] : ' ', effective_stem.c_str());
                    LOGI("%s", eep_log);
                    add_telemetry_log("NAOMI2", eep_log);
                }
            }
        }
    }

    game.path = g_current_rom_path.c_str();

    char disk_check_buf[512];
    snprintf(disk_check_buf, sizeof(disk_check_buf), "[DISK_CHECK] Path recibido: %s", g_current_rom_path.c_str());
    LOGI("%s", disk_check_buf);
    add_telemetry_log("DISK_CHECK", disk_check_buf);

    if (!g_current_rom_path.empty()) {
        FILE* test_f = fopen(g_current_rom_path.c_str(), "rb");
        if (test_f) {
            fseek(test_f, 0, SEEK_END);
            long sz = ftell(test_f);
            fclose(test_f);
            snprintf(disk_check_buf, sizeof(disk_check_buf), "[DISK_CHECK] fopen test: SUCCESS (%ld bytes)", sz);
            LOGI("%s", disk_check_buf);
            add_telemetry_log("DISK_CHECK", disk_check_buf);
        } else {
            snprintf(disk_check_buf, sizeof(disk_check_buf), "[DISK_CHECK] fopen test: FAILED (errno %d: %s)", errno, strerror(errno));
            LOGE("%s", disk_check_buf);
            add_telemetry_log("DISK_CHECK", disk_check_buf);
        }
    }

    bool is_arcade_core = (g_core_name.find("FinalBurn") != std::string::npos || g_core_name.find("fbneo") != std::string::npos);
    std::string core_name_lower = g_core_name;
    for (auto &c : core_name_lower) c = (char)tolower(c);
    bool is_neocd_core = (core_name_lower.find("neocd") != std::string::npos);
    bool is_mupen_core = (core_name_lower.find("mupen") != std::string::npos);
    bool is_parallel_n64 = (core_name_lower.find("parallel") != std::string::npos);
    bool is_nds_core = (core_name_lower.find("melon") != std::string::npos || core_name_lower.find("desmume") != std::string::npos || path_ext == ".nds" || path_ext == ".dsi" || path_ext == ".ids");
    bool is_disc_system = (path_ext == ".chd" || path_ext == ".cue" || path_ext == ".ccd" || path_ext == ".iso" || path_ext == ".cso" || path_ext == ".cdi" || path_ext == ".gdi" || path_ext == ".m3u" || path_ext == ".toc" || path_ext == ".pbp");

    // Mupen64Plus-Next sets need_fullpath = false and requires game.data and game.size in memory.
    // ParaLLEl N64, optical disc systems (PSX, Saturn, Dreamcast, NeoGeo CD, PSP), and Arcade ZIPs require fullpath disk loading.
    // NDS cores (melonDS, melonDS DS, DeSmuME) receive BOTH a verified readable game.path AND in-memory game.data/game.size so Slot-1 cartridge is always mounted in BIOS mode.
    bool core_requires_fullpath = !is_mupen_core && !is_nds_core && (
        sys_info.need_fullpath ||
        is_arcade_core ||
        is_neocd_core ||
        is_disc_system ||
        is_parallel_n64 ||
        core_name_lower.find("ppsspp") != std::string::npos ||
        core_name_lower.find("swanstation") != std::string::npos ||
        core_name_lower.find("pcsx") != std::string::npos ||
        core_name_lower.find("flycast") != std::string::npos ||
        core_name_lower.find("reicast") != std::string::npos ||
        core_name_lower.find("yabasanshiro") != std::string::npos ||
        core_name_lower.find("saturn") != std::string::npos ||
        core_name_lower.find("kronos") != std::string::npos ||
        core_name_lower.find("yabause") != std::string::npos
    );

    // Prepare only the BIOS/directories relevant to the active system/core to avoid redundant multi-system file I/O
    bool is_saturn_core = (core_name_lower.find("yabasanshiro") != std::string::npos ||
                           core_name_lower.find("saturn") != std::string::npos ||
                           core_name_lower.find("kronos") != std::string::npos ||
                           core_name_lower.find("yabause") != std::string::npos ||
                           g_active_system_tag == "SATURN" || g_active_system_tag == "SS");
    bool is_dreamcast_core = (core_name_lower.find("flycast") != std::string::npos ||
                              core_name_lower.find("reicast") != std::string::npos ||
                              g_active_system_tag == "DREAMCAST" || g_active_system_tag == "DC" ||
                              g_active_system_tag == "NAOMI" || g_active_system_tag == "NAOMI2" ||
                              g_active_system_tag == "ATOMISWAVE");
    bool is_3ds_core = (core_name_lower.find("citra") != std::string::npos ||
                        g_active_system_tag == "3DS" || g_active_system_tag == "N3DS");

    if (is_saturn_core) {
        ensure_saturn_bios_mirrored();
    } else if (is_dreamcast_core) {
        ensure_dreamcast_bios_mirrored();
    } else if (is_nds_core) {
        ensure_nds_bios_prepared();
    } else if (is_3ds_core) {
        ensure_3ds_nand_language_prepared(nullptr);
    } else if (is_arcade_core || is_neocd_core || g_active_system_tag == "NEOGEO" || g_active_system_tag == "NEOGEOCD" || g_active_system_tag == "NEOCD") {
        ensure_neogeo_bios_mirrored();
    } else if (is_mupen_core || is_parallel_n64 || g_active_system_tag == "N64") {
        ensure_n64_dirs();
    }

    // If HW render was already requested during retro_init, ensure EGL context is bound on this thread before load_game
    if (g_hw_render_enabled && g_egl_display != EGL_NO_DISPLAY && g_egl_context != EGL_NO_CONTEXT) {
        EGLSurface active_surf = (g_egl_surface != EGL_NO_SURFACE) ? g_egl_surface : g_pbuffer_surface;
        if (active_surf != EGL_NO_SURFACE) {
            eglMakeCurrent(g_egl_display, active_surf, active_surf, g_egl_context);
        }
    }

    std::vector<uint8_t> fallback_file_bytes;
    bool is_fbneo_neocdz_disc = is_arcade_core && (path_ext == ".cue" || path_ext == ".ccd") && g_core.load_game_special != nullptr && g_fbneo_neocdz_subsystem_id >= 0;

    if (bytes == nullptr || size == 0) {
        if ((!core_requires_fullpath || is_nds_core) && game.path != nullptr && strlen(game.path) > 0) {
            FILE* f = fopen(game.path, "rb");
            if (f) {
                fseek(f, 0, SEEK_END);
                long fsize = ftell(f);
                fseek(f, 0, SEEK_SET);
                if (fsize > 0 && fsize < 256 * 1024 * 1024) {
                    fallback_file_bytes.resize(fsize);
                    size_t read_count = fread(fallback_file_bytes.data(), 1, fsize, f);
                    if (read_count == (size_t)fsize) {
                        game.data = fallback_file_bytes.data();
                        game.size = (size_t)fsize;
                        LOGI("[LOAD_GAME] Loaded %zu cartridge bytes from disk into memory for core load_game: %s", (size_t)fsize, game.path);
                    }
                }
                fclose(f);
            }
        } else {
            game.data = nullptr;
            game.size = 0;
            LOGI("[LOAD_GAME] Loading game purely by real disk path: %s", game.path);
        }

        g_last_phase.store("BEFORE_CORE_LOAD_GAME", std::memory_order_relaxed);
        try {
            if (is_fbneo_neocdz_disc) {
                LOGI("[LOAD_GAME] Launching Neo Geo CD disc via FBNeo subsystem 'neocdz' (id=%d): %s", g_fbneo_neocdz_subsystem_id, game.path);
                success = g_core.load_game_special((unsigned)g_fbneo_neocdz_subsystem_id, &game, 1);
            }
            if (!success) {
                success = g_core.load_game(&game);
            }
        } catch (...) {
            LOGE("Native exception caught during retro_load_game via disk path");
            success = false;
        }
    } else {
        // In-memory loading with buffer
        if (core_requires_fullpath && use_direct_path && !is_nds_core) {
            game.data = nullptr;
            game.size = 0;
            LOGI("[LOAD_GAME] Core enforces fullpath disk loading. Setting game.data = NULL and passing: %s", game.path);
        } else {
            game.data = bytes;
            game.size = (size_t)size;
            LOGI("[LOAD_GAME] Loading game with memory buffer (%zu bytes) + path: %s", (size_t)size, game.path);
        }
        g_last_phase.store("BEFORE_CORE_LOAD_GAME", std::memory_order_relaxed);
        try {
            if (is_fbneo_neocdz_disc) {
                LOGI("[LOAD_GAME] Launching Neo Geo CD disc via FBNeo subsystem 'neocdz' (id=%d): %s", g_fbneo_neocdz_subsystem_id, game.path);
                success = g_core.load_game_special((unsigned)g_fbneo_neocdz_subsystem_id, &game, 1);
            }
            if (!success) {
                success = g_core.load_game(&game);
            }
        } catch (...) {
            LOGE("Native exception caught during retro_load_game via memory");
            success = false;
        }
    }
    g_last_phase.store("AFTER_CORE_LOAD_GAME", std::memory_order_relaxed);
    g_game_loaded = success;
    bool is_dolphin_load = is_dolphin_core_active();
    g_dolphin_loaded_needs_run = (success && is_dolphin_load);
    if (!success && is_dolphin_load && g_core.unload_game != nullptr) {
        add_telemetry_log("CORE", "Dolphin: retro_load_game devolvió false, limpiando estado parcial...");
        run_with_crash_guard("nativeLoadGame(dolphin failed): core.unload_game", []() {
            g_core.unload_game();
        }, /*reinstall_handlers=*/false);
        install_fatal_signal_handlers(true);
    }
    g_reset_fps_timer.store(true, std::memory_order_relaxed);
    g_last_core_run_ms = 0.0f;

    if (success && is_3ds_core) {
        ensure_3ds_nand_language_prepared(g_core.handle);
    }

    // Ensure OpenGL ES 3.0 Hardware Acceleration context is active for NDS cores
    if (success && is_nds_core && !g_hw_render_enabled) {
        unsigned scale = (g_core_resolution_scale >= 1) ? (unsigned)g_core_resolution_scale : 1;
        if (init_egl_context(RETRO_HW_CONTEXT_OPENGL_ES, 3, 0)) {
            setup_hw_framebuffer(256 * scale, 384 * scale);
            if (g_hw_render_cb.context_reset != nullptr) {
                g_hw_render_enabled = true;
            }
            g_hw_context_initialized = true;
            g_osd_is_hw_render.store(true, std::memory_order_relaxed);
            LOGI("[HW_RENDER] OpenGL ES 3.0 Pbuffer hardware acceleration context activated for NDS.");
            add_telemetry_log("HW_RENDER", "Aceleración gráfica OpenGL ES 3.0 activada para Nintendo DS.");
        }
    }

    if (success && g_core.set_controller_port_device) {
        try {
            g_core.set_controller_port_device(0, RETRO_DEVICE_JOYPAD);
        } catch (...) {
            LOGE("Exception in set_controller_port_device");
        }
    }

    if (success && g_core.get_system_av_info) {
        struct retro_system_av_info av_info;
        memset(&av_info, 0, sizeof(av_info));
        try {
            g_core.get_system_av_info(&av_info);
            if (av_info.geometry.base_width > 0 && av_info.geometry.base_height > 0) {
                g_current_width = av_info.geometry.base_width;
                g_current_height = av_info.geometry.base_height;
            }
            if (av_info.geometry.aspect_ratio > 0.05f) {
                g_core_aspect_ratio.store(av_info.geometry.aspect_ratio, std::memory_order_relaxed);
            }
            if (av_info.timing.sample_rate > 0) {
                g_audio_sample_rate = (int)av_info.timing.sample_rate;
            }
            if (av_info.timing.fps > 15.0 && av_info.timing.fps <= 60.05) {
                g_target_fps = av_info.timing.fps;
            } else {
                g_target_fps = 60.0;
            }
            LOGI("AV Info: %ux%u (max %ux%u) @ %f Hz sample_rate, %f FPS",
                 g_current_width, g_current_height,
                 av_info.geometry.max_width, av_info.geometry.max_height,
                 av_info.timing.sample_rate, g_target_fps);
        } catch (...) {
            LOGE("Exception getting system av info");
        }
    }

    // Call context_reset() safely AFTER load_game and get_system_av_info succeed
    if (success && g_hw_render_enabled && g_hw_render_cb.context_reset) {
        LOGI("[HW_RENDER] Game loaded successfully. Invoking context_reset() of core...");
        add_telemetry_log("HW_RENDER", "Invocando context_reset() del núcleo...");

        // Ensure real ANativeWindow is bound if present (and not a dual-screen offscreen system like 3DS/NDS)
        {
            std::lock_guard<std::mutex> slock(g_surface_mutex);
            ANativeWindow* target_pending = g_surface_valid.load(std::memory_order_acquire) ? g_pending_window : nullptr;
            if (g_surface_dirty || g_native_window != target_pending) {
                g_surface_dirty = false;
                if (g_egl_surface != EGL_NO_SURFACE && g_egl_surface != g_pbuffer_surface) {
                    if (g_pbuffer_surface != EGL_NO_SURFACE) {
                        eglMakeCurrent(g_egl_display, g_pbuffer_surface, g_pbuffer_surface, g_egl_context);
                    } else {
                        eglMakeCurrent(g_egl_display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
                    }
                    eglDestroySurface(g_egl_display, g_egl_surface);
                    g_egl_surface = EGL_NO_SURFACE;
                }
                if (g_native_window != target_pending) {
                    if (target_pending != nullptr) {
                        ANativeWindow_acquire(target_pending);
                    }
                    if (g_native_window != nullptr) {
                        ANativeWindow_release(g_native_window);
                    }
                    g_native_window = target_pending;
                }
                if (g_native_window != nullptr && g_egl_config != nullptr && !is_dual_screen_offscreen_system()) {
                    EGLint visual_id = 0;
                    if (eglGetConfigAttrib(g_egl_display, g_egl_config, EGL_NATIVE_VISUAL_ID, &visual_id) && visual_id > 0) {
                        ANativeWindow_setBuffersGeometry(g_native_window, 0, 0, visual_id);
                    }
                    g_egl_surface = eglCreateWindowSurface(g_egl_display, g_egl_config, g_native_window, nullptr);
                    if (g_egl_surface != EGL_NO_SURFACE) {
                        LOGI("[HW_RENDER] Window surface attached before context_reset (%p).", g_egl_surface);
                        add_telemetry_log("HW_RENDER", "Window surface vinculada antes de context_reset()");
                    } else {
                        g_egl_surface = g_pbuffer_surface;
                    }
                } else {
                    g_egl_surface = g_pbuffer_surface;
                }
            }
        }

        EGLSurface active_surf = (g_egl_surface != EGL_NO_SURFACE) ? g_egl_surface : g_pbuffer_surface;
        if (g_egl_display != EGL_NO_DISPLAY && g_egl_context != EGL_NO_CONTEXT && active_surf != EGL_NO_SURFACE) {
            eglMakeCurrent(g_egl_display, active_surf, active_surf, g_egl_context);
            unsigned fbo_w = (g_current_width >= 640) ? g_current_width : 640;
            unsigned fbo_h = (g_current_height >= 480) ? g_current_height : 480;
            if (g_core_resolution_scale > 1 && fbo_w <= 704 && fbo_h <= 576) {
                fbo_w *= (unsigned)g_core_resolution_scale;
                fbo_h *= (unsigned)g_core_resolution_scale;
            }
            setup_hw_framebuffer(fbo_w, fbo_h);
        }
        while (glGetError() != GL_NO_ERROR) {}
        g_last_phase.store("BEFORE_CONTEXT_RESET", std::memory_order_relaxed);
        try {
            g_hw_render_cb.context_reset();
            LOGI("[HW_RENDER] context_reset() completed successfully.");
            add_telemetry_log("HW_RENDER", "context_reset() finalizado exitosamente.");
        } catch (...) {
            LOGE("[HW_RENDER] Exception in context_reset()");
            add_telemetry_log("HW_RENDER ERROR", "Excepción en context_reset()");
        }
        g_last_phase.store("AFTER_CONTEXT_RESET", std::memory_order_relaxed);
    }
    // Set variables dirty flag to false so core does not unnecessarily re-evaluate all options every early frame
    g_variables_dirty.store(false, std::memory_order_relaxed);
    g_hw_run_frame_count = 0;
    g_total_frames_executed.store(0, std::memory_order_relaxed);
    g_last_phase.store("GAME_LOADED", std::memory_order_relaxed);

    std::string rom_path_lower = g_current_rom_path;
    for (auto &c : rom_path_lower) c = (char)tolower(c);
    g_is_neogeocd_session = is_neocd_core || is_fbneo_neocdz_disc ||
                            g_active_system_tag == "NEOGEOCD" || g_active_system_tag == "NEOCD" ||
                            rom_path_lower.find("/neogeocd/") != std::string::npos ||
                            rom_path_lower.find("/neocd/") != std::string::npos;
    g_is_neogeo_mvs_session = !g_is_neogeocd_session && is_arcade_core && (
                            g_active_system_tag == "NEOGEO" ||
                            g_active_system_tag == "NEO_GEO" ||
                            g_active_system_tag == "NEO-GEO" ||
                            g_active_system_tag == "MVS" ||
                            g_active_system_tag == "AES" ||
                            rom_path_lower.find("/neogeo/") != std::string::npos ||
                            rom_path_lower.find("/neo_geo/") != std::string::npos ||
                            rom_path_lower.find("/neo-geo/") != std::string::npos ||
                            rom_path_lower.find("/aes/") != std::string::npos ||
                            rom_path_lower.find("/mvs/") != std::string::npos);
    g_neogeo_bios_intro_skipped = false;

    // If Fast Boot (g_skip_bios) is enabled for SNK Neo Geo or SNK Neo Geo CD, fast-forward through both POST and BIOS boot animation
    if (success && g_skip_bios && !g_hw_render_enabled && g_core.run != nullptr &&
        (g_is_neogeo_mvs_session || g_is_neogeocd_session)) {
        int preroll_frames = g_is_neogeocd_session ? 310 : 445;
        uint32_t saved_joypad = g_joypad_mask;
        auto preroll_start = std::chrono::steady_clock::now();
        LOGI("[FASTBOOT_NEOGEO] Running %d fast-boot BIOS skip frames (is_neocd=%d)", preroll_frames, g_is_neogeocd_session ? 1 : 0);
        add_telemetry_log("FASTBOOT", g_is_neogeocd_session
            ? "Saltando intro de BIOS de SNK Neo Geo CD (Fast Boot activo)..."
            : "Saltando intro de BIOS de SNK Neo Geo MVS/AES (Fast Boot activo)...");
        try {
            for (int f = 0; f < preroll_frames; ++f) {
                g_in_bios_fastboot_preroll = (f < preroll_frames - 1);
                if (g_is_neogeocd_session) {
                    // Pulse START during Neo Geo CD BIOS splash so it exits immediately into IPL.TXT disc boot
                    if ((f >= 85 && f <= 92) || (f >= 140 && f <= 147) || (f >= 195 && f <= 202)) {
                        g_joypad_mask = (1U << RETRO_DEVICE_ID_JOYPAD_START);
                    } else {
                        g_joypad_mask = 0;
                    }
                } else {
                    g_joypad_mask = 0;
                }
                g_core.run();
                auto elapsed_ms = std::chrono::duration_cast<std::chrono::milliseconds>(
                    std::chrono::steady_clock::now() - preroll_start).count();
                if (elapsed_ms > 1600 && f >= 190) {
                    // Render one final visible frame before breaking
                    g_in_bios_fastboot_preroll = false;
                    g_joypad_mask = 0;
                    g_core.run();
                    break;
                }
            }
        } catch (...) {
            LOGE("[FASTBOOT_NEOGEO] Exception during BIOS fast-boot preroll");
        }
        g_in_bios_fastboot_preroll = false;
        g_joypad_mask = saved_joypad;
        g_neogeo_bios_intro_skipped = true;
        {
            std::lock_guard<std::mutex> alock(g_audio_mutex);
            g_audio_buffer.clear();
        }
        g_reset_fps_timer.store(true, std::memory_order_relaxed);
    } else if (success && !g_skip_bios && !g_hw_render_enabled && g_core.run != nullptr && g_is_neogeo_mvs_session) {
        // When Normal Boot (!g_skip_bios) is active on SNK Neo Geo MVS, pre-roll the initial ~178 frames
        // of hardware RAM/VRAM/Calendar self-test (grey flash + bright green screen filled with zeros)
        // so the emulator opens directly at the clean SNK NEO-GEO MAX 330 MEGA boot animation & jingle!
        int post_preroll_frames = 178;
        uint32_t saved_joypad = g_joypad_mask;
        g_joypad_mask = 0;
        auto post_start = std::chrono::steady_clock::now();
        LOGI("[NEOGEO_POST_SKIP] Pre-rolling %d MVS hardware self-test frames to eliminate green/zero boot flash", post_preroll_frames);
        try {
            for (int f = 0; f < post_preroll_frames; ++f) {
                g_in_bios_fastboot_preroll = (f < post_preroll_frames - 1);
                g_core.run();
                auto elapsed_ms = std::chrono::duration_cast<std::chrono::milliseconds>(
                    std::chrono::steady_clock::now() - post_start).count();
                if (elapsed_ms > 1400 && f >= 140) {
                    g_in_bios_fastboot_preroll = false;
                    g_core.run();
                    break;
                }
            }
        } catch (...) {
            LOGE("[NEOGEO_POST_SKIP] Exception during MVS POST self-test preroll");
        }
        g_in_bios_fastboot_preroll = false;
        g_joypad_mask = saved_joypad;
        {
            std::lock_guard<std::mutex> alock(g_audio_mutex);
            g_audio_buffer.clear();
        }
        g_reset_fps_timer.store(true, std::memory_order_relaxed);
    }

    // Fast-forward the initial blank black hardware self-test frames of Sega Saturn real BIOS (~90 frames / ~1.5s of dead black screen)
    // so the 3D crystal Sega Saturn boot animation starts immediately upon entering the game screen!
    if (success && is_saturn_core && g_has_saturn_real_bios && !g_skip_bios && g_core.run != nullptr) {
        auto saturn_preroll_start = std::chrono::steady_clock::now();
        int saturn_preroll_frames = 90;
        LOGI("[SATURN_BOOT] Pre-rolling %d initial blank self-test frames for instant Saturn BIOS animation...", saturn_preroll_frames);
        try {
            for (int f = 0; f < saturn_preroll_frames; ++f) {
                g_in_bios_fastboot_preroll = (f < saturn_preroll_frames - 1);
                g_core.run();
                auto elapsed_ms = std::chrono::duration_cast<std::chrono::milliseconds>(
                    std::chrono::steady_clock::now() - saturn_preroll_start).count();
                if (elapsed_ms > 280 && f >= 20) {
                    g_in_bios_fastboot_preroll = false;
                    g_core.run();
                    break;
                }
            }
        } catch (...) {
            LOGE("[SATURN_BOOT] Exception during Saturn BIOS initial blank frame preroll");
        }
        g_in_bios_fastboot_preroll = false;
        {
            std::lock_guard<std::mutex> alock(g_audio_mutex);
            g_audio_buffer.clear();
        }
        g_reset_fps_timer.store(true, std::memory_order_relaxed);
    }

    if (bytes) {
        env->ReleaseByteArrayElements(romData, bytes, JNI_ABORT);
    }
    if (c_path) {
        env->ReleaseStringUTFChars(romPath, c_path);
    }

    LOGI("Game loaded into Libretro core: %s", success ? "SUCCESS" : "FAILED");
    char buf[512];
    snprintf(buf, sizeof(buf), "ROM load in '%s': %s (%d bytes) | Path: %s | Direct: %s", 
             g_core_name.c_str(), 
             success ? "SUCCESS" : "FAILED", 
             (int)size, 
             game.path ? game.path : "NULL",
             use_direct_path ? "YES" : "NO");
    add_telemetry_log("GAME", buf);

    if (g_hw_render_enabled && g_egl_display != EGL_NO_DISPLAY && g_egl_context != EGL_NO_CONTEXT) {
        LOGI("[EGL] Contexto GLES activo y preparado en hilo de emulación.");
        add_telemetry_log("EGL", "Contexto GLES activo y preparado en hilo de emulación.");
    }

    return success ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeRunFrame(JNIEnv *env, jobject thiz) {
    if (g_stopping_emulation.load(std::memory_order_acquire)) return;
    std::lock_guard<std::recursive_mutex> lock(g_core_mutex);
    if (g_stopping_emulation.load(std::memory_order_acquire) || !g_game_loaded || !g_core_loaded || !g_core.run) return;

    if (g_hw_render_enabled) {
        if (g_egl_display == EGL_NO_DISPLAY || g_egl_context == EGL_NO_CONTEXT) return;

        // Handle any pending ANativeWindow surface change on the emulation thread
        {
            std::lock_guard<std::mutex> slock(g_surface_mutex);
            ANativeWindow* target_pending = g_surface_valid.load(std::memory_order_acquire) ? g_pending_window : nullptr;
            if (g_surface_dirty || g_native_window != target_pending) {
                g_surface_dirty = false;
                if (g_native_window != target_pending ||
                    (target_pending != nullptr && (g_egl_surface == EGL_NO_SURFACE || g_egl_surface == g_pbuffer_surface) && !is_dual_screen_offscreen_system())) {
                    if (g_egl_surface != EGL_NO_SURFACE && g_egl_surface != g_pbuffer_surface) {
                        if (g_pbuffer_surface != EGL_NO_SURFACE) {
                            eglMakeCurrent(g_egl_display, g_pbuffer_surface, g_pbuffer_surface, g_egl_context);
                        } else {
                            eglMakeCurrent(g_egl_display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
                        }
                        eglDestroySurface(g_egl_display, g_egl_surface);
                        g_egl_surface = EGL_NO_SURFACE;
                    }
                    if (g_native_window != target_pending) {
                        if (target_pending != nullptr) {
                            ANativeWindow_acquire(target_pending);
                        }
                        if (g_native_window != nullptr) {
                            ANativeWindow_release(g_native_window);
                        }
                        g_native_window = target_pending;
                    }
                    if (g_native_window != nullptr && g_egl_config != nullptr && !is_dual_screen_offscreen_system()) {
                        EGLint visual_id = 0;
                        if (eglGetConfigAttrib(g_egl_display, g_egl_config, EGL_NATIVE_VISUAL_ID, &visual_id) && visual_id > 0) {
                            ANativeWindow_setBuffersGeometry(g_native_window, 0, 0, visual_id);
                        }
                        g_egl_surface = eglCreateWindowSurface(g_egl_display, g_egl_config, g_native_window, nullptr);
                        if (g_egl_surface != EGL_NO_SURFACE) {
                            LOGI("[HW_SURFACE] Window surface vinculada en hilo de emulación (%p).", g_egl_surface);
                            add_telemetry_log("EGL", "Window surface vinculada en hilo de emulación.");
                        } else {
                            LOGE("[HW_SURFACE] eglCreateWindowSurface falló con error 0x%x, usando Pbuffer.", eglGetError());
                            g_egl_surface = g_pbuffer_surface;
                        }
                    } else {
                        g_egl_surface = g_pbuffer_surface;
                    }
                }
            }
        }

        // Use active window surface if available, otherwise fallback to offscreen Pbuffer surface
        EGLSurface active_surf = (g_egl_surface != EGL_NO_SURFACE) ? g_egl_surface : g_pbuffer_surface;
        if (active_surf == EGL_NO_SURFACE) {
            return;
        }

        if (eglGetCurrentContext() != g_egl_context || eglGetCurrentSurface(EGL_DRAW) != active_surf) {
            if (!eglMakeCurrent(g_egl_display, active_surf, active_surf, g_egl_context)) {
                LOGE("[EGL] eglMakeCurrent en nativeRunFrame falló con error 0x%x", eglGetError());
                return;
            }
            eglSwapInterval(g_egl_display, 0);
        }

        if (g_hw_fbo != 0) {
            GLint cur_draw_fbo = 0;
            glGetIntegerv(GL_DRAW_FRAMEBUFFER_BINDING, &cur_draw_fbo);
            if (cur_draw_fbo == 0) {
                glBindFramebuffer(GL_FRAMEBUFFER, g_hw_fbo);
                glViewport(0, 0, g_hw_fbo_width, g_hw_fbo_height);
            }
        }
    }

    g_last_phase.store("BEFORE_CORE_RUN", std::memory_order_relaxed);
    if (g_hw_run_frame_count < 20) {
        char f_log[128];
        snprintf(f_log, sizeof(f_log), "FRAME_START #%" PRIu64 " (HW=%d, ctx=%p, surf=%p, FBO=%u)",
                 g_hw_run_frame_count, g_hw_render_enabled ? 1 : 0, g_egl_context, g_egl_surface, g_hw_fbo);
        LOGI("[FRAME_TRACE] %s", f_log);
        add_telemetry_log("FRAME_TRACE", f_log);
    }

    auto run_start = std::chrono::high_resolution_clock::now();
    try {
        g_last_phase.store("INSIDE_CORE_RUN", std::memory_order_relaxed);

        // Allow skipping Neo Geo / Neo Geo CD BIOS intro interactively by pressing START, A, or B during the boot splash
        uint64_t cur_frames = g_total_frames_executed.load(std::memory_order_relaxed);
        uint64_t max_intro_frames = g_is_neogeocd_session ? 315ULL : 280ULL;
        if (!g_hw_render_enabled && !g_neogeo_bios_intro_skipped &&
            (g_is_neogeo_mvs_session || g_is_neogeocd_session) &&
            cur_frames >= 12ULL && cur_frames < max_intro_frames) {
            uint32_t skip_buttons = (1U << RETRO_DEVICE_ID_JOYPAD_START) |
                                    (1U << RETRO_DEVICE_ID_JOYPAD_A) |
                                    (1U << RETRO_DEVICE_ID_JOYPAD_B);
            if ((g_joypad_mask & skip_buttons) != 0) {
                g_neogeo_bios_intro_skipped = true;
                int remaining = (int)(max_intro_frames - cur_frames);
                uint32_t saved_mask = g_joypad_mask;
                auto skip_start = std::chrono::steady_clock::now();
                LOGI("[NEOGEO_SKIP_INTRO] User pressed button during BIOS intro at frame %" PRIu64 "; skipping %d remaining intro frames", cur_frames, remaining);
                add_telemetry_log("FASTBOOT", "Intro de BIOS Neo Geo omitida manualmente por el usuario.");
                for (int i = 0; i < remaining; ++i) {
                    g_in_bios_fastboot_preroll = (i < remaining - 1);
                    if (g_is_neogeocd_session) {
                        g_joypad_mask = (i < 8 || (i >= 45 && i < 53)) ? (1U << RETRO_DEVICE_ID_JOYPAD_START) : 0;
                    } else {
                        g_joypad_mask = 0;
                    }
                    g_core.run();
                    auto elapsed_ms = std::chrono::duration_cast<std::chrono::milliseconds>(
                        std::chrono::steady_clock::now() - skip_start).count();
                    if (elapsed_ms > 450 && i >= 30) {
                        g_in_bios_fastboot_preroll = false;
                        g_joypad_mask = 0;
                        g_core.run();
                        break;
                    }
                }
                g_in_bios_fastboot_preroll = false;
                g_joypad_mask = saved_mask;
                {
                    std::lock_guard<std::mutex> alock(g_audio_mutex);
                    g_audio_buffer.clear();
                }
                g_total_frames_executed.store(max_intro_frames, std::memory_order_relaxed);
                g_reset_fps_timer.store(true, std::memory_order_relaxed);
            } else {
                g_core.run();
            }
        } else {
            g_core.run();
        }
        g_dolphin_loaded_needs_run = false;
        g_last_phase.store("AFTER_CORE_RUN", std::memory_order_relaxed);
        ra_do_frame_locked();
    } catch (...) {
        g_dolphin_loaded_needs_run = false;
        g_in_bios_fastboot_preroll = false;
        LOGE("[CORE] Excepción capturada en frame nativo");
        add_telemetry_log("CORE ERROR", "Excepción capturada en frame nativo");
    }
    if (!g_pointer_pressed) {
        int hold = g_pointer_hold_frames.load(std::memory_order_relaxed);
        if (hold > 0) {
            g_pointer_hold_frames.store(hold - 1, std::memory_order_relaxed);
        }
    }
    auto run_end = std::chrono::high_resolution_clock::now();

    if (g_hw_run_frame_count < 20) {
        char f_done[128];
        snprintf(f_done, sizeof(f_done), "FRAME_END #%" PRIu64 " finalizado correctamente", g_hw_run_frame_count);
        LOGI("[FRAME_TRACE] %s", f_done);
        add_telemetry_log("FRAME_TRACE", f_done);
    }
    g_hw_run_frame_count++;

    float duracion_ms = std::chrono::duration<float, std::milli>(run_end - run_start).count();
    g_last_core_run_ms = duracion_ms;
    float target_frame_ms = (g_target_fps > 10.0) ? (1000.0f / (float)g_target_fps) : 16.666f;
    if (target_frame_ms <= 0.0f) target_frame_ms = 16.666f;
    float load_pct = (duracion_ms / target_frame_ms) * 100.0f;
    if (load_pct < 0.0f) load_pct = 0.0f;
    g_osd_core_load_pct.store(load_pct, std::memory_order_relaxed);

    // Accurate OSD FPS and Frame Time smoothing (smooths frame duration dt_ms first to avoid reciprocal Jensen bias)
    static auto s_last_run_frame_time = std::chrono::steady_clock::now();
    static float s_smoothed_dt_ms = 16.666f;
    if (g_reset_fps_timer.exchange(false, std::memory_order_relaxed)) {
        s_last_run_frame_time = run_end;
        s_smoothed_dt_ms = target_frame_ms;
        float init_fps = 1000.0f / s_smoothed_dt_ms;
        g_osd_fps.store(init_fps, std::memory_order_relaxed);
        g_osd_frame_time_ms.store(s_smoothed_dt_ms, std::memory_order_relaxed);
    } else {
        float dt_ms = std::chrono::duration<float, std::milli>(run_end - s_last_run_frame_time).count();
        s_last_run_frame_time = run_end;
        if (dt_ms > 1.0f && dt_ms < 500.0f) {
            s_smoothed_dt_ms = s_smoothed_dt_ms * 0.88f + dt_ms * 0.12f;
            float smoothed_fps = 1000.0f / s_smoothed_dt_ms;
            g_osd_frame_time_ms.store(s_smoothed_dt_ms, std::memory_order_relaxed);
            g_osd_fps.store(smoothed_fps, std::memory_order_relaxed);
        }
    }

    uint64_t total_f = g_total_frames_executed.fetch_add(1, std::memory_order_relaxed) + 1;
    if (total_f % 120 == 0) {
        char hb[128];
        snprintf(hb, sizeof(hb), "FRAME_HEARTBEAT #%" PRIu64 " (FPS=%.1f, CoreLoad=%.1f%%)",
                 total_f, g_osd_fps.load(std::memory_order_relaxed), load_pct);
        LOGI("[FRAME_HEARTBEAT] %s", hb);
        add_telemetry_log("FRAME_HEARTBEAT", hb);
    }
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeSetSurface(JNIEnv *env, jobject thiz, jobject surface) {
    std::lock_guard<std::mutex> slock(g_surface_mutex);
    LOGI("[SURFACE] nativeSetSurface llamado | Hilo UI | Surface=%p", surface);

    if (surface != nullptr) {
        ANativeWindow* new_win = ANativeWindow_fromSurface(env, surface);
        if (new_win != nullptr) {
            if (new_win == g_pending_window) {
                ANativeWindow_release(new_win);
                g_surface_valid.store(true, std::memory_order_release);
                LOGI("[SURFACE] Misma ANativeWindow ya en cola pendiente, omitiendo recreación.");
                return;
            }
            ANativeWindow* old_pending = g_pending_window;
            g_pending_window = new_win;
            if (old_pending != nullptr) {
                ANativeWindow_release(old_pending);
            }
            g_surface_valid.store(true, std::memory_order_release);
            int32_t w = ANativeWindow_getWidth(g_pending_window);
            int32_t h = ANativeWindow_getHeight(g_pending_window);
            int32_t fmt = ANativeWindow_getFormat(g_pending_window);
            LOGI("[SURFACE] ANativeWindow obtenido: %p | Dimensiones: %dx%d | Formato: %d", g_pending_window, w, h, fmt);

            char surf_log[256];
            snprintf(surf_log, sizeof(surf_log), "ANativeWindow listo: %p (%dx%d, fmt=%d)", g_pending_window, w, h, fmt);
            add_telemetry_log("HW_SURFACE", surf_log);
            g_surface_dirty = true;
        }
    } else {
        g_surface_valid.store(false, std::memory_order_release);
        ANativeWindow* old_pending = g_pending_window;
        g_pending_window = nullptr;
        if (old_pending != nullptr) {
            ANativeWindow_release(old_pending);
        }
        LOGI("[SURFACE] Superficie liberada (NULL)");
        add_telemetry_log("HW_SURFACE", "Superficie de ventana de Android liberada (NULL).");
        g_surface_dirty = true;
    }
}

JNIEXPORT jboolean JNICALL
Java_com_example_NativeLibretro_nativeIsHwRenderActive(JNIEnv *env, jobject thiz) {
    return g_hw_render_enabled ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_com_example_NativeLibretro_nativeHasSurface(JNIEnv *env, jobject thiz) {
    std::lock_guard<std::mutex> slock(g_surface_mutex);
    if (is_dual_screen_offscreen_system()) {
        return JNI_FALSE;
    }
    return (g_pending_window != nullptr && g_surface_valid.load(std::memory_order_acquire)) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeReset(JNIEnv *env, jobject thiz) {
    std::lock_guard<std::recursive_mutex> lock(g_core_mutex);
    if (g_core_loaded && g_game_loaded && g_core.reset) {
        try {
            g_core.reset();
            g_total_frames_executed.store(0, std::memory_order_relaxed);
            g_neogeo_bios_intro_skipped = false;
            if (!g_hw_render_enabled && g_core.run != nullptr && g_is_neogeo_mvs_session) {
                int preroll = g_skip_bios ? 445 : 178;
                uint32_t saved_joypad = g_joypad_mask;
                g_joypad_mask = 0;
                auto start_t = std::chrono::steady_clock::now();
                for (int f = 0; f < preroll; ++f) {
                    g_in_bios_fastboot_preroll = (f < preroll - 1);
                    g_core.run();
                    auto elapsed_ms = std::chrono::duration_cast<std::chrono::milliseconds>(
                        std::chrono::steady_clock::now() - start_t).count();
                    if (elapsed_ms > 1400 && f >= 140) {
                        g_in_bios_fastboot_preroll = false;
                        g_core.run();
                        break;
                    }
                }
                g_in_bios_fastboot_preroll = false;
                g_joypad_mask = saved_joypad;
                if (g_skip_bios) g_neogeo_bios_intro_skipped = true;
                std::lock_guard<std::mutex> alock(g_audio_mutex);
                g_audio_buffer.clear();
            }
        } catch (...) {
            g_in_bios_fastboot_preroll = false;
            LOGE("Native exception in retro_reset");
        }
        add_telemetry_log("CORE", "Core reset triggered safely.");
        ra_on_reset();
    } else {
        add_telemetry_log("CORE", "Reset skipped (no game currently running).");
    }
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeUnloadGame(JNIEnv *env, jobject thiz) {
    std::lock_guard<std::recursive_mutex> lock(g_core_mutex);
    g_is_gameboy = false;
    bool was_loaded = g_game_loaded;
    g_game_loaded = false;

    bool is_dolphin = is_dolphin_core_active();
    if (is_dolphin) {
        teardown_dolphin_game_safely(was_loaded);
    } else {
        // Ensure EGL context is current on a safe offscreen Pbuffer surface during unload
        // so Adreno/Mali drivers never stall waiting on a detaching SurfaceView ANativeWindow.
        if (g_hw_render_enabled && g_egl_display != EGL_NO_DISPLAY && g_egl_context != EGL_NO_CONTEXT) {
            bind_safe_teardown_egl_surface();
        }

        // Destroy GL HW render context BEFORE retro_unload_game while core VIDCore is still valid!
        if (was_loaded && g_hw_render_cb.context_destroy) {
            run_with_crash_guard("nativeUnloadGame: hw_render_cb.context_destroy", []() {
                g_hw_render_cb.context_destroy();
            });
            g_hw_render_cb.context_destroy = nullptr;
        }

        if (g_core_loaded && g_core.unload_game && was_loaded) {
            run_with_crash_guard("nativeUnloadGame: core.unload_game", []() {
                g_core.unload_game();
            });
            sync_nds_firmware_on_unload();
        }
    }
    {
        std::lock_guard<std::mutex> alock(g_audio_mutex);
        g_audio_buffer.clear();
    }
    {
        std::lock_guard<std::mutex> vlock(g_video_mutex);
        g_video_frame.clear();
        g_raw_frame_luminance.clear();
        g_is_color_pixel.clear();
        g_current_width = 0;
        g_current_height = 0;
        g_new_frame_available = false;
    }
    clear_rewind_buffer_locked();
    ra_on_unload_game_or_core();
    add_telemetry_log("GAME", "Game unloaded and audio buffer flushed.");
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeUnloadCore(JNIEnv *env, jobject thiz) {
    unload_dynamic_core();
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeSetSaturnLanguage(JNIEnv *env, jobject thiz, jstring lang) {
    if (!lang) return;
    const char *c_lang = env->GetStringUTFChars(lang, nullptr);
    if (c_lang) {
        g_saturn_language = c_lang;
        g_variables_dirty.store(true, std::memory_order_relaxed);
        env->ReleaseStringUTFChars(lang, c_lang);
        LOGI("NativeLibretro: Sega Saturn system language set to: %s", g_saturn_language.c_str());
        char buf[128];
        snprintf(buf, sizeof(buf), "Sega Saturn language set to: %s", g_saturn_language.c_str());
        add_telemetry_log("SATURN_LANG", buf);
    }
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeSetBiosLanguage(JNIEnv *env, jobject thiz, jstring lang) {
    if (!lang) return;
    const char *c_lang = env->GetStringUTFChars(lang, nullptr);
    if (c_lang) {
        g_bios_language = c_lang;
        std::string l_lower = g_bios_language;
        std::transform(l_lower.begin(), l_lower.end(), l_lower.begin(), ::tolower);
        g_saturn_language = l_lower;
        if (l_lower == "spanish" || l_lower == "es" || l_lower == "castellano") g_dreamcast_language = "Spanish";
        else if (l_lower == "english" || l_lower == "en") g_dreamcast_language = "English";
        else if (l_lower == "french" || l_lower == "fr") g_dreamcast_language = "French";
        else if (l_lower == "german" || l_lower == "de") g_dreamcast_language = "German";
        else if (l_lower == "italian" || l_lower == "it") g_dreamcast_language = "Italian";
        else if (l_lower == "japanese" || l_lower == "ja") g_dreamcast_language = "Japanese";
        g_variables_dirty.store(true, std::memory_order_relaxed);
        env->ReleaseStringUTFChars(lang, c_lang);
        LOGI("NativeLibretro: Global BIOS/System language set to: %s", g_bios_language.c_str());
        char buf[128];
        snprintf(buf, sizeof(buf), "Idioma BIOS/Sistema: %s", g_bios_language.c_str());
        add_telemetry_log("BIOS_LANG", buf);
    }
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeSetDreamcastSettings(JNIEnv *env, jobject thiz, jstring region, jstring lang, jboolean bootToBios) {
    if (region) {
        const char *c_reg = env->GetStringUTFChars(region, nullptr);
        if (c_reg) {
            g_dreamcast_region = c_reg;
            env->ReleaseStringUTFChars(region, c_reg);
        }
    }
    if (lang) {
        const char *c_lang = env->GetStringUTFChars(lang, nullptr);
        if (c_lang) {
            g_dreamcast_language = c_lang;
            env->ReleaseStringUTFChars(lang, c_lang);
        }
    }
    g_dreamcast_boot_to_bios = (bootToBios == JNI_TRUE);
    g_variables_dirty.store(true, std::memory_order_relaxed);

    LOGI("NativeLibretro: Dreamcast settings set to: region=%s, lang=%s, bootToBios=%s",
         g_dreamcast_region.c_str(), g_dreamcast_language.c_str(), g_dreamcast_boot_to_bios ? "true" : "false");
    char buf[256];
    snprintf(buf, sizeof(buf), "Dreamcast settings: region=%s, lang=%s, intro=%s",
             g_dreamcast_region.c_str(), g_dreamcast_language.c_str(), g_dreamcast_boot_to_bios ? "SI" : "NO");
    add_telemetry_log("DC_SETTINGS", buf);
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeSetWiiSettings(JNIEnv *env, jobject thiz, jstring sensorBar, jstring wiimoteMode) {
    if (sensorBar) {
        const char *c_sb = env->GetStringUTFChars(sensorBar, nullptr);
        if (c_sb) {
            g_wii_sensor_bar = c_sb;
            std::transform(g_wii_sensor_bar.begin(), g_wii_sensor_bar.end(), g_wii_sensor_bar.begin(), ::tolower);
            env->ReleaseStringUTFChars(sensorBar, c_sb);
        }
    }
    if (wiimoteMode) {
        const char *c_wm = env->GetStringUTFChars(wiimoteMode, nullptr);
        if (c_wm) {
            g_wii_wiimote_mode = c_wm;
            std::transform(g_wii_wiimote_mode.begin(), g_wii_wiimote_mode.end(), g_wii_wiimote_mode.begin(), ::tolower);
            env->ReleaseStringUTFChars(wiimoteMode, c_wm);
        }
    }
    g_variables_dirty.store(true, std::memory_order_relaxed);
    LOGI("[WII_SETTINGS] SensorBar=%s, WiimoteMode=%s", g_wii_sensor_bar.c_str(), g_wii_wiimote_mode.c_str());
    char buf[128];
    snprintf(buf, sizeof(buf), "Wii: Barra=%s, ModoMando=%s", g_wii_sensor_bar.c_str(), g_wii_wiimote_mode.c_str());
    add_telemetry_log("WII_CFG", buf);
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeSetJoypadState(JNIEnv *env, jobject thiz, jint buttonMask) {
    g_joypad_mask = (uint32_t)buttonMask;
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeSetAnalogStick(JNIEnv *env, jobject thiz, jint port, jint stickId, jfloat x, jfloat y) {
    float cx = (x < -1.0f) ? -1.0f : (x > 1.0f ? 1.0f : x);
    float cy = (y < -1.0f) ? -1.0f : (y > 1.0f ? 1.0f : y);
    int16_t ix = (int16_t)(cx * 32767.0f);
    int16_t iy = (int16_t)(cy * 32767.0f);
    if (stickId == 0) {
        g_analog_left_x = ix;
        g_analog_left_y = iy;
    } else {
        g_analog_right_x = ix;
        g_analog_right_y = iy;
    }
}

JNIEXPORT jint JNICALL
Java_com_example_NativeLibretro_nativeGetAudioSamples(JNIEnv *env, jobject thiz, jshortArray outSamples) {
    if (!outSamples) return 0;
    std::lock_guard<std::mutex> lock(g_audio_mutex);
    if (g_audio_buffer.empty()) return 0;

    jsize capacity = env->GetArrayLength(outSamples);
    size_t count = (size_t)capacity < g_audio_buffer.size() ? capacity : g_audio_buffer.size();
    env->SetShortArrayRegion(outSamples, 0, (jsize)count, (const jshort*)g_audio_buffer.data());
    g_audio_buffer.erase(g_audio_buffer.begin(), g_audio_buffer.begin() + count);
    return (jint)count;
}

JNIEXPORT jint JNICALL
Java_com_example_NativeLibretro_nativeGetVideoWidth(JNIEnv *env, jobject thiz) {
    if (g_current_width > 0) return (jint)g_current_width;
    if (g_hw_render_enabled && g_hw_fbo_width > 0) return (jint)g_hw_fbo_width;
    return 640;
}

JNIEXPORT jint JNICALL
Java_com_example_NativeLibretro_nativeGetVideoHeight(JNIEnv *env, jobject thiz) {
    if (g_current_height > 0) return (jint)g_current_height;
    if (g_hw_render_enabled && g_hw_fbo_height > 0) return (jint)g_hw_fbo_height;
    return 480;
}

JNIEXPORT jint JNICALL
Java_com_example_NativeLibretro_nativeGetCoreRotation(JNIEnv *env, jobject thiz) {
    // Convert Libretro CCW (0=0°, 1=90° CCW, 2=180°, 3=270° CCW) to CW degrees for Compose Canvas rotation
    unsigned rot = g_core_rotation.load(std::memory_order_relaxed) % 4;
    switch (rot) {
        case 1: return 270;
        case 2: return 180;
        case 3: return 90;
        default: return 0;
    }
}

JNIEXPORT jfloat JNICALL
Java_com_example_NativeLibretro_nativeGetVideoAspectRatio(JNIEnv *env, jobject thiz) {
    return (jfloat)g_core_aspect_ratio.load(std::memory_order_relaxed);
}

JNIEXPORT jint JNICALL
Java_com_example_NativeLibretro_nativeGetAudioSampleRate(JNIEnv *env, jobject thiz) {
    return (jint)g_audio_sample_rate;
}

JNIEXPORT jboolean JNICALL
Java_com_example_NativeLibretro_nativeSaveState(JNIEnv *env, jobject thiz, jstring filePath) {
    std::lock_guard<std::recursive_mutex> lock(g_core_mutex);
    if (!filePath || !g_game_loaded || !g_core_loaded) {
        add_telemetry_log("SAVE_ERR", !g_game_loaded ? "SaveState omitido: g_game_loaded=false" : "SaveState omitido: núcleo/ruta inválidos");
        return JNI_FALSE;
    }
    const char *path = env->GetStringUTFChars(filePath, nullptr);

    if (g_hw_render_enabled && g_egl_display != EGL_NO_DISPLAY && g_egl_context != EGL_NO_CONTEXT) {
        EGLSurface safe_win = g_surface_valid.load(std::memory_order_acquire) ? g_egl_surface : EGL_NO_SURFACE;
        EGLSurface active_surf = (g_pbuffer_surface != EGL_NO_SURFACE) ? g_pbuffer_surface : safe_win;
        if (active_surf != EGL_NO_SURFACE && (eglGetCurrentContext() != g_egl_context || eglGetCurrentSurface(EGL_DRAW) != active_surf)) {
            eglMakeCurrent(g_egl_display, active_surf, active_surf, g_egl_context);
        }
    }

    bool ok = false;
    if (g_core.serialize_size && g_core.serialize) {
        size_t size = g_core.serialize_size();
        if (size > 0) {
            std::vector<uint8_t> buffer(size);
            bool serialized = false;
            try {
                serialized = g_core.serialize(buffer.data(), size);
            } catch (...) {
                serialized = false;
            }
            if (serialized) {
                FILE *f = fopen(path, "wb");
                if (f) {
                    size_t written = fwrite(buffer.data(), 1, size, f);
                    fclose(f);
                    if (written == size) {
                        ok = true;
                        add_telemetry_log("SAVE", "Save state created successfully.");
                    } else {
                        add_telemetry_log("SAVE_ERR", "SaveState falló al escribir bytes completos en disco.");
                    }
                } else {
                    char ebuf[256];
                    snprintf(ebuf, sizeof(ebuf), "SaveState fopen falló (%d: %s)", errno, strerror(errno));
                    add_telemetry_log("SAVE_ERR", ebuf);
                }
            } else {
                add_telemetry_log("SAVE_ERR", "SaveState: g_core.serialize() devolvió false.");
            }
        } else {
            add_telemetry_log("SAVE_ERR", "SaveState: serialize_size() devolvió 0 (núcleo sin soporte o aún arrancando).");
        }
    } else {
        add_telemetry_log("SAVE_ERR", "SaveState: el núcleo no expone serialize/serialize_size.");
    }
    env->ReleaseStringUTFChars(filePath, path);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_com_example_NativeLibretro_nativeLoadState(JNIEnv *env, jobject thiz, jstring filePath) {
    std::lock_guard<std::recursive_mutex> lock(g_core_mutex);
    if (!filePath || !g_game_loaded) return JNI_FALSE;
    const char *path = env->GetStringUTFChars(filePath, nullptr);

    if (g_hw_render_enabled && g_egl_display != EGL_NO_DISPLAY && g_egl_context != EGL_NO_CONTEXT) {
        EGLSurface safe_win = g_surface_valid.load(std::memory_order_acquire) ? g_egl_surface : EGL_NO_SURFACE;
        EGLSurface active_surf = (g_pbuffer_surface != EGL_NO_SURFACE) ? g_pbuffer_surface : safe_win;
        if (active_surf != EGL_NO_SURFACE && (eglGetCurrentContext() != g_egl_context || eglGetCurrentSurface(EGL_DRAW) != active_surf)) {
            eglMakeCurrent(g_egl_display, active_surf, active_surf, g_egl_context);
        }
    }

    bool ok = false;
    if (g_core_loaded && g_core.unserialize) {
        FILE *f = fopen(path, "rb");
        if (f) {
            fseek(f, 0, SEEK_END);
            long size = ftell(f);
            fseek(f, 0, SEEK_SET);
            if (size > 0) {
                std::vector<uint8_t> buffer(size);
                size_t read_bytes = fread(buffer.data(), 1, size, f);
                if (read_bytes == (size_t)size) {
                    try {
                        ok = g_core.unserialize(buffer.data(), size);
                    } catch (...) {
                        LOGE("Exception in g_core.unserialize");
                        ok = false;
                    }
                    if (ok) {
                        ensure_3ds_nand_language_prepared(g_core.handle);
                        ra_on_reset();
                        add_telemetry_log("SAVE", "Save state restored successfully.");
                    }
                }
            }
            fclose(f);
        }
    }
    env->ReleaseStringUTFChars(filePath, path);
    return ok ? JNI_TRUE : JNI_FALSE;
}

// -------------------------------------------------------------
// SRAM (Cartridge Battery Save) JNI Interface
// -------------------------------------------------------------
JNIEXPORT jboolean JNICALL
Java_com_example_NativeLibretro_nativeSaveSRAM(JNIEnv *env, jobject thiz, jstring filePath) {
    std::lock_guard<std::recursive_mutex> lock(g_core_mutex);
    if (!filePath || !g_game_loaded || !g_core_loaded) return JNI_FALSE;
    const char *path = env->GetStringUTFChars(filePath, nullptr);

    bool ok = false;
    if (g_core.get_memory_data && g_core.get_memory_size) {
        void *data = g_core.get_memory_data(RETRO_MEMORY_SAVE_RAM);
        size_t size = g_core.get_memory_size(RETRO_MEMORY_SAVE_RAM);
        if (data && size > 0) {
            FILE *f = fopen(path, "wb");
            if (f) {
                fwrite(data, 1, size, f);
                fclose(f);
                ok = true;
                char buf[256];
                snprintf(buf, sizeof(buf), "SRAM (Battery Save) saved to %s (%zu bytes).", path, size);
                add_telemetry_log("SRAM", buf);
            }
        }
    }
    env->ReleaseStringUTFChars(filePath, path);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_com_example_NativeLibretro_nativeLoadSRAM(JNIEnv *env, jobject thiz, jstring filePath) {
    std::lock_guard<std::recursive_mutex> lock(g_core_mutex);
    if (!filePath || !g_game_loaded || !g_core_loaded) return JNI_FALSE;
    const char *path = env->GetStringUTFChars(filePath, nullptr);

    bool ok = false;
    if (g_core.get_memory_data && g_core.get_memory_size) {
        void *data = g_core.get_memory_data(RETRO_MEMORY_SAVE_RAM);
        size_t size = g_core.get_memory_size(RETRO_MEMORY_SAVE_RAM);
        if (data && size > 0) {
            FILE *f = fopen(path, "rb");
            if (f) {
                fseek(f, 0, SEEK_END);
                long file_size = ftell(f);
                fseek(f, 0, SEEK_SET);
                size_t read_bytes = (size_t)file_size < size ? (size_t)file_size : size;
                if (read_bytes > 0) {
                    fread(data, 1, read_bytes, f);
                    ok = true;
                    char buf[256];
                    snprintf(buf, sizeof(buf), "SRAM (Battery Save) loaded from %s (%zu bytes).", path, read_bytes);
                    add_telemetry_log("SRAM", buf);
                }
                fclose(f);
            }
        }
    }
    env->ReleaseStringUTFChars(filePath, path);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jlong JNICALL
Java_com_example_NativeLibretro_nativeGetSRAMSize(JNIEnv *env, jobject thiz) {
    std::lock_guard<std::recursive_mutex> lock(g_core_mutex);
    if (!g_game_loaded || !g_core_loaded || !g_core.get_memory_size) return 0;
    return (jlong)g_core.get_memory_size(RETRO_MEMORY_SAVE_RAM);
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeSetPalette(JNIEnv *env, jobject thiz, jint paletteId) {
    if (!g_is_gameboy) return;
    std::lock_guard<std::mutex> lock(g_video_mutex);
    g_current_palette_id = paletteId;
    reapply_palette_locked();
    g_new_frame_available = true;
    char buf[64];
    snprintf(buf, sizeof(buf), "Color Palette set to ID: %d (Live update)", paletteId);
    add_telemetry_log("PALETTE", buf);
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeSetCpuOverclock(JNIEnv *env, jobject thiz, jfloat multiplier) {
    if (multiplier < 0.5f) multiplier = 0.5f;
    if (multiplier > 4.0f) multiplier = 4.0f;
    g_cpu_overclock_multiplier = multiplier;
    g_variables_dirty.store(true, std::memory_order_relaxed);
    char buf[64];
    snprintf(buf, sizeof(buf), "CPU Overclock set to %.2fx", multiplier);
    add_telemetry_log("CLOCK", buf);
    LOGI("CPU Overclock configured: %.2fx", multiplier);
}

JNIEXPORT jdouble JNICALL
Java_com_example_NativeLibretro_nativeGetAvFps(JNIEnv *env, jobject thiz) {
    if (g_target_fps < 15.0 || g_target_fps > 60.1) return 60.0;
    return (jdouble)g_target_fps;
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeSetSkipBios(JNIEnv *env, jobject thiz, jboolean skip) {
    g_skip_bios = skip ? true : false;
    g_variables_dirty.store(true, std::memory_order_relaxed);
    LOGI("NativeLibretro skip_bios configured: %d", (int)g_skip_bios);
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeSetCoreResolutionScale(JNIEnv *env, jobject thiz, jint scale) {
    if (scale < 1) scale = 1;
    if (scale > 4) scale = 4;
    g_core_resolution_scale = scale;
    g_variables_dirty.store(true, std::memory_order_relaxed);
    LOGI("NativeLibretro core_resolution_scale configured: %d", g_core_resolution_scale);
}

JNIEXPORT jfloatArray JNICALL
Java_com_example_NativeLibretro_nativeGetOsdMetrics(JNIEnv *env, jobject thiz) {
    jfloatArray result = env->NewFloatArray(6);
    if (!result) return nullptr;

    jfloat metrics[6];
    metrics[0] = g_osd_fps.load(std::memory_order_relaxed);
    metrics[1] = g_osd_frame_time_ms.load(std::memory_order_relaxed);
    metrics[2] = (float)g_osd_fb_width.load(std::memory_order_relaxed);
    metrics[3] = (float)g_osd_fb_height.load(std::memory_order_relaxed);
    metrics[4] = g_osd_core_load_pct.load(std::memory_order_relaxed);
    metrics[5] = g_osd_is_hw_render.load(std::memory_order_relaxed) ? 1.0f : 0.0f;

    env->SetFloatArrayRegion(result, 0, 6, metrics);
    return result;
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeSetSelectedBios(JNIEnv *env, jobject thiz, jstring systemKey, jstring biosFileName) {
    if (!systemKey || !biosFileName) return;
    const char *sys_str = env->GetStringUTFChars(systemKey, nullptr);
    const char *bios_str = env->GetStringUTFChars(biosFileName, nullptr);
    std::string sys(sys_str ? sys_str : "");
    std::string bios(bios_str ? bios_str : "");
    if (sys_str) env->ReleaseStringUTFChars(systemKey, sys_str);
    if (bios_str) env->ReleaseStringUTFChars(biosFileName, bios_str);

    for (auto &c : sys) c = tolower(c);
    if (sys == "psx" || sys == "ps1" || sys == "playstation") {
        g_selected_psx_bios = bios;
        LOGI("NativeLibretro: selected PSX BIOS set to: %s", g_selected_psx_bios.c_str());
    } else if (sys == "gba") {
        g_selected_gba_bios = bios;
        LOGI("NativeLibretro: selected GBA BIOS set to: %s", g_selected_gba_bios.c_str());
    } else if (sys == "n3ds_lang" || sys == "3ds_lang") {
        g_n3ds_language = bios.empty() ? "spanish" : bios;
        g_variables_dirty.store(true, std::memory_order_relaxed);
        ensure_3ds_nand_language_prepared(g_game_loaded ? g_core.handle : nullptr);
        LOGI("NativeLibretro: Nintendo 3DS console language set to: %s", g_n3ds_language.c_str());
    } else if (sys == "psp_lang") {
        g_psp_language = bios.empty() ? "spanish" : bios;
        g_variables_dirty.store(true, std::memory_order_relaxed);
        LOGI("NativeLibretro: Sony PSP console language set to: %s", g_psp_language.c_str());
    } else if (sys == "system_tag") {
        g_active_system_tag = bios;
        for (auto &c : g_active_system_tag) c = (char)toupper(c);
        g_variables_dirty.store(true, std::memory_order_relaxed);
        LOGI("NativeLibretro: active system_tag set to: %s", g_active_system_tag.c_str());
    }
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeSetSystemDirectory(JNIEnv *env, jobject thiz, jstring path) {
    if (!path) return;
    const char *c_path = env->GetStringUTFChars(path, nullptr);
    if (c_path) {
        g_system_dir = c_path;
        env->ReleaseStringUTFChars(path, c_path);
        LOGI("NativeLibretro: system directory set to: %s", g_system_dir.c_str());
        ensure_saturn_bios_mirrored();
    }
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeSetSaveDirectory(JNIEnv *env, jobject thiz, jstring path) {
    if (!path) return;
    const char *c_path = env->GetStringUTFChars(path, nullptr);
    if (c_path) {
        g_save_dir = c_path;
        env->ReleaseStringUTFChars(path, c_path);
        LOGI("NativeLibretro: save directory set to: %s", g_save_dir.c_str());
    }
}

static void read_hw_fbo_pixels_to_software_buffer() {
    if (!g_game_loaded || !g_hw_context_initialized || !g_hw_render_enabled || g_hw_render_cb.context_reset == nullptr || g_hw_fbo == 0 || g_hw_fbo_width == 0 || g_hw_fbo_height == 0) return;

    EGLSurface safe_win = (!g_stopping_emulation.load(std::memory_order_acquire) && g_surface_valid.load(std::memory_order_acquire)) ? g_egl_surface : EGL_NO_SURFACE;
    EGLSurface active_surf = (g_pbuffer_surface != EGL_NO_SURFACE) ? g_pbuffer_surface : safe_win;
    if (active_surf == EGL_NO_SURFACE) return;
    if (g_egl_display != EGL_NO_DISPLAY && g_egl_context != EGL_NO_CONTEXT) {
        if (eglGetCurrentContext() != g_egl_context || eglGetCurrentSurface(EGL_DRAW) != active_surf) {
            eglMakeCurrent(g_egl_display, active_surf, active_surf, g_egl_context);
        }
    }

    if (eglGetCurrentContext() == g_egl_context && g_hw_fbo != 0) {
        GLint prev_read_fbo = 0, prev_draw_fbo = 0;
        GLint prev_pack_pbo = 0, prev_pack_row_len = 0, prev_pack_align = 4;
        glGetIntegerv(GL_READ_FRAMEBUFFER_BINDING, &prev_read_fbo);
        glGetIntegerv(GL_DRAW_FRAMEBUFFER_BINDING, &prev_draw_fbo);
        glGetIntegerv(GL_PIXEL_PACK_BUFFER_BINDING, &prev_pack_pbo);
        glGetIntegerv(GL_PACK_ROW_LENGTH, &prev_pack_row_len);
        glGetIntegerv(GL_PACK_ALIGNMENT, &prev_pack_align);

        if (prev_pack_pbo != 0) glBindBuffer(GL_PIXEL_PACK_BUFFER, 0);
        if (prev_pack_row_len != 0) glPixelStorei(GL_PACK_ROW_LENGTH, 0);
        glPixelStorei(GL_PACK_ALIGNMENT, 4);

        glBindFramebuffer(GL_READ_FRAMEBUFFER, g_hw_fbo);
        glReadBuffer(GL_COLOR_ATTACHMENT0);

        std::lock_guard<std::mutex> lock(g_video_mutex);
        size_t w = (g_current_width > 0 && g_current_width <= g_hw_fbo_width) ? g_current_width : g_hw_fbo_width;
        size_t h = (g_current_height > 0 && g_current_height <= g_hw_fbo_height) ? g_current_height : g_hw_fbo_height;
        size_t total_pixels = w * h;
        if (g_video_frame.size() < total_pixels) {
            g_video_frame.resize(total_pixels);
        }

        static std::vector<uint32_t> s_read_buf;
        if (s_read_buf.size() < total_pixels) {
            s_read_buf.resize(total_pixels);
        }
        glReadPixels(0, 0, (GLsizei)w, (GLsizei)h, GL_RGBA, GL_UNSIGNED_BYTE, s_read_buf.data());

        if (prev_pack_pbo != 0) glBindBuffer(GL_PIXEL_PACK_BUFFER, (GLuint)prev_pack_pbo);
        if (prev_pack_row_len != 0) glPixelStorei(GL_PACK_ROW_LENGTH, prev_pack_row_len);
        glPixelStorei(GL_PACK_ALIGNMENT, prev_pack_align);

        GLuint restore_read = (prev_read_fbo != 0) ? (GLuint)prev_read_fbo : g_hw_fbo;
        GLuint restore_draw = (prev_draw_fbo != 0) ? (GLuint)prev_draw_fbo : g_hw_fbo;
        glBindFramebuffer(GL_READ_FRAMEBUFFER, restore_read);
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER, restore_draw);

        bool has_nonzero = false;
        for (size_t i = 0; i < total_pixels; i += 16) {
            if ((s_read_buf[i] & 0x00FFFFFFU) != 0) {
                has_nonzero = true;
                break;
            }
        }

        if (has_nonzero || g_video_frame.empty()) {
            for (size_t y = 0; y < h; y++) {
                size_t src_y = g_hw_render_cb.bottom_left_origin ? (h - 1 - y) : y;
                const uint32_t* src_row = s_read_buf.data() + (src_y * w);
                uint32_t* dst_row = &g_video_frame[y * w];
                for (size_t x = 0; x < w; x++) {
                    dst_row[x] = src_row[x] | 0xFF000000U;
                }
            }
            g_current_width = (unsigned)w;
            g_current_height = (unsigned)h;
            g_new_frame_available = true;
        }
    }
}

static bool copy_software_buffer_to_bitmap(const AndroidBitmapInfo &info, void *pixels) {
    std::lock_guard<std::mutex> lock(g_video_mutex);
    if (g_video_frame.empty() || g_current_width == 0 || g_current_height == 0) {
        return false;
    }

    size_t dst_w = info.width;
    size_t dst_h = info.height;
    size_t src_w = g_current_width;
    size_t src_h = g_current_height;

    if (dst_w == src_w && dst_h == src_h) {
        size_t frame_sz = g_video_frame.size();
        for (size_t y = 0; y < dst_h; y++) {
            size_t src_offset = y * src_w;
            if (src_offset + src_w > frame_sz) break;
            const uint32_t* src_row = &g_video_frame[src_offset];
            uint32_t* dst_row = (uint32_t*)((uint8_t*)pixels + (y * info.stride));
            memcpy(dst_row, src_row, src_w * sizeof(uint32_t));
        }
    } else {
        for (size_t dy = 0; dy < dst_h; dy++) {
            size_t sy = (dy * src_h) / dst_h;
            if (sy >= src_h) sy = src_h - 1;
            const uint32_t* src_row = &g_video_frame[sy * src_w];
            uint32_t* dst_row = (uint32_t*)((uint8_t*)pixels + (dy * info.stride));

            for (size_t dx = 0; dx < dst_w; dx++) {
                size_t sx = (dx * src_w) / dst_w;
                if (sx >= src_w) sx = src_w - 1;
                dst_row[dx] = src_row[sx];
            }
        }
    }
    g_new_frame_available = false;
    return true;
}

JNIEXPORT jboolean JNICALL
Java_com_example_NativeLibretro_nativeRenderToBitmap(JNIEnv *env, jobject thiz, jobject bitmap) {
    if (!bitmap) return JNI_FALSE;

    if (g_hw_render_enabled) {
        bool has_bound_window_surface = (g_native_window != nullptr && g_egl_surface != EGL_NO_SURFACE);
        // Only trigger an explicit glReadPixels here when rendering directly to a bound EGL WindowSurface
        // (e.g. taking a Savestate thumbnail screenshot) or when g_video_frame is empty.
        // In offscreen Pbuffer mode (such as Nintendo 3DS & NDS), cb_video_refresh ALREADY captured
        // the current frame into g_video_frame at the end of retro_run(), so calling glReadPixels
        // a second time here would stall the GPU pipeline twice per frame!
        if (has_bound_window_surface || g_video_frame.empty()) {
            g_request_hw_capture.store(true);
            read_hw_fbo_pixels_to_software_buffer();
        }
    }

    AndroidBitmapInfo info;
    if (AndroidBitmap_getInfo(env, bitmap, &info) < 0) {
        return JNI_FALSE;
    }
    if (info.format != ANDROID_BITMAP_FORMAT_RGBA_8888) {
        return JNI_FALSE;
    }
    void* pixels = nullptr;
    if (AndroidBitmap_lockPixels(env, bitmap, &pixels) < 0) {
        return JNI_FALSE;
    }
    bool had_frame = copy_software_buffer_to_bitmap(info, pixels);
    AndroidBitmap_unlockPixels(env, bitmap);
    return had_frame ? JNI_TRUE : JNI_FALSE;
}


JNIEXPORT jstring JNICALL
Java_com_example_NativeLibretro_nativeGetTelemetryLogs(JNIEnv *env, jobject thiz) {
    std::lock_guard<std::mutex> lock(g_telemetry_mutex);
    std::string all_logs;
    for (const auto& line : g_telemetry_logs) {
        all_logs += line;
        all_logs += "\n";
    }
    return env->NewStringUTF(all_logs.c_str());
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeClearTelemetryLogs(JNIEnv *env, jobject thiz) {
    std::lock_guard<std::mutex> lock(g_telemetry_mutex);
    g_telemetry_logs.clear();
}

// -------------------------------------------------------------
// Cheats JNI Interface (GameShark / Game Genie)
// -------------------------------------------------------------
JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeCheatReset(JNIEnv *env, jobject thiz) {
    std::lock_guard<std::recursive_mutex> lock(g_core_mutex);
    if (g_core_loaded && g_core.cheat_reset) {
        g_core.cheat_reset();
        add_telemetry_log("CHEAT", "All active cheats reset.");
    }
}

JNIEXPORT jboolean JNICALL
Java_com_example_NativeLibretro_nativeCheatSet(JNIEnv *env, jobject thiz, jint index, jboolean enabled, jstring code) {
    std::lock_guard<std::recursive_mutex> lock(g_core_mutex);
    if (!g_core_loaded || !g_core.cheat_set || !code) return JNI_FALSE;
    const char* c_code = env->GetStringUTFChars(code, nullptr);
    g_core.cheat_set((unsigned)index, (bool)enabled, c_code);
    char buf[128];
    snprintf(buf, sizeof(buf), "Cheat #%d [%s]: %s", (int)index, enabled ? "ON" : "OFF", c_code);
    add_telemetry_log("CHEAT", buf);
    env->ReleaseStringUTFChars(code, c_code);
    return JNI_TRUE;
}

// -------------------------------------------------------------
// Rewind JNI Interface
// -------------------------------------------------------------
JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeRewindReset(JNIEnv *env, jobject thiz) {
    clear_rewind_buffer_locked();
}

JNIEXPORT jboolean JNICALL
Java_com_example_NativeLibretro_nativeRecordRewindFrame(JNIEnv *env, jobject thiz) {
    std::lock_guard<std::recursive_mutex> lock(g_core_mutex);
    if (!g_core_loaded || !g_game_loaded || !g_core.serialize_size || !g_core.serialize) return JNI_FALSE;

    // Skip rewind snapshot on frames where core execution already consumed > 11ms to prevent audio/frame stutter
    if (g_last_core_run_ms > 11.0f) return JNI_FALSE;

    size_t sz = g_core.serialize_size();
    if (sz == 0 || sz > 32 * 1024 * 1024) return JNI_FALSE; // Support up to 32MB state sizes (Dreamcast, Saturn, N64, PSX)

    size_t max_states = MAX_REWIND_STATES;
    if (sz > 16 * 1024 * 1024) {
        max_states = 40;
    } else if (sz > 8 * 1024 * 1024) {
        max_states = 60;
    } else if (sz > 2 * 1024 * 1024) {
        max_states = 80;
    } else if (sz > 512 * 1024) {
        max_states = 240;
    } else {
        max_states = MAX_REWIND_STATES;
    }

    std::vector<uint8_t> state_data;
    {
        std::lock_guard<std::mutex> rlock(g_rewind_mutex);
        if (g_rewind_buffer.size() >= max_states) {
            state_data = std::move(g_rewind_buffer.front());
            g_rewind_buffer.pop_front();
        }
    }
    state_data.resize(sz);

    if (g_core.serialize(state_data.data(), sz)) {
        std::lock_guard<std::mutex> rlock(g_rewind_mutex);
        while (g_rewind_buffer.size() >= max_states) {
            g_rewind_buffer.pop_front();
        }
        g_rewind_buffer.push_back(std::move(state_data));
        return JNI_TRUE;
    }
    return JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_com_example_NativeLibretro_nativeRewindStep(JNIEnv *env, jobject thiz) {
    std::lock_guard<std::recursive_mutex> lock(g_core_mutex);
    if (!g_core_loaded || !g_game_loaded || !g_core.unserialize) return JNI_FALSE;

    std::vector<uint8_t> state_data;
    {
        std::lock_guard<std::mutex> rlock(g_rewind_mutex);
        if (g_rewind_buffer.empty()) return JNI_FALSE;
        state_data = std::move(g_rewind_buffer.back());
        g_rewind_buffer.pop_back();
    }

    bool ok = g_core.unserialize(state_data.data(), state_data.size());
    if (ok && g_core.run) {
        if (g_hw_render_enabled && g_egl_display != EGL_NO_DISPLAY && g_egl_context != EGL_NO_CONTEXT) {
            EGLSurface active_surf = (g_egl_surface != EGL_NO_SURFACE) ? g_egl_surface : g_pbuffer_surface;
            if (active_surf != EGL_NO_SURFACE) {
                if (eglGetCurrentContext() != g_egl_context || eglGetCurrentSurface(EGL_DRAW) != active_surf) {
                    eglMakeCurrent(g_egl_display, active_surf, active_surf, g_egl_context);
                }
            }
        }
        g_core.run();
    }
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeSetPointerInput(JNIEnv *env, jobject thiz, jint x, jint y, jboolean pressed) {
    if (pressed) {
        g_pointer_x = (int16_t)x;
        g_pointer_y = (int16_t)y;
        g_pointer_pressed = true;
        // Guarantee at least 3 emulated frames of touch press so quick taps on Android always register in NDS ARM7 SPI touch polling
        g_pointer_hold_frames.store(3, std::memory_order_relaxed);
    } else {
        g_pointer_pressed = false;
    }
}

JNIEXPORT jstring JNICALL
Java_com_example_NativeLibretro_nativeGetLastError(JNIEnv *env, jobject thiz) {
    std::lock_guard<std::mutex> lock(g_error_mutex);
    return env->NewStringUTF(g_last_error.c_str());
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativePrepareStop(JNIEnv *env, jobject thiz) {
    g_stopping_emulation.store(true, std::memory_order_release);
    g_last_phase.store("PREPARE_STOP", std::memory_order_relaxed);
    LOGI("[STOP_FLOW] nativePrepareStop() activado.");
    add_telemetry_log("STOP_FLOW", "nativePrepareStop() activado.");
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeSetCrashLogPaths(JNIEnv *env, jobject thiz, jstring crashReportPath, jstring dailyLogPath) {
    if (crashReportPath) {
        const char* cp = env->GetStringUTFChars(crashReportPath, nullptr);
        if (cp) {
            g_crash_report_path = cp;
            env->ReleaseStringUTFChars(crashReportPath, cp);
        }
    }
    if (dailyLogPath) {
        const char* dp = env->GetStringUTFChars(dailyLogPath, nullptr);
        if (dp) {
            g_daily_log_path = dp;
            env->ReleaseStringUTFChars(dailyLogPath, dp);
        }
    }
    LOGI("[CRASH_GUARD] Crash log paths configured (crash=%s, daily=%s)", g_crash_report_path.c_str(), g_daily_log_path.c_str());
}

} // extern "C"

// -------------------------------------------------------------
// RetroAchievements (rcheevos v12.5.0) Native Bridge
// -------------------------------------------------------------
struct RaPendingHttpRequest {
    rc_client_server_callback_t callback;
    void* callback_data;
};

static JavaVM* g_ra_jvm = nullptr;
static jclass g_ra_manager_cls = nullptr;
static jmethodID g_ra_http_method = nullptr;
static jmethodID g_ra_event_method = nullptr;

static std::mutex g_ra_mutex;
static rc_client_t* g_ra_client = nullptr;
static rc_libretro_memory_regions_t g_ra_memory_regions{};
static bool g_ra_memory_initialized = false;
static uint32_t g_ra_console_id = 0;
static bool g_ra_enabled = false;
static bool g_ra_hardcore = false;
static std::string g_ra_username;
static std::string g_ra_token;
static uint64_t g_ra_next_req_id = 1;
static std::unordered_map<uint64_t, RaPendingHttpRequest> g_ra_pending_requests;
static std::vector<retro_memory_descriptor> g_ra_mem_descriptors;
static std::vector<std::string> g_ra_mem_addrspaces;
static struct retro_memory_map g_ra_mem_map{nullptr, 0};
static bool g_ra_has_memory_map = false;

static JNIEnv* ra_get_jni_env(bool* attached_out) {
    if (attached_out) *attached_out = false;
    if (!g_ra_jvm) return nullptr;
    JNIEnv* env = nullptr;
    jint res = g_ra_jvm->GetEnv((void**)&env, JNI_VERSION_1_6);
    if (res == JNI_EDETACHED) {
        if (g_ra_jvm->AttachCurrentThread(&env, nullptr) == JNI_OK) {
            if (attached_out) *attached_out = true;
            return env;
        }
        return nullptr;
    }
    return (res == JNI_OK) ? env : nullptr;
}

void ra_init_jni(JNIEnv *env) {
    if (!env) return;
    if (!g_ra_jvm) {
        env->GetJavaVM(&g_ra_jvm);
    }
    if (!g_ra_manager_cls) {
        jclass local_cls = env->FindClass("com/example/RetroAchievementsManager");
        if (local_cls) {
            g_ra_manager_cls = (jclass)env->NewGlobalRef(local_cls);
            env->DeleteLocalRef(local_cls);
            if (g_ra_manager_cls) {
                g_ra_http_method = env->GetStaticMethodID(
                    g_ra_manager_cls,
                    "performNativeServerRequest",
                    "(JLjava/lang/String;Ljava/lang/String;Ljava/lang/String;)V"
                );
                if (env->ExceptionCheck()) env->ExceptionClear();
                g_ra_event_method = env->GetStaticMethodID(
                    g_ra_manager_cls,
                    "onNativeRaEvent",
                    "(IIIILjava/lang/String;Ljava/lang/String;)V"
                );
                if (env->ExceptionCheck()) env->ExceptionClear();
            }
        } else {
            env->ExceptionClear();
        }
    }
}

static void ra_emit_kotlin_event(int event_type, int arg1, int arg2, int arg3, const char* title, const char* detail) {
    if (!g_ra_manager_cls || !g_ra_event_method) return;
    bool attached = false;
    JNIEnv* env = ra_get_jni_env(&attached);
    if (!env) return;
    jstring jtitle = env->NewStringUTF(title ? title : "");
    jstring jdetail = env->NewStringUTF(detail ? detail : "");
    env->CallStaticVoidMethod(g_ra_manager_cls, g_ra_event_method, (jint)event_type, (jint)arg1, (jint)arg2, (jint)arg3, jtitle, jdetail);
    if (env->ExceptionCheck()) env->ExceptionClear();
    if (jtitle) env->DeleteLocalRef(jtitle);
    if (jdetail) env->DeleteLocalRef(jdetail);
    if (attached && g_ra_jvm) g_ra_jvm->DetachCurrentThread();
}

static void RC_CCONV ra_get_core_memory_info(uint32_t id, rc_libretro_core_memory_info_t* info) {
    if (!info) return;
    info->data = nullptr;
    info->size = 0;
    if (g_core_loaded && g_game_loaded && g_core.get_memory_data && g_core.get_memory_size) {
        info->data = (uint8_t*)g_core.get_memory_data(id);
        info->size = g_core.get_memory_size(id);
    }
}

static uint32_t RC_CCONV ra_read_memory(uint32_t address, uint8_t* buffer, uint32_t num_bytes, rc_client_t* client) {
    (void)client;
    if (!g_ra_memory_initialized || !g_game_loaded || !buffer || num_bytes == 0) return 0;
    return rc_libretro_memory_read(&g_ra_memory_regions, address, buffer, num_bytes);
}

static void RC_CCONV ra_server_call(const rc_api_request_t* request, rc_client_server_callback_t callback, void* callback_data, rc_client_t* client) {
    (void)client;
    if (!request || !request->url) {
        rc_api_server_response_t resp{};
        resp.http_status_code = 0;
        if (callback) callback(&resp, callback_data);
        return;
    }

    uint64_t req_id = g_ra_next_req_id++;
    g_ra_pending_requests[req_id] = {callback, callback_data};

    bool attached = false;
    JNIEnv* env = ra_get_jni_env(&attached);
    if (!env || !g_ra_manager_cls || !g_ra_http_method) {
        g_ra_pending_requests.erase(req_id);
        rc_api_server_response_t resp{};
        resp.http_status_code = 0;
        if (callback) callback(&resp, callback_data);
        if (attached && g_ra_jvm) g_ra_jvm->DetachCurrentThread();
        return;
    }

    jstring jurl = env->NewStringUTF(request->url);
    jstring jpost = request->post_data ? env->NewStringUTF(request->post_data) : nullptr;
    jstring jctype = request->content_type ? env->NewStringUTF(request->content_type) : nullptr;
    env->CallStaticVoidMethod(g_ra_manager_cls, g_ra_http_method, (jlong)req_id, jurl, jpost, jctype);
    if (env->ExceptionCheck()) env->ExceptionClear();
    if (jurl) env->DeleteLocalRef(jurl);
    if (jpost) env->DeleteLocalRef(jpost);
    if (jctype) env->DeleteLocalRef(jctype);
    if (attached && g_ra_jvm) g_ra_jvm->DetachCurrentThread();
}

static void RC_CCONV ra_event_handler(const rc_client_event_t* event, rc_client_t* client) {
    if (!event) return;
    switch (event->type) {
        case RC_CLIENT_EVENT_ACHIEVEMENT_TRIGGERED:
            if (event->achievement) {
                int hardcore = rc_client_get_hardcore_enabled(client);
                if (event->achievement->id >= 101000001u) {
                    ra_emit_kotlin_event(
                        7,
                        (int)event->achievement->id,
                        hardcore,
                        0,
                        event->achievement->title,
                        event->achievement->description
                    );
                    char warn_msg[320];
                    snprintf(
                        warn_msg,
                        sizeof(warn_msg),
                        "Aviso RA (%u): %s - %s",
                        event->achievement->id,
                        event->achievement->title ? event->achievement->title : "Warning",
                        event->achievement->description ? event->achievement->description : ""
                    );
                    add_telemetry_log("RA", warn_msg);
                } else {
                    ra_emit_kotlin_event(
                        1,
                        (int)event->achievement->points,
                        hardcore,
                        0,
                        event->achievement->title,
                        event->achievement->description
                    );
                    add_telemetry_log("RA_UNLOCK", event->achievement->title ? event->achievement->title : "Achievement unlocked");
                }
            }
            break;
        case RC_CLIENT_EVENT_GAME_COMPLETED: {
            const rc_client_game_t* game = rc_client_get_game_info(client);
            int hardcore = rc_client_get_hardcore_enabled(client);
            const char* title = (game && game->title) ? game->title : "";
            ra_emit_kotlin_event(3, hardcore, 0, 0, title, "");
            add_telemetry_log("RA", hardcore ? "Juego completado al 100% (Mastered/Hardcore)" : "Juego completado al 100% (Beaten/Softcore)");
            break;
        }
        case RC_CLIENT_EVENT_RESET:
            ra_emit_kotlin_event(4, 0, 0, 0, "Hardcore", "Modo Hardcore activado: reinicia el juego para validar logros.");
            add_telemetry_log("RA", "Reinicio requerido para activar Modo Hardcore.");
            break;
        case RC_CLIENT_EVENT_SERVER_ERROR:
            if (event->server_error) {
                ra_emit_kotlin_event(5, 0, 0, 0, "RetroAchievements", event->server_error->error_message);
                add_telemetry_log("RA", event->server_error->error_message ? event->server_error->error_message : "Server error");
            }
            break;
        default:
            break;
    }
}

static void RC_CCONV ra_log_message(const char* message, const rc_client_t* client) {
    (void)client;
    if (message) {
        LOGI("[rcheevos] %s", message);
    }
}

static void RC_CCONV ra_login_callback(int result, const char* error_message, rc_client_t* client, void* userdata) {
    (void)client;
    (void)userdata;
    if (result == RC_OK) {
        add_telemetry_log("RA", "Sesión RetroAchievements autenticada en rcheevos.");
    } else {
        LOGW("[rcheevos] Login con token falló (%d): %s", result, error_message ? error_message : "unknown");
        char msg[256];
        snprintf(msg, sizeof(msg), "Error autenticando token RA (%d): %s", result, error_message ? error_message : "unknown");
        add_telemetry_log("RA", msg);
    }
}

static void RC_CCONV ra_load_game_callback(int result, const char* error_message, rc_client_t* client, void* userdata) {
    (void)userdata;
    const rc_client_game_t* game = client ? rc_client_get_game_info(client) : nullptr;
    const char* hash_str = (game && game->hash) ? game->hash : "";
    if (result == RC_OK && client && rc_client_is_game_loaded(client) && game && game->id > 0) {
        rc_client_user_game_summary_t summary{};
        rc_client_get_user_game_summary(client, &summary);
        int game_id = (int)game->id;
        const char* title = game->title ? game->title : "";
        ra_emit_kotlin_event(
            2,
            game_id,
            (int)summary.num_unlocked_achievements,
            (int)summary.num_core_achievements,
            title,
            hash_str
        );
        char msg[320];
        snprintf(msg, sizeof(msg), "RA Juego cargado: %s (ID %d | Hash: %s | %u/%u logros)", title,
                 game_id, hash_str[0] ? hash_str : "-",
                 summary.num_unlocked_achievements, summary.num_core_achievements);
        add_telemetry_log("RA", msg);
    } else {
        int effective_result = (result == RC_OK && (!game || game->id == 0)) ? RC_NO_GAME_LOADED : result;
        const char* err_str = (error_message && error_message[0]) ? error_message : rc_error_str(effective_result);
        LOGI("[rcheevos] Juego sin logros o hash no reconocido (%d, hash=%s): %s",
             effective_result, hash_str, err_str ? err_str : "none");
        char msg[320];
        snprintf(msg, sizeof(msg), "RA Hash/Carga no reconocida (code=%d | Hash: %s): %s",
                 effective_result, hash_str[0] ? hash_str : "-", err_str ? err_str : "unknown");
        add_telemetry_log("RA_HASH", msg);
        ra_emit_kotlin_event(6, effective_result, 0, 0, hash_str, err_str ? err_str : "");
    }
}

static void ra_ensure_client_locked() {
    if (!g_ra_client) {
        g_ra_client = rc_client_create(ra_read_memory, ra_server_call);
        if (g_ra_client) {
            rc_client_set_event_handler(g_ra_client, ra_event_handler);
            rc_client_enable_logging(g_ra_client, RC_CLIENT_LOG_LEVEL_WARN, ra_log_message);
            rc_client_set_allow_background_memory_reads(g_ra_client, 0);
        }
    }
}

void ra_on_core_memory_maps(const struct retro_memory_map* mmap) {
    std::lock_guard<std::mutex> lock(g_ra_mutex);
    g_ra_mem_descriptors.clear();
    g_ra_mem_addrspaces.clear();
    if (mmap && mmap->descriptors && mmap->num_descriptors > 0) {
        g_ra_mem_addrspaces.resize(mmap->num_descriptors);
        g_ra_mem_descriptors.resize(mmap->num_descriptors);
        for (unsigned i = 0; i < mmap->num_descriptors; ++i) {
            g_ra_mem_descriptors[i] = mmap->descriptors[i];
            if (mmap->descriptors[i].addrspace) {
                g_ra_mem_addrspaces[i] = mmap->descriptors[i].addrspace;
                g_ra_mem_descriptors[i].addrspace = g_ra_mem_addrspaces[i].c_str();
            } else {
                g_ra_mem_descriptors[i].addrspace = nullptr;
            }
        }
        g_ra_mem_map.descriptors = g_ra_mem_descriptors.data();
        g_ra_mem_map.num_descriptors = (unsigned)g_ra_mem_descriptors.size();
        g_ra_has_memory_map = true;
        if (g_ra_client && g_ra_console_id != 0 && g_game_loaded) {
            rc_libretro_memory_destroy(&g_ra_memory_regions);
            g_ra_memory_initialized = (rc_libretro_memory_init(
                &g_ra_memory_regions, &g_ra_mem_map, ra_get_core_memory_info, g_ra_console_id
            ) != 0);
        }
    } else {
        g_ra_mem_map.descriptors = nullptr;
        g_ra_mem_map.num_descriptors = 0;
        g_ra_has_memory_map = false;
    }
}

void ra_do_frame_locked() {
    std::lock_guard<std::mutex> lock(g_ra_mutex);
    if (!g_ra_enabled || !g_ra_client) return;
    if (!g_ra_memory_initialized && g_ra_console_id != 0 &&
        g_total_frames_executed.load(std::memory_order_relaxed) <= 60) {
        g_ra_memory_initialized = (rc_libretro_memory_init(
            &g_ra_memory_regions,
            g_ra_has_memory_map ? &g_ra_mem_map : nullptr,
            ra_get_core_memory_info,
            g_ra_console_id
        ) != 0);
    }
    if (rc_client_is_game_loaded(g_ra_client)) {
        rc_client_do_frame(g_ra_client);
    } else {
        rc_client_idle(g_ra_client);
    }
}

void ra_on_reset() {
    std::lock_guard<std::mutex> lock(g_ra_mutex);
    if (g_ra_client && rc_client_is_game_loaded(g_ra_client)) {
        rc_client_reset(g_ra_client);
    }
}

void ra_on_unload_game_or_core() {
    std::lock_guard<std::mutex> lock(g_ra_mutex);
    g_ra_console_id = 0;
    g_ra_memory_initialized = false;
    rc_libretro_memory_destroy(&g_ra_memory_regions);
    g_ra_mem_descriptors.clear();
    g_ra_mem_addrspaces.clear();
    g_ra_mem_map.descriptors = nullptr;
    g_ra_mem_map.num_descriptors = 0;
    g_ra_has_memory_map = false;
    if (g_ra_client) {
        rc_client_unload_game(g_ra_client);
    }
}

extern "C" {

JNIEXPORT jint JNICALL
JNI_OnLoad(JavaVM *vm, void *reserved) {
    (void)reserved;
    g_ra_jvm = vm;
    return JNI_VERSION_1_6;
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeRaSetConfig(
    JNIEnv *env, jobject thiz, jboolean enabled, jboolean hardcore, jstring username, jstring token
) {
    (void)thiz;
    ra_init_jni(env);
    std::string new_user;
    std::string new_token;
    if (username) {
        const char* u = env->GetStringUTFChars(username, nullptr);
        if (u) { new_user = u; env->ReleaseStringUTFChars(username, u); }
    }
    if (token) {
        const char* t = env->GetStringUTFChars(token, nullptr);
        if (t) { new_token = t; env->ReleaseStringUTFChars(token, t); }
    }

    std::lock_guard<std::mutex> lock(g_ra_mutex);
    bool creds_changed = (g_ra_username != new_user || g_ra_token != new_token);
    g_ra_enabled = (enabled == JNI_TRUE);
    g_ra_hardcore = (hardcore == JNI_TRUE);
    g_ra_username = new_user;
    g_ra_token = new_token;

    if (!g_ra_enabled || g_ra_username.empty() || g_ra_token.empty()) {
        if (g_ra_client) {
            rc_client_unload_game(g_ra_client);
            rc_client_logout(g_ra_client);
        }
        return;
    }

    ra_ensure_client_locked();
    if (!g_ra_client) return;

    rc_client_set_hardcore_enabled(g_ra_client, g_ra_hardcore ? 1 : 0);
    const rc_client_user_t* cur_user = rc_client_get_user_info(g_ra_client);
    if (!cur_user || creds_changed) {
        rc_client_begin_login_with_token(
            g_ra_client,
            g_ra_username.c_str(),
            g_ra_token.c_str(),
            ra_login_callback,
            nullptr
        );
    }
}

JNIEXPORT jboolean JNICALL
Java_com_example_NativeLibretro_nativeRaLoadGame(
    JNIEnv *env, jobject thiz, jint consoleId, jstring romPath, jbyteArray romData
) {
    (void)thiz;
    ra_init_jni(env);
    std::lock_guard<std::recursive_mutex> core_lock(g_core_mutex);
    std::lock_guard<std::mutex> lock(g_ra_mutex);

    if (!g_ra_enabled || g_ra_username.empty() || g_ra_token.empty() || consoleId <= 0 || !g_game_loaded) {
        return JNI_FALSE;
    }

    ra_ensure_client_locked();
    if (!g_ra_client) return JNI_FALSE;

    rc_client_set_hardcore_enabled(g_ra_client, g_ra_hardcore ? 1 : 0);
    if (!rc_client_get_user_info(g_ra_client)) {
        rc_client_begin_login_with_token(
            g_ra_client,
            g_ra_username.c_str(),
            g_ra_token.c_str(),
            ra_login_callback,
            nullptr
        );
    }

    g_ra_console_id = (uint32_t)consoleId;
    rc_libretro_memory_destroy(&g_ra_memory_regions);
    g_ra_memory_initialized = (rc_libretro_memory_init(
        &g_ra_memory_regions,
        g_ra_has_memory_map ? &g_ra_mem_map : nullptr,
        ra_get_core_memory_info,
        g_ra_console_id
    ) != 0);

    const char* c_path = romPath ? env->GetStringUTFChars(romPath, nullptr) : nullptr;
    jsize size = 0;
    jbyte* bytes = nullptr;
    if (romData) {
        size = env->GetArrayLength(romData);
        if (size > 0) {
            bytes = env->GetByteArrayElements(romData, nullptr);
        }
    }

    rc_client_begin_identify_and_load_game(
        g_ra_client,
        g_ra_console_id,
        c_path,
        (const uint8_t*)bytes,
        (size_t)size,
        ra_load_game_callback,
        nullptr
    );

    if (bytes) env->ReleaseByteArrayElements(romData, bytes, JNI_ABORT);
    if (c_path) env->ReleaseStringUTFChars(romPath, c_path);
    return JNI_TRUE;
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeRaUnloadGame(JNIEnv *env, jobject thiz) {
    (void)env;
    (void)thiz;
    ra_on_unload_game_or_core();
}

JNIEXPORT void JNICALL
Java_com_example_NativeLibretro_nativeRaOnHttpResponse(
    JNIEnv *env, jobject thiz, jlong requestId, jint statusCode, jbyteArray bodyBytes
) {
    (void)thiz;
    RaPendingHttpRequest pending{nullptr, nullptr};
    {
        std::lock_guard<std::mutex> lock(g_ra_mutex);
        auto it = g_ra_pending_requests.find((uint64_t)requestId);
        if (it == g_ra_pending_requests.end()) {
            return;
        }
        pending = it->second;
        g_ra_pending_requests.erase(it);
    }

    jsize len = bodyBytes ? env->GetArrayLength(bodyBytes) : 0;
    std::string body_str;
    if (bodyBytes && len > 0) {
        body_str.resize((size_t)len);
        env->GetByteArrayRegion(bodyBytes, 0, len, (jbyte*)body_str.data());
    }

    rc_api_server_response_t resp{};
    resp.http_status_code = (int)statusCode;
    resp.body = body_str.c_str();
    resp.body_length = (size_t)body_str.size();

    if (pending.callback) {
        std::lock_guard<std::mutex> lock(g_ra_mutex);
        pending.callback(&resp, pending.callback_data);
    }
}

static std::string ra_json_escape(const char* s) {
    if (!s) return "";
    std::string out;
    out.reserve(strlen(s) + 8);
    for (const unsigned char* p = (const unsigned char*)s; *p; ++p) {
        unsigned char c = *p;
        switch (c) {
            case '\"': out += "\\\""; break;
            case '\\': out += "\\\\"; break;
            case '\b': out += "\\b"; break;
            case '\f': out += "\\f"; break;
            case '\n': out += "\\n"; break;
            case '\r': out += "\\r"; break;
            case '\t': out += "\\t"; break;
            default:
                if (c < 0x20) {
                    char buf[8];
                    snprintf(buf, sizeof(buf), "\\u%04x", (unsigned int)c);
                    out += buf;
                } else {
                    out += (char)c;
                }
                break;
        }
    }
    return out;
}

JNIEXPORT jstring JNICALL
Java_com_example_NativeLibretro_nativeRaGetGameAchievementsJson(JNIEnv *env, jobject thiz) {
    (void)thiz;
    std::lock_guard<std::mutex> lock(g_ra_mutex);
    if (!g_ra_client || !rc_client_is_game_loaded(g_ra_client)) {
        return env->NewStringUTF("[]");
    }

    const rc_client_game_t* game = rc_client_get_game_info(g_ra_client);
    if (!game || game->id == 0) {
        return env->NewStringUTF("[]");
    }

    rc_client_achievement_list_t* list = rc_client_create_achievement_list(
        g_ra_client,
        RC_CLIENT_ACHIEVEMENT_CATEGORY_CORE,
        RC_CLIENT_ACHIEVEMENT_LIST_GROUPING_LOCK_STATE
    );
    if (!list) {
        return env->NewStringUTF("[]");
    }

    std::string json = "[";
    bool first = true;
    for (uint32_t b = 0; b < list->num_buckets; ++b) {
        const rc_client_achievement_bucket_t& bucket = list->buckets[b];
        const char* bucket_label = bucket.label ? bucket.label : "";
        for (uint32_t i = 0; i < bucket.num_achievements; ++i) {
            const rc_client_achievement_t* ach = bucket.achievements[i];
            if (!ach || ach->id >= 101000001u) continue;
            if (!first) json += ",";
            first = false;

            bool is_unlocked = (ach->unlocked != RC_CLIENT_ACHIEVEMENT_UNLOCKED_NONE);
            bool is_hardcore = ((ach->unlocked & RC_CLIENT_ACHIEVEMENT_UNLOCKED_HARDCORE) != 0);
            char num_buf[256];
            snprintf(
                num_buf,
                sizeof(num_buf),
                "{\"id\":%u,\"points\":%u,\"unlocked\":%s,\"unlockedHardcore\":%s,\"unlockTime\":%lld,\"state\":%u,\"type\":%u,\"measuredPercent\":%.1f",
                ach->id,
                ach->points,
                is_unlocked ? "true" : "false",
                is_hardcore ? "true" : "false",
                (long long)ach->unlock_time,
                (unsigned int)ach->state,
                (unsigned int)ach->type,
                (double)ach->measured_percent
            );
            json += num_buf;
            json += ",\"title\":\"";
            json += ra_json_escape(ach->title);
            json += "\",\"description\":\"";
            json += ra_json_escape(ach->description);
            json += "\",\"badgeName\":\"";
            json += ra_json_escape(ach->badge_name);
            json += "\",\"measuredProgress\":\"";
            json += ra_json_escape(ach->measured_progress);
            json += "\",\"bucketLabel\":\"";
            json += ra_json_escape(bucket_label);
            json += "\"}";
        }
    }
    json += "]";

    rc_client_destroy_achievement_list(list);
    return env->NewStringUTF(json.c_str());
}

JNIEXPORT jstring JNICALL
Java_com_example_NativeLibretro_nativeRaGenerateHash(
    JNIEnv *env, jobject thiz, jint consoleId, jstring romPath, jbyteArray romData
) {
    (void)thiz;
    if (consoleId <= 0) {
        return env->NewStringUTF("");
    }
    const char* c_path = romPath ? env->GetStringUTFChars(romPath, nullptr) : nullptr;
    jsize size = 0;
    jbyte* bytes = nullptr;
    if (romData) {
        size = env->GetArrayLength(romData);
        if (size > 0) {
            bytes = env->GetByteArrayElements(romData, nullptr);
        }
    }

    char hash[33] = {0};
    rc_hash_iterator_t iterator;
    rc_hash_initialize_iterator(&iterator, c_path ? c_path : "", (const uint8_t*)bytes, (size_t)size);
    int ok = rc_hash_generate(hash, (uint32_t)consoleId, &iterator);
    rc_hash_destroy_iterator(&iterator);

    if (bytes) env->ReleaseByteArrayElements(romData, bytes, JNI_ABORT);
    if (c_path) env->ReleaseStringUTFChars(romPath, c_path);

    if (ok == 0 || hash[0] == '\0') {
        return env->NewStringUTF("");
    }
    return env->NewStringUTF(hash);
}

} // extern "C"
