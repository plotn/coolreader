package org.coolreader.crengine;

/** Minimal book description used by the exports: title, file name and authors. */
public class BookRef {
  public final String title;
  public final String fileName;
  public final String authors;

  public BookRef(String title, String fileName, String authors) {
    this.title = title;
    this.fileName = fileName;
    this.authors = authors;
  }
}
