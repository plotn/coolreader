project(local_hwy)

set(HWY_SRC_DIR ${PROJECT_SOURCE_DIR}/../../../../thirdparty/${REPO_HIGHWAY_SRCDIR})

include_directories(${HWY_SRC_DIR})

# Same source list as HWY_SOURCES in highway's CMakeLists.txt (needed by libjxl)
set(HWY_SRC_FILES
    ${HWY_SRC_DIR}/hwy/abort.cc
    ${HWY_SRC_DIR}/hwy/aligned_allocator.cc
    ${HWY_SRC_DIR}/hwy/nanobenchmark.cc
    ${HWY_SRC_DIR}/hwy/per_target.cc
    ${HWY_SRC_DIR}/hwy/print.cc
    ${HWY_SRC_DIR}/hwy/targets.cc
    ${HWY_SRC_DIR}/hwy/timer.cc
)

add_library(local_hwy STATIC ${HWY_SRC_FILES})
set_target_properties(local_hwy PROPERTIES CXX_STANDARD 17 CXX_STANDARD_REQUIRED ON)
