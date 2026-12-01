public Token getNextToken()
{
  for (;;)
  {
    try
    {
      Token token = scanToken();
      if (token != null)
      {
        return token;
      }
    }
    catch (java.io.IOException e)
    {
      return createEofToken();
    }
  }
}

private Token scanToken() throws java.io.IOException
{
  curChar = input_stream.BeginToken();
  skipIgnoredCharacters();

  jjmatchedKind = Integer.MAX_VALUE;
  jjmatchedPos = 0;

  int currentPosition = jjMoveStringLiteralDfa0_0();
  if (jjmatchedKind == Integer.MAX_VALUE)
  {
    throw createLexicalError(currentPosition);
  }

  backupToMatchedPosition(currentPosition);
  return createMatchedToken();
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

private void backupToMatchedPosition(int currentPosition)
{
  int backupCount = currentPosition - jjmatchedPos - 1;
  if (backupCount > 0)
  {
    input_stream.backup(backupCount);
  }
}

private Token createMatchedToken()
{
  if (isTokenKind(jjmatchedKind))
  {
    return jjFillToken();
  }
  return null;
}

private boolean isTokenKind(int kind)
{
  return (jjtoToken[kind >> 6] & (1L << (kind & 077))) != 0L;
}

private Token createEofToken()
{
  jjmatchedKind = 0;
  return jjFillToken();
}

private TokenMgrError createLexicalError(int currentPosition)
{
  int line = input_stream.getEndLine();
  int column = input_stream.getEndColumn();

  if (isEndOfInput())
  {
    return createEndOfInputError(currentPosition, line, column);
  }

  input_stream.backup(1);
  return newLexicalError(
      false, line, column, errorImage(currentPosition));
}

private boolean isEndOfInput()
{
  try
  {
    input_stream.readChar();
    input_stream.backup(1);
    return false;
  }
  catch (java.io.IOException e)
  {
    return true;
  }
}

private TokenMgrError createEndOfInputError(
    int currentPosition, int line, int column)
{
  if (curChar == '\n' || curChar == '\r')
  {
    return newLexicalError(
        true, line + 1, 0, errorImage(currentPosition));
  }

  return newLexicalError(
      true, line, column + 1, errorImage(currentPosition));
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