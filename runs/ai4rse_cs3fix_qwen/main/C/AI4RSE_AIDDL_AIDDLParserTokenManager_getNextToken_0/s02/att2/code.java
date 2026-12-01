public Token getNextToken() {
    Token matchedToken;
    int curPos = 0;

    EOFLoop :
    for (;;)
    {
        try {
            curChar = input_stream.BeginToken();
        } catch(java.io.IOException e) {
            return createEofToken();
        }

        try {
            handleSkippableCharacters();
        } catch (java.io.IOException e1) {
            continue EOFLoop;
        }
        
        prepareForMatching();
        curPos = jjMoveStringLiteralDfa0_0();
        
        if (isTokenMatchFound()) {
            if (shouldBackupInput(curPos)) {
                input_stream.backup(curPos - jjmatchedPos - 1);
            }
            
            if (isTokenValid()) {
                matchedToken = jjFillToken();
                return matchedToken;
            } else {
                continue EOFLoop;
            }
        }
        
        throw createLexicalError();
    }
}

private Token createEofToken() {
    jjmatchedKind = 0;
    Token matchedToken = jjFillToken();
    return matchedToken;
}

private void handleSkippableCharacters() throws java.io.IOException {
    input_stream.backup(0);
    while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L) {
        curChar = input_stream.BeginToken();
    }
}

private void prepareForMatching() {
    jjmatchedKind = 0x7fffffff;
    jjmatchedPos = 0;
}

private boolean isTokenMatchFound() {
    return jjmatchedKind != 0x7fffffff;
}

private boolean shouldBackupInput(int curPos) {
    return jjmatchedPos + 1 < curPos;
}

private boolean isTokenValid() {
    return (jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L;
}

private TokenMgrError createLexicalError() {
    LexicalErrorInfo errorInfo = gatherLexicalErrorInfo();
    return new TokenMgrError(
        errorInfo.eofSeen, 
        curLexState, 
        errorInfo.errorLine, 
        errorInfo.errorColumn, 
        errorInfo.errorAfter, 
        curChar, 
        TokenMgrError.LEXICAL_ERROR
    );
}

private LexicalErrorInfo gatherLexicalErrorInfo() {
    int errorLine = input_stream.getEndLine();
    int errorColumn = input_stream.getEndColumn();
    String errorAfter = "";
    boolean eofSeen = false;
    
    try {
        input_stream.readChar(); 
        input_stream.backup(1);
    } catch (java.io.IOException e1) {
        eofSeen = true;
        errorAfter = input_stream.GetImage();
        if (curChar == '\n' || curChar == '\r') {
            errorLine++;
            errorColumn = 0;
        } else {
            errorColumn++;
        }
    }
    
    if (!eofSeen) {
        input_stream.backup(1);
        errorAfter = input_stream.GetImage();
    }
    
    return new LexicalErrorInfo(eofSeen, errorLine, errorColumn, errorAfter);
}

private static class LexicalErrorInfo {
    final boolean eofSeen;
    final int errorLine;
    final int errorColumn;
    final String errorAfter;
    
    LexicalErrorInfo(boolean eofSeen, int errorLine, int errorColumn, String errorAfter) {
        this.eofSeen = eofSeen;
        this.errorLine = errorLine;
        this.errorColumn = errorColumn;
        this.errorAfter = errorAfter;
    }
}