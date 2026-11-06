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

#include "../include/fb3fmt.h"
#include "../include/lvtinydom.h"
#include "../include/fb2def.h"
#include "../include/lvstreamutils.h"
#include "../include/lvcontainer.h"
#include "../include/lvcontaineriteminfo.h"
#include "../include/lvxmlparser.h"
#include "../include/crlog.h"

static const lChar32 * const fb3_BodyContentType = U"application/fb3-body+xml";
static const lChar32 * const fb3_DescriptionContentType = U"application/fb3-description+xml";
static const lChar32 * const fb3_CoverRelationship = U"http://schemas.openxmlformats.org/package/2006/relationships/metadata/thumbnail";
static const lChar32 * const fb3_ImageRelationship = U"http://www.fictionbook.org/FictionBook3/relationships/image";

bool DetectFb3Format( LVStreamRef stream )
{
    LVContainerRef m_arc = LVOpenArchieve( stream );
    if ( m_arc.isNull() )
        return false; // not a ZIP archive

    OpcPackage package(m_arc);

    return package.partExist(package.getContentPartName(fb3_BodyContentType));
}

class fb3DomWriter : public LVXMLParserCallback
{
private:
    fb3ImportContext *m_context;
    ldomDocumentWriter *m_parent;
    bool m_checkRole;
protected:
    void writeDescription();
public:
    /// constructor
    fb3DomWriter(ldomDocumentWriter * parent, fb3ImportContext *importContext ) :
        m_context(importContext), m_parent(parent), m_checkRole(false)
    {
    }
    // LVXMLParserCallback interface
public:
    ldomNode *OnTagOpen(const lChar32 *nsname, const lChar32 *tagname);
    /// called on closing tag
    void OnTagClose( const lChar32 * nsname, const lChar32 * tagname, bool self_closing_tag=false );
    void OnTagBody();
    void OnAttribute(const lChar32 *nsname, const lChar32 *attrname, const lChar32 *attrvalue);

    lUInt32 getFlags() { return m_parent->getFlags(); }
    void setFlags(lUInt32 flags) { m_parent->setFlags(flags); }
    void OnEncoding(const lChar32 *name, const lChar32 *table) { m_parent->OnEncoding(name, table); }
    void OnStart(LVFileFormatParser *parser) { m_parent->OnStart(parser); }
    void OnStop() { m_parent->OnStop(); }
    void OnText(const lChar32 *text, int len, lUInt32 flags) {  m_parent->OnText(text, len, flags); }
    bool OnBlob(lString32 name, const lUInt8 *data, int size) { return m_parent->OnBlob(name, data, size); }
    void OnDocProperty(const char *name, lString8 value)  { m_parent->OnDocProperty(name, value);  }
};

static void loadPackageStyles( LVContainerRef arc, ldomDocument * doc )
{
    if ( arc.isNull() || !doc )
        return;
    for ( int i = 0; i < arc->GetObjectCount(); i++ ) {
        const LVContainerItemInfo * info = arc->GetObjectInfo( i );
        if ( !info || info->IsContainer() )
            continue;
        lString32 name = info->GetName();
        if ( name.length() < 5 )
            continue;
        lString32 ext = name.substr( name.length() - 4 );
        ext.lowercase();
        if ( ext != U".css" )
            continue;
        LVStreamRef stream = arc->OpenStream( name.c_str(), LVOM_READ );
        if ( stream.isNull() )
            continue;
        lString8 css;
        char buf[4096];
        lvsize_t n = 0;
        while ( stream->Read( buf, sizeof(buf), &n ) == LVERR_OK && n > 0 )
            css.append( buf, (int)n );
        if ( !css.empty() )
            doc->getStyleSheet()->parse( css.c_str(), false );
    }
}

