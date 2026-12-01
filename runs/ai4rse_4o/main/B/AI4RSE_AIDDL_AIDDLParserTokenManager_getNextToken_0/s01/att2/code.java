public Token getNextToken() {
    while (true) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException e) {
            return createEOFToken();
        }

        try {
            skipWhitespace();
        } catch (java.io.IOException e) {
            continue;
        }

        if (processToken()) {
            return jjFillToken();
        }

        handleLexicalError();
    }
}

private Token createEOFToken() {
    jjmatchedKind = 0;
    return jjFillToken();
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

private boolean processToken() {
    jjmatchedKind = Integer.MAX_VALUE;
    jjmatchedPos = 0;
    int curPos = jjMoveStringLiteralDfa0_0();

    if (jjmatchedKind != Integer.MAX_VALUE) {
        adjustInputStream(curPos);
        return isTokenMatched();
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
        if (isNewLine(curChar)) {
            errorLine++;
            errorColumn = 0;
        } else {
            errorColumn++;
        }
    }

    if (!EOFSeen) {
        input_stream.backup(1);
        errorAfter = getErrorAfter();
    }

    throw new TokenMgrError(EOFSeen, curLexState, errorLine, errorColumn, errorAfter, curChar, TokenMgrError.LEXICAL_ERROR);
}

private boolean isNewLine(char character) {
    return character == '\n' || character == '\r';
}

private String getErrorAfter() {
    return jjmatchedPos <= 1 ? "" : input_stream.GetImage();
}