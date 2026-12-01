public Token getNextToken() {
    Token matchedToken;
    int curPos = 0;

    while (true) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException e) {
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

private boolean skipCharacters() {
    try {
        input_stream.backup(0);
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
    LexicalErrorInfo errorInfo = gatherErrorInformation();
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

private LexicalErrorInfo gatherErrorInformation() {
    LexicalErrorInfo info = new LexicalErrorInfo();
    info.errorLine = input_stream.getEndLine();
    info.errorColumn = input_stream.getEndColumn();
    info.errorAfter = "";
    
    try {
        input_stream.readChar();
        input_stream.backup(1);
    } catch (java.io.IOException e1) {
        info.eofSeen = true;
        info.errorAfter = input_stream.GetImage();
        if (curChar == '\n' || curChar == '\r') {
            info.errorLine++;
            info.errorColumn = 0;
        } else {
            info.errorColumn++;
        }
        return info;
    }
    
    input_stream.backup(1);
    info.errorAfter = input_stream.GetImage();
    return info;
}

private static class LexicalErrorInfo {
    boolean eofSeen = false;
    int errorLine = 0;
    int errorColumn = 0;
    String errorAfter = "";
}