
project(local_md4c)

set(MD4C_SRC_DIR ${PROJECT_SOURCE_DIR}/../../../../thirdparty_unman/md4c/src)

add_definitions(-DMD4C_USE_UTF8)

set(MD4C_SRC_FILES
    ${MD4C_SRC_DIR}/md4c.c
    ${MD4C_SRC_DIR}/md4c-html.c
    ${MD4C_SRC_DIR}/entity.c
)

add_library(local_md4c STATIC ${MD4C_SRC_FILES})
