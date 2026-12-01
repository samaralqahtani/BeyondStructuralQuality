public Token getNextToken() {
    while (true) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException e) {
            jjmatchedKind = 0;
            return jjFillToken();
        }

        if (!skipIgnoredCharacters()) {
            continue;
        }

        jjmatchedKind = Integer.MAX_VALUE;
        jjmatchedPos = 0;

        int curPos = jjMoveStringLiteralDfa0_0();
        if (jjmatchedKind == Integer.MAX_VALUE) {
            throw createLexicalError(curPos);
        }

        backupToMatchedPosition(curPos);

        if (isTokenKind(jjmatchedKind)) {
            return jjFillToken();
        }
    }
}

private boolean skipIgnoredCharacters() {
    try {
        input_stream.backup(0);
        while (isIgnoredCharacter(curChar)) {
            curChar = input_stream.BeginToken();
        }
        return true;
    } catch (java.io.IOException e) {
        return false;
    }
}

private boolean isIgnoredCharacter(char character) {
    return character <= 44
            && (0x100100002600L & (1L << character)) != 0L;
}

private void backupToMatchedPosition(int curPos) {
    int backupAmount = curPos - jjmatchedPos - 1;
    if (backupAmount > 0) {
        input_stream.backup(backupAmount);
    }
}

private boolean isTokenKind(int kind) {
    return (jjtoToken[kind >> 6] & (1L << (kind & 077))) != 0L;
}

private TokenMgrError createLexicalError(int curPos) {
    int errorLine = input_stream.getEndLine();
    int errorColumn = input_stream.getEndColumn();
    boolean eofSeen = isEndOfInput();

    if (eofSeen) {
        if (curChar == '\n' || curChar == '\r') {
            errorLine++;
            errorColumn = 0;
        } else {
            errorColumn++;
        }
    } else {
        input_stream.backup(1);
    }

    String errorAfter = curPos <= 1 ? "" : input_stream.GetImage();

    return new TokenMgrError(
            eofSeen,
            curLexState,
            errorLine,
            errorColumn,
            errorAfter,
            curChar,
            TokenMgrError.LEXICAL_ERROR);
}

private boolean isEndOfInput() {
    try {
        input_stream.readChar();
        input_stream.backup(1);
        return false;
    } catch (java.io.IOException e) {
        return true;
    }
}