cmake_minimum_required(VERSION 3.20)
project(crypto_cw LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

function(cw_warnings target)
    target_compile_options(${target} PRIVATE -Wall -Wextra -Wpedantic)
endfunction()

add_library(cw_crypto STATIC
    crypto/cipher.cpp
    crypto/magenta.cpp
    crypto/rc6.cpp
)
target_include_directories(cw_crypto PUBLIC "${PROJECT_SOURCE_DIR}")
cw_warnings(cw_crypto)
