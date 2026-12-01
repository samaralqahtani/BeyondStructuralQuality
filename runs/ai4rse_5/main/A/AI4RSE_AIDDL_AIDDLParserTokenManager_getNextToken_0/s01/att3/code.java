private static final int NO_MATCH = Integer.MAX_VALUE;
private static final String IGNORED_CHARACTERS = "\t\n\r ,";

public Token getNextToken() {
    for (;;) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException endOfInput) {
            jjmatchedKind = 0;
            return jjFillToken();
        }

        try {
            input_stream.backup(0);
            while (IGNORED_CHARACTERS.indexOf(curChar) >= 0) {
                curChar = input_stream.BeginToken();
            }
        } catch (java.io.IOException endOfInput) {
            continue;
        }

        jjmatchedKind = NO_MATCH;
        jjmatchedPos = 0;
        int currentPosition = jjMoveStringLiteralDfa0_0();

        if (jjmatchedKind == NO_MATCH) {
            throw createLexicalError(currentPosition);
        }

        input_stream.backup(
                Math.max(0, currentPosition - jjmatchedPos - 1));

        if ((jjtoToken[jjmatchedKind >> 6]
                & (1L << (jjmatchedKind & 0x3f))) != 0L) {
            return jjFillToken();
        }
    }
}

private TokenMgrError createLexicalError(int currentPosition) {
    int errorLine = input_stream.getEndLine();
    int errorColumn = input_stream.getEndColumn();

    try {
        input_stream.readChar();
        input_stream.backup(2);

        return new TokenMgrError(
                false,
                curLexState,
                errorLine,
                errorColumn,
                getErrorAfter(currentPosition),
                curChar,
                TokenMgrError.LEXICAL_ERROR);
    } catch (java.io.IOException endOfInput) {
        if (curChar == '\n' || curChar == '\r') {
            errorLine++;
            errorColumn = 0;
        } else {
            errorColumn++;
        }

        return new TokenMgrError(
                true,
                curLexState,
                errorLine,
                errorColumn,
                getErrorAfter(currentPosition),
                curChar,
                TokenMgrError.LEXICAL_ERROR);
    }
}

private String getErrorAfter(int currentPosition) {
    return currentPosition <= 1 ? "" : input_stream.GetImage();
}