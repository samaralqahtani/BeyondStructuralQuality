public Token getNextToken() {
    Token matchedToken;
    int curPos = 0;

    EOFLoop:
    for (;;) {
        if (!initializeCurrentChar()) {
            jjmatchedKind = 0;
            matchedToken = jjFillToken();
            return matchedToken;
        }

        skipWhitespaceAndSpecialChars();

        jjmatchedKind = 0x7fffffff;
        jjmatchedPos = 0;
        curPos = jjMoveStringLiteralDfa0_0();

        if (jjmatchedKind != 0x7fffffff) {
            return processMatchedToken(curPos);
        }

        handleLexicalError();
    }
}

private boolean initializeCurrentChar() {
    try {
        curChar = input_stream.BeginToken();
        return true;
    } catch (java.io.IOException e) {
        return false;
    }
}

private void skipWhitespaceAndSpecialChars() {
    try {
        input_stream.backup(0);
        while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L) {
            curChar = input_stream.BeginToken();
        }
    } catch (java.io.IOException e1) {
        // This will cause the loop to continue
        throw new RuntimeException(e1);
    }
}

private Token processMatchedToken(int curPos) {
    if (jjmatchedPos + 1 < curPos) {
        input_stream.backup(curPos - jjmatchedPos - 1);
    }
    
    if ((jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L) {
        return jjFillToken();
    }
    
    // Continue the main loop
    throw new RuntimeException("Continue loop");
}

private void handleLexicalError() {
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
    try {
        return input_stream.GetImage();
    } catch (Exception e) {
        return "";
    }
}