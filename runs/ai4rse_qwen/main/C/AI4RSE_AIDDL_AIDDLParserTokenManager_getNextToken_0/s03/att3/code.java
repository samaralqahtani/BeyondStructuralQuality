public Token getNextToken() {
    Token matchedToken;

    EOFLoop:
    for (; ; ) {
        if (!initializeTokenProcessing()) {
            jjmatchedKind = 0;
            matchedToken = jjFillToken();
            return matchedToken;
        }

        skipIgnoredCharacters();

        jjmatchedKind = 0x7fffffff;
        jjmatchedPos = 0;
        int curPos = jjMoveStringLiteralDfa0_0();

        if (isTokenMatched(curPos)) {
            return createAndReturnToken(curPos);
        }

        handleLexicalError(curPos);
    }
}

private boolean initializeTokenProcessing() {
    try {
        curChar = input_stream.BeginToken();
        return true;
    } catch (java.io.IOException e) {
        return false;
    }
}

private void skipIgnoredCharacters() {
    try {
        input_stream.backup(0);
        while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L) {
            curChar = input_stream.BeginToken();
        }
    } catch (java.io.IOException e1) {
        // This will be handled by continuing the EOFLoop
    }
}

private boolean isTokenMatched(int curPos) {
    return jjmatchedKind != 0x7fffffff && 
           (jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L;
}

private Token createAndReturnToken(int curPos) {
    if (jjmatchedPos + 1 < curPos) {
        input_stream.backup(curPos - jjmatchedPos - 1);
    }
    return jjFillToken();
}

private void handleLexicalError(int curPos) {
    int error_line = input_stream.getEndLine();
    int error_column = input_stream.getEndColumn();
    String error_after = null;
    boolean EOFSeen = false;

    try {
        input_stream.readChar();
        input_stream.backup(1);
    } catch (java.io.IOException e1) {
        EOFSeen = true;
        error_after = curPos <= 1 ? "" : input_stream.GetImage();
        if (curChar == '\n' || curChar == '\r') {
            error_line++;
            error_column = 0;
        } else {
            error_column++;
        }
    }

    if (!EOFSeen) {
        input_stream.backup(1);
        error_after = curPos <= 1 ? "" : input_stream.GetImage();
    }

    throw new TokenMgrError(EOFSeen, curLexState, error_line, error_column, error_after, curChar, TokenMgrError.LEXICAL_ERROR);
}