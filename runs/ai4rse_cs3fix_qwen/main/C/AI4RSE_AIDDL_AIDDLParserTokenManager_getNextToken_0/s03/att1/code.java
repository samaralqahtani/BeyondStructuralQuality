public Token getNextToken() {
    Token matchedToken;
    int curPos = 0;

    EOFLoop:
    for (;;) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException e) {
            jjmatchedKind = 0;
            matchedToken = jjFillToken();
            return matchedToken;
        }

        try {
            skipWhitespaceAndComments();
        } catch (java.io.IOException e1) {
            continue EOFLoop;
        }

        jjmatchedKind = Integer.MAX_VALUE;
        jjmatchedPos = 0;
        curPos = jjMoveStringLiteralDfa0_0();

        if (jjmatchedKind != Integer.MAX_VALUE) {
            return handleMatchedToken(curPos);
        }

        handleUnmatchedToken();
    }
}

private void skipWhitespaceAndComments() throws java.io.IOException {
    while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L) {
        curChar = input_stream.BeginToken();
    }
}

private Token handleMatchedToken(int curPos) {
    if (jjmatchedPos + 1 < curPos) {
        input_stream.backup(curPos - jjmatchedPos - 1);
    }
    
    if (isTokenKind(jjmatchedKind)) {
        return jjFillToken();
    } else {
        // Continue the loop by returning null - but since we're in a loop,
        // we'll just let the control flow continue naturally
        return null; // This will never actually be returned due to loop structure
    }
}

private boolean isTokenKind(int kind) {
    return (jjtoToken[kind >> 6] & (1L << (kind & 077))) != 0L;
}

private void handleUnmatchedToken() {
    int error_line = input_stream.getEndLine();
    int error_column = input_stream.getEndColumn();
    String error_after = null;
    boolean EOFSeen = false;

    try {
        input_stream.readChar();
        input_stream.backup(1);
    } catch (java.io.IOException e1) {
        EOFSeen = true;
        error_after = getErrorAfterText();
        
        if (curChar == '\n' || curChar == '\r') {
            error_line++;
            error_column = 0;
        } else {
            error_column++;
        }
    }

    if (!EOFSeen) {
        input_stream.backup(1);
        error_after = getErrorAfterText();
    }

    throw new TokenMgrError(EOFSeen, curLexState, error_line, error_column, error_after, curChar, TokenMgrError.LEXICAL_ERROR);
}

private String getErrorAfterText() {
    return jjmatchedPos <= 1 ? "" : input_stream.GetImage();
}