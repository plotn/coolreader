/*
 * KnownReader - fork of CoolReader.
 * Copyright (C) 2000-2026 Vadim Lopatin (buggins) and CoolReader contributors.
 * Copyright (C) 2018-2026 Yuri Plotnikov and KnownReader contributors.
 *
 * Licensed under the GNU GPL, version 2 or (at your option) any later version.
 * License clarification and contributor permissions:
 * https://github.com/buggins/coolreader/issues/338
 * Related projects: CoolReader, coolreader-ng / crengine-ng, KOReader.
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
#include <stdio.h>
int main( int argc, const char ** argv )
{
	if ( argc!=4 ) {
		printf("usage: crrcconv INFILE OUTFILE VARNAME\n");
		return -1;
	}
	FILE * in = fopen( argv[1], "rb" );
	FILE * out = fopen( argv[2], "wt" );
	if ( !in || !out ) {
		printf("Cannot open file(s)\n");
		return -2;
	}
	unsigned char buf[16];
	fprintf( out, "unsigned char %s[] = {\n", argv[3] );
	int sz = 0;
	for (;;) {
		int bytesRead = fread( buf, 1, 16, in );
		if ( bytesRead<=0 )
			break;
		sz += bytesRead;
		for ( int i=0; i<bytesRead; i++ )
			fprintf( out, "0x%02x,", buf[i] );
		fprintf( out, "\n" );
	}
	fprintf( out, "};\n" );
	fprintf( out, "int %s_size=%d;\n", argv[3], sz );
	fclose(in);
	fclose(out);
}
