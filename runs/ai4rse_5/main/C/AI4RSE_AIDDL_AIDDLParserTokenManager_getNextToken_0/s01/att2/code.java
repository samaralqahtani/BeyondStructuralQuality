private static final String IGNORED_CHARACTERS = "\t\n\r ,";

public Token getNextToken()
{
  for (;;)
  {
    try
    {
      beginNextToken();
    }
    catch (java.io.IOException e)
    {
      return createEndOfFileToken();
    }

    Token token = matchToken();
    if (token != null)
    {
      return token;
    }
  }
}

private void beginNextToken() throws java.io.IOException
{
  curChar = input_stream.BeginToken();
  input_stream.backup(0);

  while (IGNORED_CHARACTERS.indexOf(curChar) >= 0)
  {
    curChar = input_stream.BeginToken();
  }
}

private Token createEndOfFileToken()
{
  jjmatchedKind = 0;
  return jjFillToken();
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
  if (isTokenKind(jjmatchedKind))
  {
    return jjFillToken();
  }

  return null;
}

private void backupToMatchedPosition(int currentPosition)
{
  int unmatchedCharacters = currentPosition - jjmatchedPos - 1;
  if (unmatchedCharacters > 0)
  {
    input_stream.backup(unmatchedCharacters);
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
    input_stream.backup(1);
  }
  catch (java.io.IOException e)
  {
    return createEndOfFileLexicalError(
        currentPosition, errorLine, errorColumn);
  }

  input_stream.backup(1);
  return new TokenMgrError(
      false,
      curLexState,
      errorLine,
      errorColumn,
      getErrorAfter(currentPosition),
      curChar,
      TokenMgrError.LEXICAL_ERROR);
}

private TokenMgrError createEndOfFileLexicalError(
    int currentPosition, int errorLine, int errorColumn)
{
  if ("\n\r".indexOf(curChar) >= 0)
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
      getErrorAfter(currentPosition),
      curChar,
      TokenMgrError.LEXICAL_ERROR);
}

private String getErrorAfter(int currentPosition)
{
  return currentPosition <= 1 ? "" : input_stream.GetImage();
}