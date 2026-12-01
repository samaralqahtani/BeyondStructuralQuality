public Token getNextToken()
{
  for (;;)
  {
    try
    {
      curChar = input_stream.BeginToken();
      input_stream.backup(0);

      while (curChar <= 44
          && (0x100100002600L & (1L << curChar)) != 0L)
      {
        curChar = input_stream.BeginToken();
      }
    }
    catch (java.io.IOException e)
    {
      jjmatchedKind = 0;
      return jjFillToken();
    }

    jjmatchedKind = Integer.MAX_VALUE;
    jjmatchedPos = 0;
    int curPos = jjMoveStringLiteralDfa0_0();

    if (jjmatchedKind == Integer.MAX_VALUE)
    {
      throw createLexicalError(curPos);
    }

    input_stream.backup(Math.max(0, curPos - jjmatchedPos - 1));

    long tokenMask = 1L << (jjmatchedKind & 077);
    if ((jjtoToken[jjmatchedKind >> 6] & tokenMask) != 0L)
    {
      return jjFillToken();
    }
  }
}

private TokenMgrError createLexicalError(int curPos)
{
  int errorLine = input_stream.getEndLine();
  int errorColumn = input_stream.getEndColumn();
  boolean eofSeen;

  try
  {
    input_stream.readChar();
    input_stream.backup(1);
    eofSeen = false;
  }
  catch (java.io.IOException e)
  {
    eofSeen = true;
  }

  String errorAfter = curPos <= 1 ? "" : input_stream.GetImage();

  if (eofSeen)
  {
    if ("\n\r".indexOf(curChar) >= 0)
    {
      errorLine++;
      errorColumn = 0;
    }
    else
    {
      errorColumn++;
    }
  }
  else
  {
    input_stream.backup(1);
  }

  return new TokenMgrError(
      eofSeen,
      curLexState,
      errorLine,
      errorColumn,
      errorAfter,
      curChar,
      TokenMgrError.LEXICAL_ERROR);
}