public Token getNextToken()
{
  while (true)
  {
    if (!beginToken())
    {
      return createEofToken();
    }

    if (!skipIgnoredCharacters())
    {
      continue;
    }

    Token matchedToken = matchToken();
    if (matchedToken != null)
    {
      return matchedToken;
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

private boolean skipIgnoredCharacters()
{
  try
  {
    input_stream.backup(0);
    while ("\t\n\r ,".indexOf(curChar) >= 0)
    {
      curChar = input_stream.BeginToken();
    }
    return true;
  }
  catch (java.io.IOException e)
  {
    return false;
  }
}

private Token matchToken()
{
  jjmatchedKind = 0x7fffffff;
  jjmatchedPos = 0;

  int currentPosition = jjMoveStringLiteralDfa0_0();
  if (jjmatchedKind == 0x7fffffff)
  {
    throw createLexicalError(currentPosition);
  }

  backupToMatchedPosition(currentPosition);
  return isTokenKind(jjmatchedKind) ? jjFillToken() : null;
}

private void backupToMatchedPosition(int currentPosition)
{
  int excessCharacters = currentPosition - jjmatchedPos - 1;
  if (excessCharacters > 0)
  {
    input_stream.backup(excessCharacters);
  }
}

private boolean isTokenKind(int kind)
{
  return (jjtoToken[kind >> 6] & (1L << (kind & 077))) != 0L;
}

private TokenMgrError createLexicalError(int currentPosition)
{
  int errorLine = input_stream.getEndLine();
  int errorColumn = input_stream.getEndColumn();

  try
  {
    input_stream.readChar();
    input_stream.backup(2);
    return newLexicalError(
        false, errorLine, errorColumn, errorImage(currentPosition));
  }
  catch (java.io.IOException e)
  {
    if (curChar == '\n' || curChar == '\r')
    {
      errorLine++;
      errorColumn = 0;
    }
    else
    {
      errorColumn++;
    }

    return newLexicalError(
        true, errorLine, errorColumn, errorImage(currentPosition));
  }
}

private String errorImage(int currentPosition)
{
  return currentPosition <= 1 ? "" : input_stream.GetImage();
}

private TokenMgrError newLexicalError(
    boolean eofSeen, int line, int column, String errorAfter)
{
  return new TokenMgrError(
      eofSeen,
      curLexState,
      line,
      column,
      errorAfter,
      curChar,
      TokenMgrError.LEXICAL_ERROR);
}