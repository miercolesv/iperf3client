/*
 * Entry point of the iperf3 executable bundled with the app. It prepares the process for
 * running as a child of an Android app, then hands over to iperf's own main().
 */
#include <pthread.h>
#include <signal.h>
#include <stdio.h>
#include <string.h>
#include <unistd.h>

/* iperf's own main(), renamed through a compile definition in CMakeLists.txt. */
int iperf_main(int argc, char **argv);

/*
 * Ends the test once stdin closes, which happens when the app asks for it and also when the
 * app's process dies, so a test never outlives the app.
 *
 * iperf leaves its SIGTERM handler with longjmp(), which is only valid on the thread that
 * called setjmp(). The signal is therefore aimed at the main thread, not at the process.
 */
static void *stop_when_stdin_closes(void *main_thread) {
    char buffer[16];
    while (read(STDIN_FILENO, buffer, sizeof(buffer)) > 0) {
    }
    pthread_kill(*(pthread_t *) main_thread, SIGTERM);
    return NULL;
}

/* Starts the watcher with every signal blocked, so none is ever handled on its thread. */
static int start_stdin_watcher(pthread_t *main_thread) {
    sigset_t all, previous;
    sigfillset(&all);
    pthread_sigmask(SIG_SETMASK, &all, &previous);

    pthread_t watcher;
    int error = pthread_create(&watcher, NULL, stop_when_stdin_closes, main_thread);
    if (error == 0) {
        pthread_detach(watcher);
    }

    pthread_sigmask(SIG_SETMASK, &previous, NULL);
    return error;
}

/*
 * bionic has no pthread_cancel(), so iperf stops its worker threads by sending them SIGUSR1.
 * ART blocks that signal in every app process, and a child process inherits the signal mask
 * it was started with. Left blocked, the workers would never be interrupted and iperf could
 * hang when a test ends.
 */
static int unblock_worker_cancellation(void) {
    sigset_t signals;
    sigemptyset(&signals);
    sigaddset(&signals, SIGUSR1);
    return pthread_sigmask(SIG_UNBLOCK, &signals, NULL);
}

int main(int argc, char **argv) {
    static pthread_t main_thread;
    main_thread = pthread_self();

    int error = unblock_worker_cancellation();
    if (error == 0) {
        error = start_stdin_watcher(&main_thread);
    }
    if (error != 0) {
        fprintf(stderr, "launcher: %s\n", strerror(error));
        return 1;
    }
    return iperf_main(argc, argv);
}
