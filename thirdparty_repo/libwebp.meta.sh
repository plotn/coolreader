
# Metadata for deploy script

PN="libwebp"
PV="1.6.0"
# package revision: when patchset is changed (but not version), increase it
# when version changed, reset to "1".
REV="1"
SRCFILE="${PN}-${PV}.tar.gz"
SHA512="5c159d9760efcb92749092536daada22c0a73c20926c76097a5f0448ddbf874cf761324ca97925ca5f578b30477564b2b072b47667e504673797128b31cafcbf"

URL="https://storage.googleapis.com/downloads.webmproject.org/releases/webp/${SRCFILE}"

SOURCESDIR="${PN}-${PV}"

PATCHES=
