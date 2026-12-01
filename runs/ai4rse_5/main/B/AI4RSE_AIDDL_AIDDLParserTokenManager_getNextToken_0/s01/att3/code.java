public Token getNextToken()
{
  for (;;)
  {
    if (!beginToken())
    {
      jjmatchedKind = 0;
      return jjFillToken();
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

  input_stream.backup(Math.max(0, currentPosition - jjmatchedPos - 1));
  return isTokenKind(jjmatchedKind) ? jjFillToken() : null;
}

private boolean isTokenKind(int kind)
{
  return (jjtoToken[kind >> 6] & (1L << (kind & 077))) != 0L;
}

private TokenMgrError createLexicalError(int currentPosition)
{
  int errorLine = input_stream.getEndLine();
  int errorColumn = input_stream.getEndColumn();
  boolean eofSeen = probeEndOfInput();

  String errorAfter =
      currentPosition <= 1 ? "" : input_stream.GetImage();

  int eof = Boolean.compare(eofSeen, false);
  int lineBreak = Integer.signum("\n\r".indexOf(curChar) + 1);

  errorLine += eof * lineBreak;
  errorColumn =
      errorColumn * (1 - eof * lineBreak) + eof * (1 - lineBreak);

  return new TokenMgrError(
      eofSeen,
      curLexState,
      errorLine,
      errorColumn,
      errorAfter,
      curChar,
      TokenMgrError.LEXICAL_ERROR);
}

private boolean probeEndOfInput()
{
  try
  {
    input_stream.readChar();
    input_stream.backup(1);
    input_stream.backup(1);
    return false;
  }
  catch (java.io.IOException e)
  {
    return true;
  }
}