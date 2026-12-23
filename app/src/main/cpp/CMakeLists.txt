cmake_minimum_required(VERSION 3.22.1)
project(iperf3 C)

set(IPERF_SRC ${CMAKE_CURRENT_SOURCE_DIR}/third_party/iperf-3.22.2/src)

# An executable, not a library: the app starts it as a child process. It only carries a
# library name because that is what the installer extracts to an executable directory.
add_executable(iperf3
    launcher.c
    ${IPERF_SRC}/cjson.c
    ${IPERF_SRC}/dscp.c
    ${IPERF_SRC}/iperf_api.c
    ${IPERF_SRC}/iperf_auth.c
    ${IPERF_SRC}/iperf_client_api.c
    ${IPERF_SRC}/iperf_error.c
    ${IPERF_SRC}/iperf_locale.c
    ${IPERF_SRC}/iperf_pthread.c
    ${IPERF_SRC}/iperf_sctp.c
    ${IPERF_SRC}/iperf_server_api.c
    ${IPERF_SRC}/iperf_tcp.c
    ${IPERF_SRC}/iperf_time.c
    ${IPERF_SRC}/iperf_udp.c
    ${IPERF_SRC}/iperf_util.c
    ${IPERF_SRC}/main.c
    ${IPERF_SRC}/net.c
    ${IPERF_SRC}/tcp_info.c
    ${IPERF_SRC}/timer.c
    ${IPERF_SRC}/units.c
)

set_target_properties(iperf3 PROPERTIES PREFIX "lib" SUFFIX ".so")
set_source_files_properties(${IPERF_SRC}/main.c PROPERTIES COMPILE_DEFINITIONS "main=iperf_main")

target_include_directories(iperf3 PRIVATE config ${IPERF_SRC})
target_compile_definitions(iperf3 PRIVATE _GNU_SOURCE)
target_compile_options(iperf3 PRIVATE -std=gnu11)
target_link_libraries(iperf3 PRIVATE m)
target_link_options(iperf3 PRIVATE -Wl,-z,max-page-size=16384)
