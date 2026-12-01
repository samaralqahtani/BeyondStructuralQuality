public Token getNextToken() {
    Token matchedToken;
    int curPos = 0;

    EOFLoop :
    for (;;)
    {
        try {
            curChar = input_stream.BeginToken();
        } catch(java.io.IOException e) {
            jjmatchedKind = 0;
            matchedToken = jjFillToken();
            return matchedToken;
        }

        try {
            skipInvalidCharacters();
        } catch (java.io.IOException e1) {
            continue EOFLoop;
        }
        
        prepareMatching();
        curPos = jjMoveStringLiteralDfa0_0();

        if (jjmatchedKind != 0x7fffffff) {
            if (shouldReturnToken(curPos)) {
                matchedToken = jjFillToken();
                return matchedToken;
            } else {
                continue EOFLoop;
            }
        }
        
        throwLexicalError();
    }
}

private void skipInvalidCharacters() throws java.io.IOException {
    while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L) {
        curChar = input_stream.BeginToken();
    }
}

private void prepareMatching() {
    jjmatchedKind = 0x7fffffff;
    jjmatchedPos = 0;
}

private boolean shouldReturnToken(int curPos) {
    if (jjmatchedPos + 1 < curPos) {
        input_stream.backup(curPos - jjmatchedPos - 1);
    }
    return (jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L;
}

private void throwLexicalError() {
    LexicalErrorInfo errorInfo = collectErrorInformation();
    throw new TokenMgrError(
        errorInfo.eofSeen, 
        curLexState, 
        errorInfo.errorLine, 
        errorInfo.errorColumn, 
        errorInfo.errorAfter, 
        curChar, 
        TokenMgrError.LEXICAL_ERROR
    );
}

private static class LexicalErrorInfo {
    boolean eofSeen;
    int errorLine;
    int errorColumn;
    String errorAfter;
    
    LexicalErrorInfo(boolean eofSeen, int errorLine, int errorColumn, String errorAfter) {
        this.eofSeen = eofSeen;
        this.errorLine = errorLine;
        this.errorColumn = errorColumn;
        this.errorAfter = errorAfter;
    }
}

private LexicalErrorInfo collectErrorInformation() {
    int errorLine = input_stream.getEndLine();
    int errorColumn = input_stream.getEndColumn();
    String errorAfter = null;
    boolean EOFSeen = false;
    
    try {
        input_stream.readChar(); 
        input_stream.backup(1);
    } catch (java.io.IOException e1) {
        EOFSeen = true;
        errorAfter = jjmatchedPos <= 1 ? "" : input_stream.GetImage();
        if (curChar == '\n' || curChar == '\r') {
            errorLine++;
            errorColumn = 0;
        } else {
            errorColumn++;
        }
    }
    
    if (!EOFSeen) {
        input_stream.backup(1);
        errorAfter = jjmatchedPos <= 1 ? "" : input_stream.GetImage();
    }
    
    return new LexicalErrorInfo(EOFSeen, errorLine, errorColumn, errorAfter);
}