public Token getNextToken() {
    Token matchedToken;
    int curPos = 0;

    EOFLoop: for (;;) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException e) {
            jjmatchedKind = 0;
            matchedToken = jjFillToken();
            return matchedToken;
        }

        try {
            processInitialChar();
        } catch (java.io.IOException e1) {
            continue EOFLoop;
        }

        jjmatchedKind = 0x7fffffff;
        jjmatchedPos = 0;
        curPos = jjMoveStringLiteralDfa0_0();

        if (jjmatchedKind != 0x7fffffff) {
            return handleValidMatch(curPos);
        } else {
            handleNoMatch();
        }
    }
}

private void processInitialChar() throws java.io.IOException {
    input_stream.backup(0);
    while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L) {
        curChar = input_stream.BeginToken();
    }
}

private Token handleValidMatch(int curPos) {
    if (jjmatchedPos + 1 < curPos) {
        input_stream.backup(curPos - jjmatchedPos - 1);
    }

    if (isTokenKind(jjmatchedKind)) {
        return jjFillToken();
    } else {
        throw new RuntimeException("Continue EOFLoop");
    }
}

private boolean isTokenKind(int kind) {
    return (jjtoToken[kind >> 6] & (1L << (kind & 077))) != 0L;
}

private void handleNoMatch() {
    LexicalErrorInfo errorInfo = collectLexicalErrorInfo();
    throw new TokenMgrError(errorInfo.eofSeen, curLexState, errorInfo.errorLine, 
                           errorInfo.errorColumn, errorInfo.errorAfter, 
                           curChar, TokenMgrError.LEXICAL_ERROR);
}

private LexicalErrorInfo collectLexicalErrorInfo() {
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