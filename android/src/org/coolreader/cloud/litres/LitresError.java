package org.coolreader.cloud.litres;

public class LitresError {

  public String errorCode;
  public String errorText;

  public LitresError(String errorCode, String errorText) {
    this.errorCode = errorCode;
    this.errorText = errorText;
  }
}
