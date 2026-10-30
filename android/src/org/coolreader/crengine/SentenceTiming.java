package org.coolreader.crengine;

import java.io.File;

// Audiobook timing of a sentence (from teleshoes/coolreader fork)
public class SentenceTiming {
    public double startTime;            // in its audio file, seconds
    public double startTimeInBook;      // from the beginning of the whole audiobook, seconds
    public double totalBookDuration;    // seconds
    public boolean isFirstSentenceInAudioFile = false;
    public File audioFile;

    public SentenceTiming() {
    }
}
