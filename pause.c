#define _POSIX_C_SOURCE 200809L
#include <time.h>

/* Rests the program for MILLISECONDS. */
void java_pause(double milliseconds) {
  if (milliseconds > 0) {
    double seconds = milliseconds / 1000, whole = (double)(time_t)seconds;
    struct timespec pause = {(time_t)whole, (long)((seconds - whole) * 1e9)};
    nanosleep(&pause, NULL);
  }
}
