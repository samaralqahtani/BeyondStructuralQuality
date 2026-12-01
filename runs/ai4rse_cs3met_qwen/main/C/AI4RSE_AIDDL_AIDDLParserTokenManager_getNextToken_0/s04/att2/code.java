public Token getNextToken() {
    Token matchedToken;
    
    EOFLoop: for (;;) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException e) {
            jjmatchedKind = 0;
            matchedToken = jjFillToken();
            return matchedToken;
        }

        try {
            skipWhitespaceAndSpecialChars();
        } catch (java.io.IOException e1) {
            continue EOFLoop;
        }

        if (processTokenMatch()) {
            matchedToken = jjFillToken();
            return matchedToken;
        }

        throw createTokenMgrError();
    }
}

private void skipWhitespaceAndSpecialChars() throws java.io.IOException {
    input_stream.backup(0);
    while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L) {
        curChar = input_stream.BeginToken();
    }
}

private boolean processTokenMatch() {
    jjmatchedKind = 0x7fffffff;
    jjmatchedPos = 0;
    int curPos = jjMoveStringLiteralDfa0_0();

    if (jjmatchedKind != 0x7fffffff) {
        return handleValidMatch(curPos);
    }
    
    return false;
}

private boolean handleValidMatch(int curPos) {
    if (jjmatchedPos + 1 < curPos) {
        input_stream.backup(curPos - jjmatchedPos - 1);
    }
    
    return (jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L;
}

private TokenMgrError createTokenMgrError() {
    ErrorInfo info = gatherErrorInfo();
    return new TokenMgrError(
        info.eofSeen, 
        curLexState, 
        info.errorLine, 
        info.errorColumn, 
        info.errorAfter, 
        curChar, 
        TokenMgrError.LEXICAL_ERROR
    );
}

private ErrorInfo gatherErrorInfo() {
    int errorLine = input_stream.getEndLine();
    int errorColumn = input_stream.getEndColumn();
    String errorAfter = null;
    boolean eofSeen = false;

    try {
        input_stream.readChar();
        input_stream.backup(1);
    } catch (java.io.IOException e1) {
        eofSeen = true;
        errorAfter = ""; // Default empty string
        if (curChar == '\n' || curChar == '\r') {
            errorLine++;
            errorColumn = 0;
        } else {
            errorColumn++;
        }
    }

    if (!eofSeen) {
        input_stream.backup(1);
        errorAfter = ""; // Default empty string
    }

    return new ErrorInfo(eofSeen, errorLine, errorColumn, errorAfter);
}

private static class ErrorInfo {
    final boolean eofSeen;
    final int errorLine;
    final int errorColumn;
    final String errorAfter;

    ErrorInfo(boolean eofSeen, int errorLine, int errorColumn, String errorAfter) {
        this.eofSeen = eofSeen;
        this.errorLine = errorLine;
        this.errorColumn = errorColumn;
        this.errorAfter = errorAfter;
    }
}