public Token getNextToken() {
    Token matchedToken;
    int curPos = 0;

    while (true) {
        if (!beginToken()) {
            jjmatchedKind = 0;
            matchedToken = jjFillToken();
            return matchedToken;
        }

        if (skipCharacters()) {
            continue;
        }

        curPos = findTokenMatch();

        if (jjmatchedKind != 0x7fffffff) {
            Token token = createTokenIfValid(curPos);
            if (token != null) {
                return token;
            }
        } else {
            handleLexicalError();
        }
    }
}

private boolean beginToken() {
    try {
        curChar = input_stream.BeginToken();
        return true;
    } catch (java.io.IOException e) {
        return false;
    }
}

private boolean skipCharacters() {
    try {
        while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L) {
            curChar = input_stream.BeginToken();
        }
    } catch (java.io.IOException e) {
        return true;
    }
    return false;
}

private int findTokenMatch() {
    jjmatchedKind = 0x7fffffff;
    jjmatchedPos = 0;
    return jjMoveStringLiteralDfa0_0();
}

private Token createTokenIfValid(int curPos) {
    if (jjmatchedPos + 1 < curPos) {
        input_stream.backup(curPos - jjmatchedPos - 1);
    }
    
    if ((jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L) {
        return jjFillToken();
    }
    
    return null;
}

private void handleLexicalError() {
    LexicalErrorInfo errorInfo = gatherErrorInfo();
    throw new TokenMgrError(errorInfo.EOFSeen, curLexState, 
                           errorInfo.errorLine, errorInfo.errorColumn, 
                           errorInfo.errorAfter, curChar, 
                           TokenMgrError.LEXICAL_ERROR);
}

private LexicalErrorInfo gatherErrorInfo() {
    LexicalErrorInfo info = new LexicalErrorInfo();
    info.errorLine = input_stream.getEndLine();
    info.errorColumn = input_stream.getEndColumn();
    info.errorAfter = "";
    
    try {
        input_stream.readChar();
        input_stream.backup(1);
    } catch (java.io.IOException e1) {
        info.EOFSeen = true;
        info.errorAfter = "" ; // curPos not accessible here
        
        if (curChar == '\n' || curChar == '\r') {
            info.errorLine++;
            info.errorColumn = 0;
        } else {
            info.errorColumn++;
        }
    }
    
    if (!info.EOFSeen) {
        input_stream.backup(1);
        info.errorAfter = ""; // curPos not accessible here
    }
    
    return info;
}

private static class LexicalErrorInfo {
    boolean EOFSeen = false;
    int errorLine = 0;
    int errorColumn = 0;
    String errorAfter = null;
}