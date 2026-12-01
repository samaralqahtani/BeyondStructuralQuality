public Token getNextToken() {
    Token matchedToken;
    int curPos = 0;

    while (true) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException e) {
            return createEOFToken();
        }

        skipInvalidCharacters();

        jjmatchedKind = Integer.MAX_VALUE;
        jjmatchedPos = 0;
        curPos = jjMoveStringLiteralDfa0_0();

        if (jjmatchedKind != Integer.MAX_VALUE) {
            return processMatchedToken(curPos);
        }

        handleLexicalError(curPos);
    }
}

private Token createEOFToken() {
    jjmatchedKind = 0;
    return jjFillToken();
}

private void skipInvalidCharacters() {
    try {
        input_stream.backup(0);
        while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L) {
            curChar = input_stream.BeginToken();
        }
    } catch (java.io.IOException e) {
        // Continue to the next iteration of the main loop
    }
}

private Token processMatchedToken(int curPos) {
    if (jjmatchedPos + 1 < curPos) {
        input_stream.backup(curPos - jjmatchedPos - 1);
    }
    if ((jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L) {
        return jjFillToken();
    }
    return null; // Continue to the next iteration of the main loop
}

private void handleLexicalError(int curPos) {
    int errorLine = input_stream.getEndLine();
    int errorColumn = input_stream.getEndColumn();
    String errorAfter = null;
    boolean EOFSeen = false;

    try {
        input_stream.readChar();
        input_stream.backup(1);
    } catch (java.io.IOException e) {
        EOFSeen = true;
        errorAfter = determineErrorAfter(curPos);
        adjustErrorPositionForEOF(errorLine, errorColumn);
    }

    if (!EOFSeen) {
        input_stream.backup(1);
        errorAfter = determineErrorAfter(curPos);
    }

    throw new TokenMgrError(EOFSeen, curLexState, errorLine, errorColumn, errorAfter, curChar, TokenMgrError.LEXICAL_ERROR);
}

private String determineErrorAfter(int curPos) {
    return curPos <= 1 ? "" : input_stream.GetImage();
}

private void adjustErrorPositionForEOF(int errorLine, int errorColumn) {
    if (curChar == '\n' || curChar == '\r') {
        errorLine++;
        errorColumn = 0;
    } else {
        errorColumn++;
    }
}