project(local_webp)

set(WEBP_SRC_DIR ${PROJECT_SOURCE_DIR}/../../../../thirdparty/${REPO_LIBWEBP_SRCDIR})

include_directories(${WEBP_SRC_DIR})
include_directories(${WEBP_SRC_DIR}/src)

# Only decoder & demuxer are built (see libwebp's Android.mk: dec_srcs, dsp_dec_srcs, utils_dec_srcs, demux_srcs).
# SIMD sources are guarded by libwebp itself (WEBP_USE_NEON, WEBP_USE_SSE2, ...),
# so they compile to nothing when the target doesn't support them.
add_definitions(-DHAVE_MALLOC_H -DHAVE_PTHREAD -DWEBP_USE_THREAD)

set(WEBP_SRC_FILES
    ${WEBP_SRC_DIR}/src/dec/alpha_dec.c
    ${WEBP_SRC_DIR}/src/dec/buffer_dec.c
    ${WEBP_SRC_DIR}/src/dec/frame_dec.c
    ${WEBP_SRC_DIR}/src/dec/idec_dec.c
    ${WEBP_SRC_DIR}/src/dec/io_dec.c
    ${WEBP_SRC_DIR}/src/dec/quant_dec.c
    ${WEBP_SRC_DIR}/src/dec/tree_dec.c
    ${WEBP_SRC_DIR}/src/dec/vp8_dec.c
    ${WEBP_SRC_DIR}/src/dec/vp8l_dec.c
    ${WEBP_SRC_DIR}/src/dec/webp_dec.c
    ${WEBP_SRC_DIR}/src/demux/anim_decode.c
    ${WEBP_SRC_DIR}/src/demux/demux.c
    ${WEBP_SRC_DIR}/src/dsp/alpha_processing.c
    ${WEBP_SRC_DIR}/src/dsp/alpha_processing_mips_dsp_r2.c
    ${WEBP_SRC_DIR}/src/dsp/alpha_processing_neon.c
    ${WEBP_SRC_DIR}/src/dsp/alpha_processing_sse2.c
    ${WEBP_SRC_DIR}/src/dsp/alpha_processing_sse41.c
    ${WEBP_SRC_DIR}/src/dsp/cpu.c
    ${WEBP_SRC_DIR}/src/dsp/dec.c
    ${WEBP_SRC_DIR}/src/dsp/dec_clip_tables.c
    ${WEBP_SRC_DIR}/src/dsp/dec_mips32.c
    ${WEBP_SRC_DIR}/src/dsp/dec_mips_dsp_r2.c
    ${WEBP_SRC_DIR}/src/dsp/dec_msa.c
    ${WEBP_SRC_DIR}/src/dsp/dec_neon.c
    ${WEBP_SRC_DIR}/src/dsp/dec_sse2.c
    ${WEBP_SRC_DIR}/src/dsp/dec_sse41.c
    ${WEBP_SRC_DIR}/src/dsp/filters.c
    ${WEBP_SRC_DIR}/src/dsp/filters_mips_dsp_r2.c
    ${WEBP_SRC_DIR}/src/dsp/filters_msa.c
    ${WEBP_SRC_DIR}/src/dsp/filters_neon.c
    ${WEBP_SRC_DIR}/src/dsp/filters_sse2.c
    ${WEBP_SRC_DIR}/src/dsp/lossless.c
    ${WEBP_SRC_DIR}/src/dsp/lossless_mips_dsp_r2.c
    ${WEBP_SRC_DIR}/src/dsp/lossless_msa.c
    ${WEBP_SRC_DIR}/src/dsp/lossless_neon.c
    ${WEBP_SRC_DIR}/src/dsp/lossless_sse2.c
    ${WEBP_SRC_DIR}/src/dsp/lossless_sse41.c
    ${WEBP_SRC_DIR}/src/dsp/rescaler.c
    ${WEBP_SRC_DIR}/src/dsp/rescaler_mips32.c
    ${WEBP_SRC_DIR}/src/dsp/rescaler_mips_dsp_r2.c
    ${WEBP_SRC_DIR}/src/dsp/rescaler_msa.c
    ${WEBP_SRC_DIR}/src/dsp/rescaler_neon.c
    ${WEBP_SRC_DIR}/src/dsp/rescaler_sse2.c
    ${WEBP_SRC_DIR}/src/dsp/upsampling.c
    ${WEBP_SRC_DIR}/src/dsp/upsampling_mips_dsp_r2.c
    ${WEBP_SRC_DIR}/src/dsp/upsampling_msa.c
    ${WEBP_SRC_DIR}/src/dsp/upsampling_neon.c
    ${WEBP_SRC_DIR}/src/dsp/upsampling_sse2.c
    ${WEBP_SRC_DIR}/src/dsp/upsampling_sse41.c
    ${WEBP_SRC_DIR}/src/dsp/yuv.c
    ${WEBP_SRC_DIR}/src/dsp/yuv_mips32.c
    ${WEBP_SRC_DIR}/src/dsp/yuv_mips_dsp_r2.c
    ${WEBP_SRC_DIR}/src/dsp/yuv_neon.c
    ${WEBP_SRC_DIR}/src/dsp/yuv_sse2.c
    ${WEBP_SRC_DIR}/src/dsp/yuv_sse41.c
    ${WEBP_SRC_DIR}/src/utils/bit_reader_utils.c
    ${WEBP_SRC_DIR}/src/utils/color_cache_utils.c
    ${WEBP_SRC_DIR}/src/utils/filters_utils.c
    ${WEBP_SRC_DIR}/src/utils/huffman_utils.c
    ${WEBP_SRC_DIR}/src/utils/palette.c
    ${WEBP_SRC_DIR}/src/utils/quant_levels_dec_utils.c
    ${WEBP_SRC_DIR}/src/utils/random_utils.c
    ${WEBP_SRC_DIR}/src/utils/rescaler_utils.c
    ${WEBP_SRC_DIR}/src/utils/thread_utils.c
    ${WEBP_SRC_DIR}/src/utils/utils.c
)

add_library(local_webp STATIC ${WEBP_SRC_FILES})
