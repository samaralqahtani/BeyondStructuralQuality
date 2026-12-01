public Token getNextToken() {
    while (true) {
        try {
            initializeTokenProcessing();
            
            if (tryProcessCurrentCharacter()) {
                int curPos = jjMoveStringLiteralDfa0_0();
                
                if (isTokenMatched()) {
                    return createValidToken(curPos);
                } else {
                    throw createLexicalError();
                }
            }
        } catch (ContinueProcessingException e) {
            // Continue the main loop
            continue;
        }
    }
}

private void initializeTokenProcessing() {
    jjmatchedKind = 0x7fffffff;
    jjmatchedPos = 0;
}

private boolean tryProcessCurrentCharacter() throws ContinueProcessingException {
    try {
        curChar = input_stream.BeginToken();
    } catch (java.io.IOException e) {
        jjmatchedKind = 0;
        return false;
    }

    try {
        input_stream.backup(0);
        while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L) {
            curChar = input_stream.BeginToken();
        }
    } catch (java.io.IOException e1) {
        throw new ContinueProcessingException();
    }
    
    return true;
}

private boolean isTokenMatched() {
    return jjmatchedKind != 0x7fffffff;
}

private Token createValidToken(int curPos) {
    if (jjmatchedPos + 1 < curPos) {
        input_stream.backup(curPos - jjmatchedPos - 1);
    }
    
    if ((jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L) {
        return jjFillToken();
    } else {
        throw new ContinueProcessingException();
    }
}

private TokenMgrError createLexicalError() {
    int error_line = input_stream.getEndLine();
    int error_column = input_stream.getEndColumn();
    String error_after = null;
    boolean EOFSeen = false;
    
    try {
        input_stream.readChar();
        input_stream.backup(1);
    } catch (java.io.IOException e1) {
        EOFSeen = true;
        error_after = input_stream.GetImage();
        if (curChar == '\n' || curChar == '\r') {
            error_line++;
            error_column = 0;
        } else {
            error_column++;
        }
    }
    
    if (!EOFSeen) {
        input_stream.backup(1);
        error_after = input_stream.GetImage();
    }
    
    return new TokenMgrError(EOFSeen, curLexState, error_line, error_column, error_after, curChar, TokenMgrError.LEXICAL_ERROR);
}

private static class ContinueProcessingException extends Exception {
    private static final long serialVersionUID = 1L;
}