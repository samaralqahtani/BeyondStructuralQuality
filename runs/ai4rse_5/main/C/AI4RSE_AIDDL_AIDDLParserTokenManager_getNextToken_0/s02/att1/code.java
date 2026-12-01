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
      return createEofToken();
    }

    try
    {
      skipWhitespace();
    }
    catch (java.io.IOException e)
    {
      continue;
    }

    jjmatchedKind = 0x7fffffff;
    jjmatchedPos = 0;

    int curPos = jjMoveStringLiteralDfa0_0();
    if (jjmatchedKind == 0x7fffffff)
    {
      throw createLexicalError(curPos);
    }

    Token matchedToken = createMatchedToken(curPos);
    if (matchedToken != null)
    {
      return matchedToken;
    }
  }
}

private Token createEofToken()
{
  jjmatchedKind = 0;
  return jjFillToken();
}

private void skipWhitespace() throws java.io.IOException
{
  input_stream.backup(0);
  while (isWhitespace(curChar))
  {
    curChar = input_stream.BeginToken();
  }
}

private boolean isWhitespace(char character)
{
  return character <= 44
      && (0x100100002600L & (1L << character)) != 0L;
}

private Token createMatchedToken(int curPos)
{
  backupUnmatchedCharacters(curPos);
  return isTokenKind(jjmatchedKind) ? jjFillToken() : null;
}

private void backupUnmatchedCharacters(int curPos)
{
  int matchedLength = jjmatchedPos + 1;
  if (matchedLength < curPos)
  {
    input_stream.backup(curPos - matchedLength);
  }
}

private boolean isTokenKind(int kind)
{
  return (jjtoToken[kind >> 6] & (1L << (kind & 077))) != 0L;
}

private TokenMgrError createLexicalError(int curPos)
{
  int errorLine = input_stream.getEndLine();
  int errorColumn = input_stream.getEndColumn();
  String errorAfter;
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

  if (eofSeen)
  {
    errorAfter = getErrorImage(curPos);
    if (curChar == '\n' || curChar == '\r')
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
    errorAfter = getErrorImage(curPos);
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

private String getErrorImage(int curPos)
{
  return curPos <= 1 ? "" : input_stream.GetImage();
}