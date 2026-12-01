public Token getNextToken() {
    Token matchedToken;
    
    EOFLoop: for (;;) {
        // Handle beginning of token
        try {
            curChar = input_stream.BeginToken();
        } catch(java.io.IOException e) {
            jjmatchedKind = 0;
            matchedToken = jjFillToken();
            return matchedToken;
        }

        // Skip whitespace characters
        try { 
            input_stream.backup(0);
            skipWhitespaceCharacters();
        } catch (java.io.IOException e1) { 
            continue EOFLoop; 
        }
        
        // Process token matching
        if (processTokenMatch()) {
            if (isTokenValid()) {
                matchedToken = jjFillToken();
                return matchedToken;
            } else {
                continue EOFLoop;
            }
        } else {
            handleLexicalError();
        }
    }
}

private void skipWhitespaceCharacters() throws java.io.IOException {
    while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L) {
        curChar = input_stream.BeginToken();
    }
}

private boolean processTokenMatch() {
    jjmatchedKind = 0x7fffffff;
    jjmatchedPos = 0;
    int curPos = jjMoveStringLiteralDfa0_0();
    
    if (jjmatchedKind != 0x7fffffff) {
        if (jjmatchedPos + 1 < curPos) {
            input_stream.backup(curPos - jjmatchedPos - 1);
        }
        return true;
    }
    return false;
}

private boolean isTokenValid() {
    return (jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L;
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