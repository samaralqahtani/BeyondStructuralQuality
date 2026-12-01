private static final String IGNORED_CHARACTERS = "\t\n\r ,";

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
      jjmatchedKind = 0;
      return jjFillToken();
    }

    try
    {
      input_stream.backup(0);
      while (IGNORED_CHARACTERS.indexOf(curChar) >= 0)
      {
        curChar = input_stream.BeginToken();
      }
    }
    catch (java.io.IOException e)
    {
      continue;
    }

    jjmatchedKind = 0x7fffffff;
    jjmatchedPos = 0;

    int currentPosition = jjMoveStringLiteralDfa0_0();
    if (jjmatchedKind == 0x7fffffff)
    {
      throw createLexicalError(currentPosition);
    }

    input_stream.backup(
        Math.max(0, currentPosition - jjmatchedPos - 1));

    if ((jjtoToken[jjmatchedKind >> 6]
        & (1L << (jjmatchedKind & 077))) != 0L)
    {
      return jjFillToken();
    }
  }
}

private TokenMgrError createLexicalError(int currentPosition)
{
  int errorLine = input_stream.getEndLine();
  int errorColumn = input_stream.getEndColumn();
  boolean endOfFile = false;

  try
  {
    input_stream.readChar();
    input_stream.backup(1);
    input_stream.backup(1);
  }
  catch (java.io.IOException e)
  {
    endOfFile = true;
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

  String errorAfter =
      currentPosition <= 1 ? "" : input_stream.GetImage();

  return new TokenMgrError(
      endOfFile,
      curLexState,
      errorLine,
      errorColumn,
      errorAfter,
      curChar,
      TokenMgrError.LEXICAL_ERROR);
}