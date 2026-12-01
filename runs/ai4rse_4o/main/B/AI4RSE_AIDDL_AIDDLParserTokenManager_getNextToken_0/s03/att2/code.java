public Token getNextToken() {
    while (true) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException e) {
            return createEOFToken();
        }

        try {
            skipInvalidCharacters();
        } catch (java.io.IOException e) {
            continue;
        }

        if (processTokenMatch()) {
            return jjFillToken();
        }

        handleLexicalError();
    }
}

private Token createEOFToken() {
    jjmatchedKind = 0;
    return jjFillToken();
}

private void skipInvalidCharacters() throws java.io.IOException {
    input_stream.backup(0);
    while (isInvalidCharacter(curChar)) {
        curChar = input_stream.BeginToken();
    }
}

private boolean isInvalidCharacter(char character) {
    return character <= 44 && (0x100100002600L & (1L << character)) != 0L;
}

private boolean processTokenMatch() {
    jjmatchedKind = Integer.MAX_VALUE;
    jjmatchedPos = 0;
    int curPos = jjMoveStringLiteralDfa0_0();

    if (jjmatchedKind != Integer.MAX_VALUE) {
        if (jjmatchedPos + 1 < curPos) {
            input_stream.backup(curPos - jjmatchedPos - 1);
        }
        return isTokenMatched();
    }
    return false;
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
        adjustErrorPositionForEOF();
    }

    if (!EOFSeen) {
        input_stream.backup(1);
        errorAfter = getErrorAfter();
    }

    throw new TokenMgrError(EOFSeen, curLexState, errorLine, errorColumn, errorAfter, curChar, TokenMgrError.LEXICAL_ERROR);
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