/*
 * Hand-written replacement for the header that iperf's ./configure generates.
 *
 * Every entry is a feature that bionic and the Linux kernel headers provide on
 * the minimum API level of this app. Left out on purpose:
 *  - HAVE_SSL:                      iperf3 user authentication is not supported
 *  - HAVE_SCTP_H, HAVE_FLOWLABEL:   not exposed by the app
 *  - HAVE_UDP_SEGMENT, HAVE_UDP_GRO: only used with --gsro, which is never passed
 */
#pragma once

#define PACKAGE_NAME "iperf"
#define PACKAGE_VERSION "3.22.2"
#define PACKAGE_STRING "iperf 3.22.2"
#define PACKAGE_BUGREPORT "https://github.com/esnet/iperf"
#define PACKAGE_URL "https://software.es.net/iperf/"

#define STDC_HEADERS 1
#define HAVE_ENDIAN_H 1
#define HAVE_INTTYPES_H 1
#define HAVE_LINUX_TCP_H 1
#define HAVE_POLL_H 1
#define HAVE_STDATOMIC_H 1
#define HAVE_STDINT_H 1
#define HAVE_STDIO_H 1
#define HAVE_STDLIB_H 1
#define HAVE_STRINGS_H 1
#define HAVE_STRING_H 1
#define HAVE_SYS_SOCKET_H 1
#define HAVE_SYS_STAT_H 1
#define HAVE_SYS_TYPES_H 1
#define HAVE_UNISTD_H 1

#define HAVE_CLOCK_GETTIME 1
#define HAVE_CLOCK_NANOSLEEP 1
#define HAVE_CPU_AFFINITY 1
#define HAVE_DAEMON 1
#define HAVE_GETLINE 1
#define HAVE_NANOSLEEP 1
#define HAVE_PTHREAD 1
#define HAVE_SCHED_SETAFFINITY 1
#define HAVE_SENDFILE 1

#define CAN_BIND_TO_DEVICE 1
#define HAVE_DONT_FRAGMENT 1
#define HAVE_IP_MTU_DISCOVER 1
#define HAVE_MSG_TRUNC 1
#define HAVE_SO_BINDTODEVICE 1
#define HAVE_SO_MAX_PACING_RATE 1
#define HAVE_TCP_CONGESTION 1
#define HAVE_TCP_INFO_SND_WND 1
#define HAVE_TCP_KEEPALIVE 1
#define HAVE_TCP_USER_TIMEOUT 1
