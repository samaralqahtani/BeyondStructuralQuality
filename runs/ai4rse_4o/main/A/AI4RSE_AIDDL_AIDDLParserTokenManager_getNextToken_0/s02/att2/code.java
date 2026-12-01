public Token getNextToken() {
    while (true) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException e) {
            return createEOFToken();
        }

        skipInvalidCharacters();

        if (attemptMatch()) {
            Token matchedToken = processMatchedToken();
            if (matchedToken != null) {
                return matchedToken;
            }
        } else {
            handleLexicalError();
        }
    }
}

private Token createEOFToken() {
    jjmatchedKind = 0;
    return jjFillToken();
}

private void skipInvalidCharacters() {
    try {
        input_stream.backup(0);
        while (curChar <= 44 && isInvalidCharacter(curChar)) {
            curChar = input_stream.BeginToken();
        }
    } catch (java.io.IOException ignored) {
        // Continue to the next iteration of the main loop
    }
}

private boolean isInvalidCharacter(int character) {
    return (0x100100002600L & (1L << character)) != 0L;
}

private boolean attemptMatch() {
    jjmatchedKind = Integer.MAX_VALUE;
    jjmatchedPos = 0;
    int curPos = jjMoveStringLiteralDfa0_0();

    if (jjmatchedKind != Integer.MAX_VALUE) {
        if (jjmatchedPos + 1 < curPos) {
            input_stream.backup(curPos - jjmatchedPos - 1);
        }
        return true;
    }
    return false;
}

private Token processMatchedToken() {
    if ((jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L) {
        return jjFillToken();
    }
    return null; // Continue to the next iteration of the main loop
}

private void handleLexicalError() {
    int errorLine = input_stream.getEndLine();
    int errorColumn = input_stream.getEndColumn();
    String errorAfter = null;
    boolean EOFSeen = false;

    try {
        input_stream.readChar();
        input_stream.backup(1);
    } catch (java.io.IOException e) {
        EOFSeen = true;
        errorAfter = getErrorAfter();
        adjustErrorPositionForEOF(errorLine, errorColumn);
    }

    if (!EOFSeen) {
        input_stream.backup(1);
        errorAfter = getErrorAfter();
    }

    throw new TokenMgrError(EOFSeen, curLexState, errorLine, errorColumn, errorAfter, curChar, TokenMgrError.LEXICAL_ERROR);
}

private String getErrorAfter() {
    return jjmatchedPos <= 1 ? "" : input_stream.GetImage();
}

private void adjustErrorPositionForEOF(int errorLine, int errorColumn) {
    if (curChar == '\n' || curChar == '\r') {
        errorLine++;
        errorColumn = 0;
    } else {
        errorColumn++;
    }
}