public Token getNextToken() {
    while (true) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException e) {
            return createEOFToken();
        }

        try {
            skipWhitespaceAndInvalidChars();
        } catch (java.io.IOException e) {
            continue;
        }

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

private void skipWhitespaceAndInvalidChars() throws java.io.IOException {
    input_stream.backup(0);
    while (isWhitespaceOrInvalidChar(curChar)) {
        curChar = input_stream.BeginToken();
    }
}

private boolean isWhitespaceOrInvalidChar(char character) {
    return character <= 44 && (0x100100002600L & (1L << character)) != 0L;
}

private boolean attemptTokenMatch() {
    resetMatchState();
    int curPos = jjMoveStringLiteralDfa0_0();

    if (jjmatchedKind != Integer.MAX_VALUE) {
        backupInputStreamIfNeeded(curPos);
        return isTokenMatched();
    }
    return false;
}

private void resetMatchState() {
    jjmatchedKind = Integer.MAX_VALUE;
    jjmatchedPos = 0;
}

private void backupInputStreamIfNeeded(int curPos) {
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
    String errorAfter = getErrorAfter();
    boolean EOFSeen = isEOFSeen();

    if (EOFSeen) {
        adjustErrorPositionForEOF();
    } else {
        input_stream.backup(1);
    }

    return new TokenMgrError(EOFSeen, curLexState, errorLine, errorColumn, errorAfter, curChar, TokenMgrError.LEXICAL_ERROR);
}

private boolean isEOFSeen() {
    try {
        input_stream.readChar();
        input_stream.backup(1);
        return false;
    } catch (java.io.IOException e) {
        return true;
    }
}

private String getErrorAfter() {
    return jjmatchedPos <= 1 ? "" : input_stream.GetImage();
}

private void adjustErrorPositionForEOF() {
    if (curChar == '\n' || curChar == '\r') {
        input_stream.setEndLine(input_stream.getEndLine() + 1);
        input_stream.setEndColumn(0);
    } else {
        input_stream.setEndColumn(input_stream.getEndColumn() + 1);
    }
}