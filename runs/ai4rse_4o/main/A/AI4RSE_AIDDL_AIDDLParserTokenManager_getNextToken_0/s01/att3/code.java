public Token getNextToken() {
    while (true) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException e) {
            return createEOFToken();
        }

        skipInvalidCharacters();

        if (attemptTokenMatch()) {
            return jjFillToken();
        }

        throw createLexicalError();
    }
}

private Token createEOFToken() {
    jjmatchedKind = 0;
    return jjFillToken();
}

private void skipInvalidCharacters() {
    try {
        input_stream.backup(0);
        while (isInvalidCharacter(curChar)) {
            curChar = input_stream.BeginToken();
        }
    } catch (java.io.IOException ignored) {
        // Continue to the next iteration of the main loop
    }
}

private boolean isInvalidCharacter(int character) {
    return character <= 44 && (0x100100002600L & (1L << character)) != 0L;
}

private boolean attemptTokenMatch() {
    jjmatchedKind = Integer.MAX_VALUE;
    jjmatchedPos = 0;
    int curPos = jjMoveStringLiteralDfa0_0();

    if (jjmatchedKind != Integer.MAX_VALUE) {
        adjustInputStreamPosition(curPos);
        return isTokenMatched();
    }
    return false;
}

private void adjustInputStreamPosition(int curPos) {
    if (jjmatchedPos + 1 < curPos) {
        input_stream.backup(curPos - jjmatchedPos - 1);
    }
}

private boolean isTokenMatched() {
    return (jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L;
}

private TokenMgrError createLexicalError() {
    int errorLine = input_stream.getEndLine();
    int errorColumn = input_stream.getEndColumn();
    String errorAfter = determineErrorAfter();
    boolean EOFSeen = false;

    try {
        input_stream.readChar();
        input_stream.backup(1);
    } catch (java.io.IOException e) {
        EOFSeen = true;
        errorAfter = determineErrorAfter();
        int[] adjustedPosition = adjustErrorPositionForEOF(errorLine, errorColumn);
        errorLine = adjustedPosition[0];
        errorColumn = adjustedPosition[1];
    }

    if (!EOFSeen) {
        input_stream.backup(1);
        errorAfter = determineErrorAfter();
    }

    return new TokenMgrError(EOFSeen, curLexState, errorLine, errorColumn, errorAfter, curChar, TokenMgrError.LEXICAL_ERROR);
}

private String determineErrorAfter() {
    return jjmatchedPos <= 1 ? "" : input_stream.GetImage();
}

private int[] adjustErrorPositionForEOF(int errorLine, int errorColumn) {
    if (curChar == '\n' || curChar == '\r') {
        errorLine++;
        errorColumn = 0;
    } else {
        errorColumn++;
    }
    return new int[]{errorLine, errorColumn};
}