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
            input_stream.backup(0);
            skipWhitespaceCharacters();
        } catch (java.io.IOException e1) {
            continue EOFLoop;
        }

        if (processTokenMatch()) {
            matchedToken = jjFillToken();
            return matchedToken;
        } else if (!isTokenKindValid()) {
            continue EOFLoop;
        }

        handleLexicalError();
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
        return (jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L;
    }
    
    return false;
}

private boolean isTokenKindValid() {
    return jjmatchedKind != 0x7fffffff && 
           (jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L;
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
        adjustErrorPosition(error_line, error_column);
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

private void adjustErrorPosition(int error_line, int error_column) {
    if (curChar == '\n' || curChar == '\r') {
        error_line++;
        error_column = 0;
    } else {
        error_column++;
    }
}