bool ImportFb3Document( LVStreamRef stream, ldomDocument * doc, LVDocViewCallback * progressCallback, CacheLoadingCallback * formatCallback )
{
    LVContainerRef arc = LVOpenArchieve( stream );
    if ( arc.isNull() )
        return false; // not a ZIP archive

    OpcPackage package(arc);

    fb3ImportContext context(&package);

    doc->setContainer(arc);

    package.readCoreProperties(doc->getProps());

    ldomDocument * descDoc = context.getDescription();

    if ( descDoc ) {
        lString32 language = descDoc->textFromXPath( cs32("fb3-description/lang") );
        doc->getProps()->setString(DOC_PROP_LANGUAGE, language);
        lString32 title = descDoc->textFromXPath( cs32("fb3-description/title/main") );
        if ( !title.empty() )
            doc->getProps()->setString(DOC_PROP_TITLE, title);
        lString32 annotation = descDoc->textFromXPath( cs32("fb3-description/annotation") );
        if ( !annotation.empty() )
            doc->getProps()->setString(DOC_PROP_DESCRIPTION, annotation);
        lString32 authors;
        for ( int i = 1; i < 30; i++ ) {
            ldomNode * item = descDoc->nodeFromXPath( lString32("fb3-description/fb3-relations/subject[")
                    << fmt::decimal(i) << "]" );
            if ( !item )
                break;
            if ( item->getAttributeValue( U"link" ) == U"author" ) {
                lString32 name = descDoc->textFromXPath( lString32("fb3-description/fb3-relations/subject[")
                        << fmt::decimal(i) << "]/title/main" );
                if ( !name.empty() ) {
                    if ( !authors.empty() )
                        authors << " | ";
                    authors << name;
                }
            }
        }
        if ( !authors.empty() )
            doc->getProps()->setString(DOC_PROP_AUTHORS, authors);
    } else {
        CRLog::error("Couldn't parse description doc");
    }

#if BUILD_LITE!=1
    if ( doc->openFromCache(formatCallback) ) {
        if ( progressCallback ) {
            progressCallback->OnLoadFileEnd( );
        }
        return true;
    }
#endif

    loadPackageStyles( arc, doc );

    LVStreamRef bookStream = context.openBook();
    if ( bookStream.isNull() ) {
        CRLog::error("Couldn't read a book");
        return false;
    }

    ldomDocumentWriter writer(doc);
    fb3DomWriter fb3Writer(&writer, &context);
    LVFileFormatParser * parser = new LVXMLParser(bookStream, &fb3Writer);

    bool ret = parser->Parse();
    delete parser;

    if ( !ret ) {
        CRLog::error("Couldn't parse a book");
    }

    if ( progressCallback ) {
        progressCallback->OnLoadFileEnd( );
        doc->compact();
        doc->dumpStatistics();
    }

    return ret;
}

fb3ImportContext::fb3ImportContext(OpcPackage *package) : m_package(package), m_descDoc(NULL)
{
}

fb3ImportContext::~fb3ImportContext()
{
    if(m_descDoc)
        delete  m_descDoc;
}

lString32 fb3ImportContext::geImageTarget(const lString32 relationId) {
    return m_bookPart->getRelatedPartName(fb3_ImageRelationship, relationId);
}

LVStreamRef fb3ImportContext::openBook() {
    m_bookPart = m_package->getContentPart(fb3_BodyContentType);
    m_coverImage = m_package->getRelatedPartName(fb3_CoverRelationship);
    return m_bookPart->open();
}

ldomDocument *fb3ImportContext::getDescription()
{
    if( !m_descDoc ) {
        LVStreamRef descStream = m_package->openContentPart(fb3_DescriptionContentType);

        if ( !descStream.isNull() ) {
            m_descDoc = LVParseXMLStream( descStream );
        }
    }
    return m_descDoc;
}

LVStreamRef GetFb3Coverpage(LVContainerRef arc)
{
    if ( arc.isNull() )
        return LVStreamRef(); // not a ZIP archive

    OpcPackage package(arc);
    return package.open(package.getRelatedPartName(fb3_CoverRelationship));
}

