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

#ifndef TINYDICT_H_INCLUDED
#define TINYDICT_H_INCLUDED

#include <stdlib.h>
#include <stdio.h>
#include <string.h>
#include <zlib.h>

/// dictinary data file forward declaration
class TinyDictDataFile;
/// dictionary index file forward declaration
class TinyDictIndexFile;
/// dictonary forward declaration
class TinyDictionary;

/// Word entry of index file
class TinyDictWord
{
    unsigned index;
    unsigned indexpos;
    unsigned start;
    unsigned size;
    char * word;
    TinyDictWord( unsigned _index, unsigned _indexpos, unsigned _start, unsigned _size, const char * _word )
    : index(_index)
    , indexpos(_indexpos)
    , start(_start)
    , size(_size)
    , word( strdup(_word) )
    {
    }
public:
    /// factory - reading from index file
    static TinyDictWord * read( FILE * f, unsigned index );

    // getters
    unsigned getIndexPos() const { return indexpos; }
    unsigned getIndex() const { return index; }
    unsigned getStart() const { return start; }
    unsigned getSize() const { return size; }
    const char * getWord() const { return word; }

    int compare( const char * str ) const;
    bool match( const char * str, bool exact ) const;

    ~TinyDictWord() { if ( word ) free( word ); }
};

/// word entry list
class TinyDictWordList
{
	TinyDictionary * dict;
    TinyDictWord ** list;
    int size;
    int count;
public:

	// article access functions
	/// set dictonary pointer list belongs to
	void setDict( TinyDictionary * p ) { dict = p; }
	/// returns word list's dictionary name
	const char * getDictionaryName();
	/// returns article for word by index
	const char * getArticle( int index );

	// search functions
	/// searches list position by prefix
    int find( const char * prefix );

	// word list functions
	/// returns number of words in list
    int length() { return count; }
	/// get item by index
    TinyDictWord * get( int index ) { return list[index]; }
	/// add word to list
    void add( TinyDictWord * word );
	/// clear list
    void clear();

	/// empty list constructor
    TinyDictWordList();
	/// destructor
    ~TinyDictWordList();
};

/// default mode: exact match
#define TINY_DICT_OPTION_EXACT_MATCH 0
/// search for words starting with specified pattern
#define TINY_DICT_OPTION_STARTS_WITH 1

class TinyDictionary
{
	char * name;
	TinyDictDataFile * data;
	TinyDictIndexFile * index;
public:
	/// searches dictionary for specified word, caller is responsible for deleting of returned object
    TinyDictWordList * find( const char * prefix, int options = 0 );
	/// returns short dictionary name
	const char * getDictionaryName();
	/// get dictionary data pointer
	TinyDictDataFile * getData() { return data; }
	/// get dictionary index pointer
	//TinyDictIndexFile * getIndex() { return index; }
	/// minimize memory usage
	void compact();
	/// open dictonary from files
	bool open( const char * indexfile, const char * datafile );
	/// empty dictinary constructor
	TinyDictionary();
	/// destructor
	~TinyDictionary();
};

/// dictionary search result list
class TinyDictResultList
{
    TinyDictWordList ** list;
    int size;
    int count;
public:

	// word list functions
	/// returns number of words in list
    int length() { return count; }
	/// get item by index
    TinyDictWordList * get( int index ) { return list[index]; }
	/// remove all dictionaries from list
	void clear();
	/// create empty list
	TinyDictResultList();
	/// destructor
	~TinyDictResultList();
	/// add item to list
	void add( TinyDictWordList * p );
};


/// dictionary list
class TinyDictionaryList
{
    TinyDictionary ** list;
    int size;
    int count;
public:
	/// search all dictionaries in list for specified pattern
	bool find( TinyDictResultList & result, const char * prefix, int options = 0 );

	// word list functions
	/// returns number of words in list
    int length() { return count; }
	/// get item by index
    TinyDictionary * get( int index ) { return list[index]; }
	/// remove all dictionaries from list
	void clear();
	/// create empty list
	TinyDictionaryList();
	/// destructor
	~TinyDictionaryList();
	/// try to open dictionary and add it to list
	bool add( const char * indexfile, const char * datafile );
};

#endif //TINYDICT_H_INCLUDED
