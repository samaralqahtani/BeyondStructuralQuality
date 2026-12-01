public Token getNextToken() {
    while (true) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException e) {
            return createEOFToken();
        }

        skipWhitespace();

        jjmatchedKind = Integer.MAX_VALUE;
        jjmatchedPos = 0;
        int curPos = jjMoveStringLiteralDfa0_0();

        if (jjmatchedKind != Integer.MAX_VALUE) {
            return processMatchedToken(curPos);
        }

        throw createLexicalError(curPos);
    }
}

private Token createEOFToken() {
    jjmatchedKind = 0;
    return jjFillToken();
}

private void skipWhitespace() {
    try {
        input_stream.backup(0);
        while (isWhitespace(curChar)) {
            curChar = input_stream.BeginToken();
        }
    } catch (java.io.IOException ignored) {
        // Continue to the next iteration of the main loop
    }
}

private boolean isWhitespace(char character) {
    return character <= 44 && (0x100100002600L & (1L << character)) != 0L;
}

private Token processMatchedToken(int curPos) {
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

private TokenMgrError createLexicalError(int curPos) {
    int errorLine = input_stream.getEndLine();
    int errorColumn = input_stream.getEndColumn();
    String errorAfter = getErrorAfter(curPos);
    boolean eofSeen = isEOFSeen(curPos);

    if (eofSeen) {
        if (isNewline(curChar)) {
            errorLine++;
            errorColumn = 0;
        } else {
            errorColumn++;
        }
    } else {
        input_stream.backup(1);
    }

    return new TokenMgrError(eofSeen, curLexState, errorLine, errorColumn, errorAfter, curChar, TokenMgrError.LEXICAL_ERROR);
}

private boolean isEOFSeen(int curPos) {
    try {
        input_stream.readChar();
        input_stream.backup(1);
        return false;
    } catch (java.io.IOException e) {
        return true;
    }
}

private boolean isNewline(char character) {
    return character == '\n' || character == '\r';
}

private String getErrorAfter(int curPos) {
    return curPos <= 1 ? "" : input_stream.GetImage();
}