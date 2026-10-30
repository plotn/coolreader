/* Hand-written equivalent of the CMake-generated export header (static build). */
#ifndef JXL_EXPORT_H
#define JXL_EXPORT_H
#define JXL_EXPORT
#define JXL_NO_EXPORT
#ifndef JXL_DEPRECATED
#define JXL_DEPRECATED __attribute__((__deprecated__))
#endif
#define JXL_DEPRECATED_EXPORT JXL_EXPORT JXL_DEPRECATED
#define JXL_DEPRECATED_NO_EXPORT JXL_NO_EXPORT JXL_DEPRECATED
#endif
