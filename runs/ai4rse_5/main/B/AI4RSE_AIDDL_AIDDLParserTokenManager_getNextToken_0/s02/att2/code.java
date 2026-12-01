public Token getNextToken()
{
  for (;;)
  {
    try
    {
      curChar = input_stream.BeginToken();
    }
    catch (java.io.IOException e)
    {
      jjmatchedKind = 0;
      return jjFillToken();
    }

    try
    {
      input_stream.backup(0);
      while ("\t\n\r ,".indexOf(curChar) >= 0)
      {
        curChar = input_stream.BeginToken();
      }
    }
    catch (java.io.IOException e)
    {
      continue;
    }

    jjmatchedKind = Integer.MAX_VALUE;
    jjmatchedPos = 0;

    int curPos = jjMoveStringLiteralDfa0_0();
    if (jjmatchedKind != Integer.MAX_VALUE)
    {
      input_stream.backup(Math.max(0, curPos - jjmatchedPos - 1));

      if ((jjtoToken[jjmatchedKind >> 6]
          & (1L << (jjmatchedKind & 077))) != 0L)
      {
        return jjFillToken();
      }

      continue;
    }

    throw createLexicalError(curPos);
  }
}

private TokenMgrError createLexicalError(int curPos)
{
  int errorLine = input_stream.getEndLine();
  int errorColumn = input_stream.getEndColumn();
  boolean eofSeen = false;

  try
  {
    input_stream.readChar();
    input_stream.backup(2);
  }
  catch (java.io.IOException e)
  {
    eofSeen = true;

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

  String errorAfter = curPos <= 1 ? "" : input_stream.GetImage();
  return new TokenMgrError(
      eofSeen,
      curLexState,
      errorLine,
      errorColumn,
      errorAfter,
      curChar,
      TokenMgrError.LEXICAL_ERROR);
}