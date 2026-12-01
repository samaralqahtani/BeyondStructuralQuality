public Token getNextToken() {
    while (true) {
        try {
            if (tryProcessToken()) {
                return createValidToken();
            }
        } catch (java.io.IOException e) {
            return handleIOException(e);
        }
    }
}

private boolean tryProcessToken() throws java.io.IOException {
    curChar = input_stream.BeginToken();
    
    skipWhitespaceCharacters();
    
    jjmatchedKind = Integer.MAX_VALUE;
    jjmatchedPos = 0;
    
    int curPos = jjMoveStringLiteralDfa0_0();
    
    if (jjmatchedKind != Integer.MAX_VALUE) {
        if (jjmatchedPos + 1 < curPos) {
            input_stream.backup(curPos - jjmatchedPos - 1);
        }
        return isValidTokenKind();
    }
    
    throw createTokenMgrError();
}

private void skipWhitespaceCharacters() throws java.io.IOException {
    input_stream.backup(0);
    while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L) {
        curChar = input_stream.BeginToken();
    }
}

private boolean isValidTokenKind() {
    return (jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L;
}

private Token createValidToken() {
    return jjFillToken();
}

private Token handleIOException(java.io.IOException e) {
    jjmatchedKind = 0;
    return jjFillToken();
}

private TokenMgrError createTokenMgrError() {
    int error_line = input_stream.getEndLine();
    int error_column = input_stream.getEndColumn();
    String error_after = "";
    boolean EOFSeen = false;
    
    try {
        input_stream.readChar();
        input_stream.backup(1);
    } catch (java.io.IOException e1) {
        EOFSeen = true;
        if (curChar == '\n' || curChar == '\r') {
            error_line++;
            error_column = 0;
        } else {
            error_column++;
        }
    }
    
    if (!EOFSeen) {
        input_stream.backup(1);
    }
    
    error_after = input_stream.GetImage();
    if (error_after == null) {
        error_after = "";
    }
    
    return new TokenMgrError(EOFSeen, curLexState, error_line, error_column, error_after, curChar, TokenMgrError.LEXICAL_ERROR);
}