
# Metadata for deploy script

PN="libunibreak"
# 7.0 is the last version with the incremental line breaking API
# (lb_init_break_context/lb_process_next_char/lb_get_char_class) used by crengine,
# it was removed in 8.0.
PV="7.0"
# package revision: when patchset is changed (but not version), increase it
# when version changed, reset to "1".
REV="1"
SRCFILE="${PN}-${PV}.tar.gz"
SHA512="2dec8aa5788486dcbe1f676d31a103f7a3f253a2bf4af7772b3f3019667b352aa04aae369e0838ce6d554b207a2d555738f3510bb1cfec65adcc8c4164aeb00b"

URL="https://github.com/adah1972/libunibreak/releases/download/libunibreak_${PV/./_}/${SRCFILE}"

SOURCESDIR="${PN}-${PV}"

# 01-add_lb_get_char_class.patch (from KOReader) is included upstream since 6.0
PATCHES="02-cmake-static.patch"
