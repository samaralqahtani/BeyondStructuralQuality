public Token getNextToken() {
    while (true) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException e) {
            return createEOFToken();
        }

        skipWhitespaceAndInvalidChars();

        jjmatchedKind = Integer.MAX_VALUE;
        jjmatchedPos = 0;
        int curPos = jjMoveStringLiteralDfa0_0();

        if (jjmatchedKind != Integer.MAX_VALUE) {
            return handleMatchedToken(curPos);
        }

        handleLexicalError(curPos);
    }
}

private Token createEOFToken() {
    jjmatchedKind = 0;
    return jjFillToken();
}

private void skipWhitespaceAndInvalidChars() {
    try {
        input_stream.backup(0);
        while (isInvalidChar(curChar)) {
            curChar = input_stream.BeginToken();
        }
    } catch (java.io.IOException ignored) {
        // Continue to the next iteration of the main loop
    }
}

private boolean isInvalidChar(char c) {
    return c <= 44 && (0x100100002600L & (1L << c)) != 0L;
}

private Token handleMatchedToken(int curPos) {
    if (jjmatchedPos + 1 < curPos) {
        input_stream.backup(curPos - jjmatchedPos - 1);
    }
    if (isToken(jjmatchedKind)) {
        return jjFillToken();
    }
    return null; // Continue to the next iteration of the main loop
}

private boolean isToken(int kind) {
    return (jjtoToken[kind >> 6] & (1L << (kind & 077))) != 0L;
}

private void handleLexicalError(int curPos) {
    int errorLine = input_stream.getEndLine();
    int errorColumn = input_stream.getEndColumn();
    String errorAfter = getErrorAfter(curPos);
    boolean EOFSeen = isEOFSeen(curPos);

    throw new TokenMgrError(
        EOFSeen,
        curLexState,
        errorLine,
        errorColumn,
        errorAfter,
        curChar,
        TokenMgrError.LEXICAL_ERROR
    );
}

private String getErrorAfter(int curPos) {
    try {
        input_stream.readChar();
        input_stream.backup(1);
    } catch (java.io.IOException e) {
        return curPos <= 1 ? "" : input_stream.GetImage();
    }
    input_stream.backup(1);
    return curPos <= 1 ? "" : input_stream.GetImage();
}

private boolean isEOFSeen(int curPos) {
    try {
        input_stream.readChar();
        input_stream.backup(1);
        return false;
    } catch (java.io.IOException e) {
        if (curChar == '\n' || curChar == '\r') {
            input_stream.getEndLine();
            input_stream.getEndColumn();
        }
        return true;
    }
}