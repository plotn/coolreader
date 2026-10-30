
# Metadata for deploy script

PN="libjpeg"
PV="9.6.0"
# package revision: when patchset is changed (but not version), increase it
# when version changed, reset to "1".
REV="1"
SRCFILE="jpegsrc.v9f.tar.gz"
SHA512="7f733d79cf176c690dcf127352f9aa7ec48000455944f286faae606cdeada6f6865b4a3f9f01bda8947b5b1089bb3e52d2b56879b6e871279ec5cbd1829304dc"

URL="https://www.ijg.org/files/${SRCFILE}"

SOURCESDIR="jpeg-9f"

PATCHES="01-cmake-static.patch
		02-preconfigured.patch
		03-fix-warns.patch"
