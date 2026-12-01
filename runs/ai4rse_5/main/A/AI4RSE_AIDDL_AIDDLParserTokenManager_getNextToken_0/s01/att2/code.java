private static final int NO_MATCH = Integer.MAX_VALUE;
private static final String IGNORED_CHARACTERS = "\t\n\r ,";

public Token getNextToken() {
    while (true) {
        if (!beginToken()) {
            return createEndOfFileToken();
        }

        if (!skipIgnoredCharacters()) {
            continue;
        }

        int currentPosition = matchToken();
        if (jjmatchedKind == NO_MATCH) {
            throw createLexicalError(currentPosition);
        }

        input_stream.backup(Math.max(0, currentPosition - jjmatchedPos - 1));

        if (isTokenKind(jjmatchedKind)) {
            return jjFillToken();
        }
    }
}

private boolean beginToken() {
    try {
        curChar = input_stream.BeginToken();
        return true;
    } catch (java.io.IOException ignored) {
        return false;
    }
}

private Token createEndOfFileToken() {
    jjmatchedKind = 0;
    return jjFillToken();
}

private boolean skipIgnoredCharacters() {
    try {
        input_stream.backup(0);
        while (IGNORED_CHARACTERS.indexOf(curChar) >= 0) {
            curChar = input_stream.BeginToken();
        }
        return true;
    } catch (java.io.IOException ignored) {
        return false;
    }
}

private int matchToken() {
    jjmatchedKind = NO_MATCH;
    jjmatchedPos = 0;
    return jjMoveStringLiteralDfa0_0();
}

private boolean isTokenKind(int kind) {
    return (jjtoToken[kind >> 6] & (1L << (kind & 077))) != 0L;
}

private TokenMgrError createLexicalError(int currentPosition) {
    int errorLine = input_stream.getEndLine();
    int errorColumn = input_stream.getEndColumn();
    boolean endOfInput = isEndOfInput();

    if (endOfInput) {
        int[] location = advanceErrorLocation(errorLine, errorColumn);
        errorLine = location[0];
        errorColumn = location[1];
    } else {
        input_stream.backup(1);
    }

    String errorAfter = currentPosition <= 1
            ? ""
            : input_stream.GetImage();

    return new TokenMgrError(
            endOfInput,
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
    } catch (java.io.IOException ignored) {
        return true;
    }
}

private int[] advanceErrorLocation(int line, int column) {
    if (curChar == '\n' || curChar == '\r') {
        return new int[] {line + 1, 0};
    }
    return new int[] {line, column + 1};
}