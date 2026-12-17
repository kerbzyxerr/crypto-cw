cmake_minimum_required(VERSION 3.20)
project(crypto_cw LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

find_package(OpenSSL 3 REQUIRED COMPONENTS Crypto)
find_package(SQLite3 REQUIRED)
if(NOT TARGET SQLite3::SQLite3)
    add_library(SQLite3::SQLite3 ALIAS SQLite::SQLite3)
endif()
find_package(PkgConfig REQUIRED)
pkg_check_modules(LIBEVENT REQUIRED IMPORTED_TARGET libevent)
pkg_check_modules(JSONC REQUIRED IMPORTED_TARGET json-c)

function(cw_warnings target)
    target_compile_options(${target} PRIVATE -Wall -Wextra -Wpedantic)
endfunction()

add_library(cw_crypto STATIC
    common/crypto.cpp
    crypto/cipher.cpp
    crypto/container.cpp
    crypto/file.cpp
    crypto/magenta.cpp
    crypto/rc6.cpp
)
target_include_directories(cw_crypto PUBLIC "${PROJECT_SOURCE_DIR}")
target_link_libraries(cw_crypto PRIVATE OpenSSL::Crypto)
cw_warnings(cw_crypto)

add_library(cw_transport STATIC common/http.cpp common/io.cpp)
target_link_libraries(cw_transport PUBLIC cw_crypto PkgConfig::LIBEVENT PkgConfig::JSONC)
cw_warnings(cw_transport)

add_executable(crypto-server server/main.cpp server/database.cpp)
target_link_libraries(crypto-server PRIVATE cw_transport OpenSSL::Crypto SQLite3::SQLite3)
cw_warnings(crypto-server)

add_executable(crypto-client client/main.cpp)
target_link_libraries(crypto-client PRIVATE cw_transport)
cw_warnings(crypto-client)

include(CTest)
if(BUILD_TESTING)
    add_executable(crypto-tests tests/main.cpp)
    target_link_libraries(crypto-tests PRIVATE cw_crypto)
    cw_warnings(crypto-tests)
    add_test(NAME crypto-tests COMMAND crypto-tests)
endif()
