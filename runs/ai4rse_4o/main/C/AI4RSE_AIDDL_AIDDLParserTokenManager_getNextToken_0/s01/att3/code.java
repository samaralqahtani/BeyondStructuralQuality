public Token getNextToken() {
    while (true) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException e) {
            return createEOFToken();
        }

        skipWhitespace();

        if (matchToken()) {
            return processMatchedToken();
        }

        throw createLexicalError();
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
        // Ignore and continue to the next iteration
    }
}

private boolean isWhitespace(char character) {
    return character <= 44 && (0x100100002600L & (1L << character)) != 0L;
}

private boolean matchToken() {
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
    if (isTokenMatched()) {
        return jjFillToken();
    }
    return null; // Continue to the next iteration
}

private boolean isTokenMatched() {
    return (jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L;
}

private TokenMgrError createLexicalError() {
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
        int[] updatedPosition = updateErrorPositionForEOF(errorLine, errorColumn);
        errorLine = updatedPosition[0];
        errorColumn = updatedPosition[1];
    }

    if (!EOFSeen) {
        input_stream.backup(1);
        errorAfter = getErrorAfter();
    }

    return new TokenMgrError(EOFSeen, curLexState, errorLine, errorColumn, errorAfter, curChar, TokenMgrError.LEXICAL_ERROR);
}

private String getErrorAfter() {
    return jjmatchedPos <= 1 ? "" : input_stream.GetImage();
}

private int[] updateErrorPositionForEOF(int errorLine, int errorColumn) {
    if (curChar == '\n' || curChar == '\r') {
        errorLine++;
        errorColumn = 0;
    } else {
        errorColumn++;
    }
    return new int[]{errorLine, errorColumn};
}