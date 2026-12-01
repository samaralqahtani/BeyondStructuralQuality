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
      return createEndOfFileToken();
    }

    if (!skipIgnoredCharacters())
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

private Token createMatchedToken(int curPos)
{
  if (jjmatchedPos + 1 < curPos)
  {
    input_stream.backup(curPos - jjmatchedPos - 1);
  }

  if (!isTokenKind(jjmatchedKind))
  {
    return null;
  }

  return jjFillToken();
}

private boolean isTokenKind(int kind)
{
  return (jjtoToken[kind >> 6] & (1L << (kind & 077))) != 0L;
}

private TokenMgrError createLexicalError(int curPos)
{
  int errorLine = input_stream.getEndLine();
  int errorColumn = input_stream.getEndColumn();

  try
  {
    input_stream.readChar();
    input_stream.backup(1);
    input_stream.backup(1);

    return new TokenMgrError(
        false,
        curLexState,
        errorLine,
        errorColumn,
        getErrorAfter(curPos),
        curChar,
        TokenMgrError.LEXICAL_ERROR);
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

    return new TokenMgrError(
        true,
        curLexState,
        errorLine,
        errorColumn,
        getErrorAfter(curPos),
        curChar,
        TokenMgrError.LEXICAL_ERROR);
  }
}

private String getErrorAfter(int curPos)
{
  return curPos <= 1 ? "" : input_stream.GetImage();
}