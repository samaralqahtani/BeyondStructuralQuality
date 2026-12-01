public Token getNextToken() {
    Token matchedToken;
    int curPos = 0;

    EOFLoop:
    for (; ; ) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException e) {
            jjmatchedKind = 0;
            matchedToken = jjFillToken();
            return matchedToken;
        }

        try {
            skipIgnoredCharacters();
        } catch (java.io.IOException e1) {
            continue EOFLoop;
        }

        jjmatchedKind = 0x7fffffff;
        jjmatchedPos = 0;
        curPos = jjMoveStringLiteralDfa0_0();

        if (jjmatchedKind != 0x7fffffff) {
            return processMatchedToken(curPos);
        }

        handleLexicalError(curPos);
    }
}

private void skipIgnoredCharacters() throws java.io.IOException {
    input_stream.backup(0);
    while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L) {
        curChar = input_stream.BeginToken();
    }
}

private Token processMatchedToken(int curPos) {
    if (jjmatchedPos + 1 < curPos) {
        input_stream.backup(curPos - jjmatchedPos - 1);
    }
    
    if ((jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L) {
        return jjFillToken();
    } else {
        throw new RuntimeException("EOFLoop continuation needed but not supported in this context");
    }
}

private void handleLexicalError(int curPos) {
    LexicalErrorInfo errorInfo = collectErrorInfo(curPos);
    throw new TokenMgrError(
        errorInfo.EOFSeen, 
        curLexState, 
        errorInfo.errorLine, 
        errorInfo.errorColumn, 
        errorInfo.errorAfter, 
        curChar, 
        TokenMgrError.LEXICAL_ERROR
    );
}

private static class LexicalErrorInfo {
    boolean EOFSeen;
    int errorLine;
    int errorColumn;
    String errorAfter;
    
    LexicalErrorInfo(boolean EOFSeen, int errorLine, int errorColumn, String errorAfter) {
        this.EOFSeen = EOFSeen;
        this.errorLine = errorLine;
        this.errorColumn = errorColumn;
        this.errorAfter = errorAfter;
    }
}

private LexicalErrorInfo collectErrorInfo(int curPos) {
    int errorLine = input_stream.getEndLine();
    int errorColumn = input_stream.getEndColumn();
    String errorAfter = null;
    boolean EOFSeen = false;

    try {
        input_stream.readChar();
        input_stream.backup(1);
    } catch (java.io.IOException e1) {
        EOFSeen = true;
        errorAfter = curPos <= 1 ? "" : input_stream.GetImage();
        if (curChar == '\n' || curChar == '\r') {
            errorLine++;
            errorColumn = 0;
        } else {
            errorColumn++;
        }
    }

    if (!EOFSeen) {
        input_stream.backup(1);
        errorAfter = curPos <= 1 ? "" : input_stream.GetImage();
    }

    return new LexicalErrorInfo(EOFSeen, errorLine, errorColumn, errorAfter);
}