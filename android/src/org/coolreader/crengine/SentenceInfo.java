package org.coolreader.crengine;

public class SentenceInfo {
    public String text;
    public String startPos;

    public SentenceTiming sentenceTiming = new SentenceTiming();
    public SentenceInfo nextSentence;

    public SentenceInfo() {
    }

    public void setText(String text){
        this.text = text;
    }

    public void setStartPos(String startPos){
        this.startPos = startPos;
    }

}
