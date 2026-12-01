public Token getNextToken()
{
  for (;;)
  {
    if (!beginToken())
    {
      return createEndOfFileToken();
    }

    if (!skipIgnoredCharacters())
    {
      continue;
    }

    Token token = matchToken();
    if (token != null)
    {
      return token;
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

private Token createEndOfFileToken()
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

private boolean isIgnoredCharacter(char character)
{
  return character <= 44
      && (0x100100002600L & (1L << character)) != 0L;
}

private Token matchToken()
{
  jjmatchedKind = Integer.MAX_VALUE;
  jjmatchedPos = 0;

  int currentPosition = jjMoveStringLiteralDfa0_0();
  if (jjmatchedKind == Integer.MAX_VALUE)
  {
    throw createLexicalError(currentPosition);
  }

  backupUnmatchedCharacters(currentPosition);
  return isMatchedKindToken() ? jjFillToken() : null;
}

private void backupUnmatchedCharacters(int currentPosition)
{
  int charactersToBackup = currentPosition - jjmatchedPos - 1;
  if (charactersToBackup > 0)
  {
    input_stream.backup(charactersToBackup);
  }
}

private boolean isMatchedKindToken()
{
  long tokenMask = 1L << (jjmatchedKind & 077);
  return (jjtoToken[jjmatchedKind >> 6] & tokenMask) != 0L;
}

private TokenMgrError createLexicalError(int currentPosition)
{
  int errorLine = input_stream.getEndLine();
  int errorColumn = input_stream.getEndColumn();
  boolean endOfFile = isEndOfInput();

  if (endOfFile)
  {
    if (isLineBreak(curChar))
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
      endOfFile,
      curLexState,
      errorLine,
      errorColumn,
      getErrorContext(currentPosition),
      curChar,
      TokenMgrError.LEXICAL_ERROR);
}

private boolean isEndOfInput()
{
  try
  {
    input_stream.readChar();
    input_stream.backup(2);
    return false;
  }
  catch (java.io.IOException e)
  {
    return true;
  }
}

private boolean isLineBreak(char character)
{
  return character == '\n' || character == '\r';
}

private String getErrorContext(int currentPosition)
{
  return currentPosition <= 1 ? "" : input_stream.GetImage();
}