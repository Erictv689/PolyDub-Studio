cmake_minimum_required(VERSION 3.22.1)
project(polydub_whisper)

include(FetchContent)
set(WHISPER_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(WHISPER_CURL OFF CACHE BOOL "" FORCE)

FetchContent_Declare(
    whispercpp
    GIT_REPOSITORY https://github.com/ggml-org/whisper.cpp.git
    GIT_TAG v1.7.6
    GIT_SHALLOW TRUE
)
FetchContent_MakeAvailable(whispercpp)

add_library(polydub_whisper SHARED whisper_jni.cpp)
target_include_directories(polydub_whisper PRIVATE ${whispercpp_SOURCE_DIR}/include ${whispercpp_SOURCE_DIR}/ggml/include)
target_link_libraries(polydub_whisper PRIVATE whisper android log)
target_compile_options(polydub_whisper PRIVATE -O3)
