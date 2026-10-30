
# Metadata for deploy script

PN="libpng"
PV="1.6.59"
# package revision: when patchset is changed (but not version), increase it
# when version changed, reset to "1".
REV="1"
SRCFILE="${PN}-${PV}.tar.xz"
SHA512="e7d9d1b5f7648213ff5daf20789eda9400da7a23af9c9b0a6668e72dae69bd8944fc71c76a5ff2ed70dcb2cb74bb680020763a0a5914120ee5a3910df575fbf6"

URL="https://download.sourceforge.net/${PN}/${PN}-${PV}.tar.xz"

SOURCESDIR="${PN}-${PV}"

# 01-cmake-static-r1.patch (desktop cmake build only) does not apply to 1.6.59 and needs rework
PATCHES="02-zlib-vernum-warning.patch"