void fb3DomWriter::writeDescription()
{
    ldomDocument * desc = m_context->getDescription();
    auto writeTextTag = [this](const lChar32 * tag, const lString32 & text) {
        if ( text.empty() )
            return;
        m_parent->OnTagOpenNoAttr( NULL, tag );
        m_parent->OnText( text.c_str(), text.length(), 0 );
        m_parent->OnTagClose( NULL, tag );
    };
    auto writeAuthor = [this, &writeTextTag](const lString32 & name) {
        if ( name.empty() )
            return;
        m_parent->OnTagOpenNoAttr( NULL, U"author" );
        writeTextTag( U"nickname", name );
        m_parent->OnTagClose( NULL, U"author" );
    };

    m_parent->OnTagOpenNoAttr( NULL, U"description" );
    m_parent->OnTagOpenNoAttr( NULL, U"title-info" );

    lString32 title, annotation, lang, srcLang, bookDate;
    if ( desc ) {
        title = desc->textFromXPath( cs32("fb3-description/title/main") );
        annotation = desc->textFromXPath( cs32("fb3-description/annotation") );
        lang = desc->textFromXPath( cs32("fb3-description/lang") );
        srcLang = desc->textFromXPath( cs32("fb3-description/src-lang") );
        bookDate = desc->textFromXPath( cs32("fb3-description/written/date") );
    }

    // Genres from fb3-classification/subject.
    if ( desc ) {
        for ( int i = 1; i < 30; i++ ) {
            lString32 genre = desc->textFromXPath( lString32("fb3-description/fb3-classification/subject[")
                    << fmt::decimal(i) << "]" );
            if ( genre.empty() )
                break;
            writeTextTag( U"genre", genre );
        }
        // Authors/translators from fb3-relations/subject.
        for ( int i = 1; i < 30; i++ ) {
            ldomNode * item = desc->nodeFromXPath( lString32("fb3-description/fb3-relations/subject[")
                    << fmt::decimal(i) << "]" );
            if ( !item )
                break;
            lString32 role = item->getAttributeValue( U"link" );
            lString32 name = desc->textFromXPath( lString32("fb3-description/fb3-relations/subject[")
                    << fmt::decimal(i) << "]/title/main" );
            if ( role == U"author" )
                writeAuthor( name );
            else if ( role == U"translator" ) {
                m_parent->OnTagOpenNoAttr( NULL, U"translator" );
                writeTextTag( U"nickname", name );
                m_parent->OnTagClose( NULL, U"translator" );
            }
        }
    }

    writeTextTag( U"book-title", title );
    if ( !annotation.empty() ) {
        m_parent->OnTagOpenNoAttr( NULL, U"annotation" );
        writeTextTag( U"p", annotation );
        m_parent->OnTagClose( NULL, U"annotation" );
    }
    writeTextTag( U"lang", lang );
    writeTextTag( U"src-lang", srcLang );
    writeTextTag( U"date", bookDate );

    if ( !m_context->m_coverImage.empty() ) {
        m_parent->OnTagOpenNoAttr( NULL, U"coverpage" );
        m_parent->OnTagOpen(NULL, U"image");
        m_parent->OnAttribute(U"l", U"href", m_context->m_coverImage.c_str());
        m_parent->OnTagClose( NULL, U"image", true );
        m_parent->OnTagClose( NULL, U"coverpage" );
    }
    m_parent->OnTagClose( NULL, U"title-info" );
    m_parent->OnTagClose( NULL, U"description" );
}

ldomNode *fb3DomWriter::OnTagOpen(const lChar32 *nsname, const lChar32 *tagname)
{
    if( !lStr_cmp(tagname, "fb3-body") ) {
        m_parent->OnTagOpenNoAttr(NULL, U"FictionBook");
        writeDescription();
        tagname = U"body";
    } else if ( !lStr_cmp(tagname, "notes" )) {
         m_parent->OnTagClose(NULL, U"body");
         ldomNode *footnotesBody = m_parent->OnTagOpen(NULL,U"body");
         m_parent->OnAttribute(NULL, U"name", U"notes");
         m_parent->OnTagBody();
         return footnotesBody;
    } else if( !lStr_cmp(tagname, "notebody") ) {
        tagname = U"section";
    } else if( !lStr_cmp(tagname, "note") ) {
        m_checkRole = true;
        return m_parent->OnTagOpen(nsname, U"a");
    }
    return m_parent->OnTagOpen(nsname, tagname);
}

void fb3DomWriter::OnTagClose(const lChar32 *nsname, const lChar32 *tagname, bool self_closing_tag)
{
    if ( !lStr_cmp(tagname, "fb3-body") ) {
        m_parent->OnTagClose(NULL, U"body");
        tagname = U"FictionBook";
    } else if ( !lStr_cmp(tagname, "notebody") ) {
        tagname = U"section";
    } else if( !lStr_cmp(tagname, "note") ) {
        tagname = U"a";
    } else if ( !lStr_cmp(tagname, "notes" )) {
        tagname = U"body";
    }
    m_parent->OnTagClose(nsname, tagname, self_closing_tag);
}

void fb3DomWriter::OnTagBody()
{
    m_checkRole = false;
    m_parent->OnTagBody();
}

void fb3DomWriter::OnAttribute(const lChar32 *nsname, const lChar32 *attrname, const lChar32 *attrvalue)
{
    bool pass = true;

    if( !lStr_cmp(attrname, "href") ) {
        lString32 href(attrvalue);

        if ( href.pos(":") == -1 && href[0] != '#') {
            href = cs32("#") + href;
            m_parent->OnAttribute(nsname, attrname, href.c_str());
            pass = false;
        }
    } else if ( m_checkRole && !lStr_cmp(attrname, "role") ) {
        if( !lStr_cmp(attrvalue, "footnote") )
            m_parent->OnAttribute(NULL, U"type", U"note");
        else
            m_parent->OnAttribute(NULL, U"type", U"comment");
    } else if ( !lStr_cmp(attrname, "src") ) {
        lString32 target = m_context->geImageTarget(attrvalue);
        if( !target.empty() ) {
            m_parent->OnAttribute(nsname, attrname, target.c_str());
            pass = false;
        }
    }
    if ( pass) {
        m_parent->OnAttribute(nsname, attrname, attrvalue);
    }
}
