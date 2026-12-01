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
      skipIgnoredCharacters();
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

    backupUnmatchedCharacters(curPos);
    if (isTokenKind(jjmatchedKind))
    {
      return jjFillToken();
    }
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
  boolean eofSeen = false;

  try
  {
    input_stream.readChar();
    input_stream.backup(1);
  }
  catch (java.io.IOException e)
  {
    eofSeen = true;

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

  if (!eofSeen)
  {
    input_stream.backup(1);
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