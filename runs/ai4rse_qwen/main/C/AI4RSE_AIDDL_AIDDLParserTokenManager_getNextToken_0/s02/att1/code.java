public Token getNextToken() {
    Token matchedToken;
    int curPos = 0;

    EOFLoop:
    for (;;) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException e) {
            jjmatchedKind = 0;
            matchedToken = jjFillToken();
            return matchedToken;
        }

        try {
            input_stream.backup(0);
            while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L) {
                curChar = input_stream.BeginToken();
            }
        } catch (java.io.IOException e1) {
            continue EOFLoop;
        }

        jjmatchedKind = 0x7fffffff;
        jjmatchedPos = 0;
        curPos = jjMoveStringLiteralDfa0_0();

        if (jjmatchedKind != 0x7fffffff) {
            handleMatchedToken();
            if (isTokenMatch()) {
                matchedToken = jjFillToken();
                return matchedToken;
            } else {
                continue EOFLoop;
            }
        }

        handleLexicalError();
    }
}

private void handleMatchedToken() {
    if (jjmatchedPos + 1 < curPos) {
        input_stream.backup(curPos - jjmatchedPos - 1);
    }
}

private boolean isTokenMatch() {
    return (jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L;
}

private void handleLexicalError() {
    int error_line = input_stream.getEndLine();
    int error_column = input_stream.getEndColumn();
    String error_after = null;
    boolean EOFSeen = false;

    try {
        input_stream.readChar();
        input_stream.backup(1);
    } catch (java.io.IOException e1) {
        EOFSeen = true;
        error_after = getCurrentImage();
        if (isLineEndingChar()) {
            error_line++;
            error_column = 0;
        } else {
            error_column++;
        }
    }

    if (!EOFSeen) {
        input_stream.backup(1);
        error_after = getCurrentImage();
    }

    throw new TokenMgrError(EOFSeen, curLexState, error_line, error_column, error_after, curChar, TokenMgrError.LEXICAL_ERROR);
}

private String getCurrentImage() {
    return jjmatchedPos <= 1 ? "" : input_stream.GetImage();
}

private boolean isLineEndingChar() {
    return curChar == '\n' || curChar == '\r';
}