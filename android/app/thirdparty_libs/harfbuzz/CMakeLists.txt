
project(local_harfbuzz)

set(HARFBUZZ_SRC_DIR ${PROJECT_SOURCE_DIR}/../../../../thirdparty/${REPO_HARFBUZZ_SRCDIR})
set(HARFBUZZ_CONFIG_DIR ${PROJECT_SOURCE_DIR})

include_directories(${CMAKE_CURRENT_SOURCE_DIR})
include_directories(${HARFBUZZ_CONFIG_DIR})

add_definitions(-DHAVE_CONFIG_H=1)
# newer clang (NDK r30) treats -Wcast-function-type as strict, which hb.hh promotes to error
add_definitions(-DHB_NO_PRAGMA_GCC_DIAGNOSTIC_ERROR=1)

# amalgamated build of the harfbuzz core library (with hb-ft, without subset/raster/vector)
set(HARFBUZZ_SRC_FILES
    ${HARFBUZZ_SRC_DIR}/src/harfbuzz.cc
)

add_library(local_harfbuzz STATIC ${HARFBUZZ_SRC_FILES})
