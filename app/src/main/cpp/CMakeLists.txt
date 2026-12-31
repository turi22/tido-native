cmake_minimum_required(VERSION 3.18.1)
project(tido_aaudio LANGUAGES CXX)

add_library(tido_aaudio SHARED aaudio_bridge.cpp)
target_compile_options(tido_aaudio PRIVATE -Wall -Wno-unused-parameter -O2)

find_library(log-lib log)
find_library(dl-lib dl)
target_link_libraries(tido_aaudio ${log-lib} ${dl-lib})
