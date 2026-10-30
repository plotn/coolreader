
# Metadata for deploy script

PN="highway"
PV="1.2.0"
# package revision: when patchset is changed (but not version), increase it
# when version changed, reset to "1".
REV="1"
SRCFILE="${PV}.tar.gz"
SHA512="e94b9cc51c81157ccd6bf4d6163445b1acc1a2667dc2650d1c4aea0a5021989c08dafcb92564fcbecb9445ab2f1779051260be2f5b29c3932803b8a42ed2f824"

# Version pinned by libjxl 0.12.0 (deps.sh)
URL="https://github.com/google/highway/archive/refs/tags/${SRCFILE}"

SOURCESDIR="${PN}-${PV}"

PATCHES=
