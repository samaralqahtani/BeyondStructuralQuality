public Token getNextToken()
{
  for (;;)
  {
    if (!beginToken())
    {
      return createEofToken();
    }

    try
    {
      skipIgnoredCharacters();
    }
    catch (java.io.IOException e)
    {
      continue;
    }

    int curPos = scanToken();

    if (!hasMatchedToken())
    {
      throw createLexicalError(curPos);
    }

    backupToMatchedPosition(curPos);

    if (isTokenKind(jjmatchedKind))
    {
      return jjFillToken();
    }
  }
}

private boolean beginToken()
{
  try
  {
    curChar = input_stream.BeginToken();
    return true;
  }
  catch (java.io.IOException e)
  {
    return false;
  }
}

private Token createEofToken()
{
  jjmatchedKind = 0;
  return jjFillToken();
}

private void skipIgnoredCharacters() throws java.io.IOException
{
  input_stream.backup(0);
  while (isIgnoredCharacter(curChar))
  {
    curChar = input_stream.BeginToken();
  }
}

private boolean isIgnoredCharacter(char character)
{
  return character <= 44
      && (0x100100002600L & (1L << character)) != 0L;
}

private int scanToken()
{
  jjmatchedKind = 0x7fffffff;
  jjmatchedPos = 0;
  return jjMoveStringLiteralDfa0_0();
}

private boolean hasMatchedToken()
{
  return jjmatchedKind != 0x7fffffff;
}

private void backupToMatchedPosition(int curPos)
{
  int excessCharacters = curPos - jjmatchedPos - 1;
  if (excessCharacters > 0)
  {
    input_stream.backup(excessCharacters);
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
  boolean eofSeen = false;

  try
  {
    input_stream.readChar();
    input_stream.backup(1);
    errorAfter = curPos <= 1 ? "" : input_stream.GetImage();
    input_stream.backup(1);
  }
  catch (java.io.IOException e)
  {
    eofSeen = true;
    errorAfter = curPos <= 1 ? "" : input_stream.GetImage();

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

  return new TokenMgrError(
      eofSeen,
      curLexState,
      errorLine,
      errorColumn,
      errorAfter,
      curChar,
      TokenMgrError.LEXICAL_ERROR);
}