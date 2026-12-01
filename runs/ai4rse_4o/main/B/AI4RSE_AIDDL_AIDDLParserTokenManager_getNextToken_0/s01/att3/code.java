public Token getNextToken() {
    while (true) {
        try {
            curChar = input_stream.BeginToken();
            skipWhitespace();
            if (attemptTokenMatch()) {
                return jjFillToken();
            }
        } catch (java.io.IOException e) {
            return createEOFToken();
        } catch (TokenMgrError e) {
            throw e;
        }
    }
}

private void skipWhitespace() throws java.io.IOException {
    input_stream.backup(0);
    while (isWhitespace(curChar)) {
        curChar = input_stream.BeginToken();
    }
}

private boolean isWhitespace(char character) {
    return character <= 44 && (0x100100002600L & (1L << character)) != 0L;
}

private boolean attemptTokenMatch() {
    jjmatchedKind = Integer.MAX_VALUE;
    jjmatchedPos = 0;
    int curPos = jjMoveStringLiteralDfa0_0();

    if (jjmatchedKind != Integer.MAX_VALUE) {
        adjustInputStream(curPos);
        if (isTokenMatched()) {
            return true;
        }
    } else {
        handleLexicalError(curPos);
    }
    return false;
}

private void adjustInputStream(int curPos) {
    if (jjmatchedPos + 1 < curPos) {
        input_stream.backup(curPos - jjmatchedPos - 1);
    }
}

private boolean isTokenMatched() {
    return (jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L;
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
        errorAfter = getErrorAfter(curPos);
        if (isNewLine(curChar)) {
            errorLine++;
            errorColumn = 0;
        } else {
            errorColumn++;
        }
    }

    if (!EOFSeen) {
        input_stream.backup(1);
        errorAfter = getErrorAfter(curPos);
    }

    throw new TokenMgrError(EOFSeen, curLexState, errorLine, errorColumn, errorAfter, curChar, TokenMgrError.LEXICAL_ERROR);
}

private boolean isNewLine(char character) {
    return character == '\n' || character == '\r';
}

private String getErrorAfter(int curPos) {
    return curPos <= 1 ? "" : input_stream.GetImage();
}

private Token createEOFToken() {
    jjmatchedKind = 0;
    return jjFillToken();
}