#define _GNU_SOURCE
#include <android/log.h>
#include <jni.h>
#include <dlfcn.h>
#include <fcntl.h>
#include <pthread.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>

/* Neutralize process-wide signal mutation inside ART JVM process */
#define main felishash_cli_main
static inline void (*felis_noop_signal(int s, void (*h)(int)))(int) {
    (void) s;
    (void) h;
    return SIG_DFL;
}
#define signal(s, h) felis_noop_signal((s), (h))

#include "main.c"

#undef signal
#undef main

static pthread_mutex_t g_run_mutex = PTHREAD_MUTEX_INITIALIZER;
static volatile int g_quit_requested = 0;

typedef struct {
    int argc;
    char **argv;
    int saved_out;
    int saved_err;
    int rc;
} felis_worker_args_t;

static void *felis_worker_thread(void *arg) {
    felis_worker_args_t *w = (felis_worker_args_t *) arg;
    w->rc = felishash_cli_main(w->argc, w->argv);
    fflush(stdout);
    fflush(stderr);
    dup2(w->saved_out, STDOUT_FILENO);
    dup2(w->saved_err, STDERR_FILENO);
    close(w->saved_out);
    close(w->saved_err);
    return NULL;
}

JNIEXPORT jint JNICALL
Java_com_felishash_app_engine_NativeHashcat_nativeRun(
    JNIEnv *env,
    jclass cls,
    jobjectArray jargs,
    jstring jsharedDir,
    jstring jexecPath,
    jstring jhomeDir,
    jstring jtmpDir,
    jobject jcallback
) {
    (void) cls;

    if (pthread_mutex_lock(&g_run_mutex) != 0) {
        return -1;
    }

    const char *shared_dir = jsharedDir ? (*env)->GetStringUTFChars(env, jsharedDir, NULL) : NULL;
    const char *exec_path  = jexecPath  ? (*env)->GetStringUTFChars(env, jexecPath, NULL)  : NULL;
    const char *home_dir   = jhomeDir   ? (*env)->GetStringUTFChars(env, jhomeDir, NULL)   : NULL;
    const char *tmp_dir    = jtmpDir    ? (*env)->GetStringUTFChars(env, jtmpDir, NULL)    : NULL;

    if (shared_dir) {
        setenv("HASHCAT_SHARED_DIR", shared_dir, 1);
        chdir(shared_dir);
    }
    if (exec_path) setenv("HASHCAT_EXEC_PATH", exec_path, 1);
    if (home_dir)  setenv("HOME", home_dir, 1);
    if (tmp_dir)   setenv("TMPDIR", tmp_dir, 1);

    if (shared_dir) (*env)->ReleaseStringUTFChars(env, jsharedDir, shared_dir);
    if (exec_path)  (*env)->ReleaseStringUTFChars(env, jexecPath, exec_path);
    if (home_dir)   (*env)->ReleaseStringUTFChars(env, jhomeDir, home_dir);
    if (tmp_dir)    (*env)->ReleaseStringUTFChars(env, jtmpDir, tmp_dir);

    /* Ensure libOpenCL.so is opened inside the app's classloader/sphal namespace */
    void *ocl_h = dlopen("libOpenCL.so", RTLD_NOW | RTLD_GLOBAL);
    if (!ocl_h) {
        ocl_h = dlopen("/vendor/lib64/libOpenCL.so", RTLD_NOW | RTLD_GLOBAL);
        if (!ocl_h) {
            const char *verr = dlerror();
            __android_log_print(ANDROID_LOG_WARN, "FelisHashJNI", "OpenCL preload unavailable: %s", verr ? verr : "unknown");
        }
    }

    jsize argc_jsize = (*env)->GetArrayLength(env, jargs);
    int argc = (int) argc_jsize;
    char **argv = (char **) calloc((size_t) argc + 1, sizeof(char *));
    if (!argv) {
        pthread_mutex_unlock(&g_run_mutex);
        return -1;
    }

    for (int i = 0; i < argc; i++) {
        jstring s = (jstring) (*env)->GetObjectArrayElement(env, jargs, i);
        const char *utf = (*env)->GetStringUTFChars(env, s, NULL);
        argv[i] = strdup(utf ? utf : "");
        if (utf) (*env)->ReleaseStringUTFChars(env, s, utf);
        (*env)->DeleteLocalRef(env, s);
    }

    int pipefd[2];
    if (pipe(pipefd) != 0) {
        for (int i = 0; i < argc; i++) free(argv[i]);
        free(argv);
        pthread_mutex_unlock(&g_run_mutex);
        return -1;
    }

    int saved_out = dup(STDOUT_FILENO);
    int saved_err = dup(STDERR_FILENO);
    dup2(pipefd[1], STDOUT_FILENO);
    dup2(pipefd[1], STDERR_FILENO);
    close(pipefd[1]);

    setvbuf(stdout, NULL, _IOLBF, 0);
    setvbuf(stderr, NULL, _IONBF, 0);

    sigterm_received = 0;
    sigterm_hashcat_ctx = NULL;
    g_quit_requested = 0;

    felis_worker_args_t wargs = {
        .argc = argc,
        .argv = argv,
        .saved_out = saved_out,
        .saved_err = saved_err,
        .rc = -1
    };

    jclass cb_cls = (*env)->GetObjectClass(env, jcallback);
    jmethodID on_chunk = (*env)->GetMethodID(env, cb_cls, "onOutputBytes", "([B)V");

    pthread_t worker;
    if (pthread_create(&worker, NULL, felis_worker_thread, &wargs) != 0) {
        dup2(saved_out, STDOUT_FILENO);
        dup2(saved_err, STDERR_FILENO);
        close(saved_out);
        close(saved_err);
        close(pipefd[0]);
        for (int i = 0; i < argc; i++) free(argv[i]);
        free(argv);
        pthread_mutex_unlock(&g_run_mutex);
        return -1;
    }

    char buf[4096];
    while (1) {
        if (g_quit_requested && sigterm_hashcat_ctx != NULL) {
            hashcat_session_quit(sigterm_hashcat_ctx);
            g_quit_requested = 0;
        }
        ssize_t n = read(pipefd[0], buf, sizeof(buf));
        if (n <= 0) break;
        if (on_chunk) {
            jbyteArray arr = (*env)->NewByteArray(env, (jsize) n);
            if (arr) {
                (*env)->SetByteArrayRegion(env, arr, 0, (jsize) n, (const jbyte *) buf);
                (*env)->CallVoidMethod(env, jcallback, on_chunk, arr);
                (*env)->DeleteLocalRef(env, arr);
                if ((*env)->ExceptionCheck(env)) {
                    (*env)->ExceptionClear(env);
                }
            }
        }
    }
    close(pipefd[0]);

    pthread_join(worker, NULL);

    for (int i = 0; i < argc; i++) free(argv[i]);
    free(argv);

    pthread_mutex_unlock(&g_run_mutex);
    return (jint) wargs.rc;
}

JNIEXPORT void JNICALL
Java_com_felishash_app_engine_NativeHashcat_nativePause(JNIEnv *env, jclass cls) {
    (void) env; (void) cls;
    hashcat_ctx_t *ctx = sigterm_hashcat_ctx;
    if (ctx != NULL) {
        hashcat_session_pause(ctx);
    }
}

JNIEXPORT void JNICALL
Java_com_felishash_app_engine_NativeHashcat_nativeResume(JNIEnv *env, jclass cls) {
    (void) env; (void) cls;
    hashcat_ctx_t *ctx = sigterm_hashcat_ctx;
    if (ctx != NULL) {
        hashcat_session_resume(ctx);
    }
}

JNIEXPORT void JNICALL
Java_com_felishash_app_engine_NativeHashcat_nativeQuit(JNIEnv *env, jclass cls) {
    (void) env; (void) cls;
    g_quit_requested = 1;
    hashcat_ctx_t *ctx = sigterm_hashcat_ctx;
    if (ctx != NULL) {
        hashcat_session_quit(ctx);
    }
}
