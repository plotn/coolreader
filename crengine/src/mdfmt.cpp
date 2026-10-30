/***************************************************************************
 *   Markdown support, ported from crengine-ng                             *
 *   Copyright (C) 2022,2024 Aleksey Chernov <valexlin@gmail.com>          *
 *                                                                         *
 *   This program is free software; you can redistribute it and/or         *
 *   modify it under the terms of the GNU General Public License           *
 *   as published by the Free Software Foundation; either version 2        *
 *   of the License, or (at your option) any later version.                *
 ***************************************************************************/

#include "../include/mdfmt.h"

#if USE_MD4C == 1

#include "../include/lvtinydom.h"
#include "../include/lvdocviewcallback.h"
#include "../include/lvstreamutils.h"
#include "../include/lvtextparser.h"
#include "../include/lvhtmlparser.h"
#include "../include/crlog.h"

#include <md4c-html.h>

#include <string.h>

#define TEXT_PARSER_CHUNK_SIZE 16384

bool DetectMarkdownFormat(LVStreamRef stream, const lString32& fileName) {
    // Check file extension
    lString32 nm = fileName;
    nm = nm.lowercase();
    if (!nm.endsWith(".md") && !nm.endsWith(".markdown"))
        return false;
    // Check file size
    lvsize_t sz = stream->GetSize();
    if (sz < 5 || sz > MARKDOWN_MAX_FILE_SIZE)
        return false;
    // Checking for compliance with the text format
    LVTextParser textParser(stream, NULL, true);
    bool res = textParser.CheckFormat();
    stream->SetPos(0);
    return res;
}

static void md4c_process_output(const MD_CHAR* chunk, MD_SIZE sz, void* userData) {
    lString8* htmlData = (lString8*)userData;
    htmlData->append(chunk, sz);
}

// crengine doesn't know <input> is a void element and would swallow the task text,
// so replace task list checkboxes with ballot box characters
static void replaceAll(lString8& str, const char* findStr, const char* replaceStr) {
    int findLen = (int)strlen(findStr);
    int p = str.pos(findStr);
    if (p < 0)
        return;
    lString8 res;
    int start = 0;
    while (p >= 0) {
        res.append(str.c_str() + start, p - start);
        res.append(replaceStr);
        start = p + findLen;
        p = str.pos(findStr, start);
    }
    res.append(str.c_str() + start, str.length() - start);
    str = res;
}

bool ImportMarkdownDocument(LVStreamRef stream, const lString32& fileName, ldomDocument* doc, LVDocViewCallback* progressCallback, CacheLoadingCallback* formatCallback) {
    if (doc->openFromCache(formatCallback, progressCallback)) {
        if (progressCallback) {
            progressCallback->OnLoadFileEnd();
        }
        return true;
    }
    // Read stream
    lString8 rawData;
    char buffer[TEXT_PARSER_CHUNK_SIZE];
    lvsize_t bytesRead = 0;
    stream->SetPos(0);
    while (stream->Read(buffer, TEXT_PARSER_CHUNK_SIZE, &bytesRead) == LVERR_OK) {
        rawData.append(buffer, (int)bytesRead);
        if (bytesRead < TEXT_PARSER_CHUNK_SIZE)
            break;
    }
    // Parse and convert to html
    lString32 title = LVExtractFilenameWithoutExtension(fileName);
    lString8 htmlData = cs8("<html><head><title>") + UnicodeToUtf8(title) + cs8("</title></head><body>");
    int parse_res = md_html(rawData.c_str(), rawData.length(), md4c_process_output, (void*)&htmlData,
                            MD_FLAG_COLLAPSEWHITESPACE | MD_FLAG_TABLES | MD_FLAG_TASKLISTS |
                                    MD_FLAG_STRIKETHROUGH | MD_FLAG_PERMISSIVEURLAUTOLINKS |
                                    MD_FLAG_PERMISSIVEEMAILAUTOLINKS | MD_FLAG_PERMISSIVEWWWAUTOLINKS |
                                    MD_FLAG_LATEXMATHSPANS,
                            0);
    rawData.clear();
    if (0 != parse_res) {
        CRLog::error("MD4C: Failed to parse Markdown document!");
        return false;
    }
    htmlData.append("</body></html>");
    // ballot box characters (U+2610/U+2611) are missing in many fonts, so plain text marks are used
    replaceAll(htmlData, "<input type=\"checkbox\" class=\"task-list-item-checkbox\" disabled checked>", "[x]\xC2\xA0");
    replaceAll(htmlData, "<input type=\"checkbox\" class=\"task-list-item-checkbox\" disabled>", "[\xC2\xA0]\xC2\xA0");
    // Parse generated html to document
    LVStreamRef memStream = LVCreateMemoryStream((void*)htmlData.c_str(), htmlData.length(), true);
    htmlData.clear();
    if (memStream.isNull())
        return false;
    ldomDocumentWriter writer(doc);
    LVHTMLParser parser(memStream, &writer);
    parser.setProgressCallback(progressCallback);
    bool res = parser.CheckFormat() && parser.Parse();
    if (res) {
        doc->getProps()->setString(DOC_PROP_TITLE, title);
        doc->buildTocFromHeadings();
    }
    return res;
}

#endif // USE_MD4C == 1
