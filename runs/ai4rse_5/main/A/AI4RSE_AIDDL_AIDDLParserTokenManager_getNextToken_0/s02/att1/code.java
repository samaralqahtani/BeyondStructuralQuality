public Token getNextToken()
{
  for (;;)
  {
    if (!beginToken())
      return createEofToken();

    if (!skipIgnoredCharacters())
      continue;

    jjmatchedKind = 0x7fffffff;
    jjmatchedPos = 0;

    int curPos = jjMoveStringLiteralDfa0_0();
    if (jjmatchedKind == 0x7fffffff)
      throw createLexicalError(curPos);

    backupToMatchedPosition(curPos);
    if (isTokenKind(jjmatchedKind))
      return jjFillToken();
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

private boolean skipIgnoredCharacters()
{
  try
  {
    input_stream.backup(0);
    while (isIgnoredCharacter(curChar))
      curChar = input_stream.BeginToken();

    return true;
  }
  catch (java.io.IOException e)
  {
    return false;
  }
}

private boolean isIgnoredCharacter(char character)
{
  return character <= 44
      && (0x100100002600L & (1L << character)) != 0L;
}

private void backupToMatchedPosition(int curPos)
{
  int unmatchedLength = curPos - jjmatchedPos - 1;
  if (unmatchedLength > 0)
    input_stream.backup(unmatchedLength);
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
    input_stream.backup(1);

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