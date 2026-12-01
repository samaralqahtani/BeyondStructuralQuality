private static final int NO_MATCH = 0x7fffffff;
private static final String IGNORED_CHARACTERS = "\t\n\r ,";
private static final String LINE_TERMINATORS = "\n\r";

public Token getNextToken()
{
  for (;;)
  {
    if (!beginNonIgnoredToken())
      return createEofToken();

    jjmatchedKind = NO_MATCH;
    jjmatchedPos = 0;

    int currentPosition = jjMoveStringLiteralDfa0_0();
    if (jjmatchedKind == NO_MATCH)
      throw createLexicalError(currentPosition);

    backupToMatchedPosition(currentPosition);
    if (isTokenKind(jjmatchedKind))
      return jjFillToken();
  }
}

private boolean beginNonIgnoredToken()
{
  try
  {
    curChar = input_stream.BeginToken();
    input_stream.backup(0);

    while (IGNORED_CHARACTERS.indexOf(curChar) >= 0)
      curChar = input_stream.BeginToken();

    return true;
  }
  catch (java.io.IOException ignored)
  {
    return false;
  }
}

private Token createEofToken()
{
  jjmatchedKind = 0;
  return jjFillToken();
}

private void backupToMatchedPosition(int currentPosition)
{
  int unmatchedLength = currentPosition - jjmatchedPos - 1;
  if (unmatchedLength > 0)
    input_stream.backup(unmatchedLength);
}

private boolean isTokenKind(int kind)
{
  long tokenMask = 1L << (kind & 077);
  return (jjtoToken[kind >> 6] & tokenMask) != 0L;
}

private TokenMgrError createLexicalError(int currentPosition)
{
  int errorLine = input_stream.getEndLine();
  int errorColumn = input_stream.getEndColumn();

  try
  {
    input_stream.readChar();
  }
  catch (java.io.IOException ignored)
  {
    return createEofLexicalError(currentPosition, errorLine, errorColumn);
  }

  input_stream.backup(2);
  return newLexicalError(
      false, currentPosition, errorLine, errorColumn);
}

private TokenMgrError createEofLexicalError(
    int currentPosition,
    int errorLine,
    int errorColumn)
{
  if (LINE_TERMINATORS.indexOf(curChar) >= 0)
  {
    errorLine++;
    errorColumn = 0;
  }
  else
  {
    errorColumn++;
  }

  return newLexicalError(
      true, currentPosition, errorLine, errorColumn);
}

private TokenMgrError newLexicalError(
    boolean eofSeen,
    int currentPosition,
    int errorLine,
    int errorColumn)
{
  String errorAfter =
      currentPosition <= 1 ? "" : input_stream.GetImage();

  return new TokenMgrError(
      eofSeen,
      curLexState,
      errorLine,
      errorColumn,
      errorAfter,
      curChar,
      TokenMgrError.LEXICAL_ERROR);
}