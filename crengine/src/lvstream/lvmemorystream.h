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

#ifndef __LVMEMORYSTREAM_H_INCLUDED__
#define __LVMEMORYSTREAM_H_INCLUDED__

#include "lvnamedstream.h"

class LVMemoryStream : public LVNamedStream {
protected:
    lUInt8 *m_pBuffer;
    bool m_own_buffer;
    LVContainer *m_parent;
    lvsize_t m_size;
    lvsize_t m_bufsize;
    lvpos_t m_pos;
    lvopen_mode_t m_mode;
public:
    /// Check whether end of file is reached
    /**
        \return true if end of file reached
    */
    virtual bool Eof() {
        return m_pos >= m_size;
    }

    virtual lvopen_mode_t GetMode() {
        return m_mode;
    }

    /** \return LVERR_OK if change is ok */
    virtual lverror_t SetMode(lvopen_mode_t mode);

    virtual LVContainer *GetParentContainer() {
        return (LVContainer *) m_parent;
    }

    virtual lverror_t Read(void *buf, lvsize_t count, lvsize_t *nBytesRead);

    virtual lvsize_t GetSize();

    virtual lverror_t GetSize(lvsize_t *pSize);

    // ensure that buffer is at least new_size long
    lverror_t SetBufSize(lvsize_t new_size);

    virtual lverror_t SetSize(lvsize_t size);

    virtual lverror_t Write(const void *buf, lvsize_t count, lvsize_t *nBytesWritten);

    virtual lverror_t Seek(lvoffset_t offset, lvseek_origin_t origin, lvpos_t *pNewPos);

    lverror_t Close();

    lverror_t Create();

    /// Creates memory stream as copy of another stream.
    lverror_t CreateCopy(LVStreamRef srcStream, lvopen_mode_t mode);

    lverror_t CreateCopy(const lUInt8 *pBuf, lvsize_t size, lvopen_mode_t mode);

    lverror_t Open(lUInt8 *pBuf, lvsize_t size);

    LVMemoryStream();

    virtual ~LVMemoryStream();
};

#endif  // __LVMEMORYSTREAM_H_INCLUDED__
