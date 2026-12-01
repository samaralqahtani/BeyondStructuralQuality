public Token getNextToken() {
    Token matchedToken;
    int curPos = 0;

    while (true) {
        if (!processNextCharacter()) {
            continue;
        }

        curPos = processStringLiterals();
        
        if (jjmatchedKind != 0x7fffffff) {
            return handleMatchedToken(curPos);
        }

        throw createTokenMgrError();
    }
}

private boolean processNextCharacter() {
    try {
        curChar = input_stream.BeginToken();
    } catch (java.io.IOException e) {
        jjmatchedKind = 0;
        matchedToken = jjFillToken();
        return matchedToken;
    }

    try {
        input_stream.backup(0);
        while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L) {
            curChar = input_stream.BeginToken();
        }
    } catch (java.io.IOException e1) {
        return false;
    }
    
    jjmatchedKind = 0x7fffffff;
    jjmatchedPos = 0;
    return true;
}

private int processStringLiterals() {
    return jjMoveStringLiteralDfa0_0();
}

private Token handleMatchedToken(int curPos) {
    if (jjmatchedPos + 1 < curPos) {
        input_stream.backup(curPos - jjmatchedPos - 1);
    }
    
    if ((jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L) {
        return jjFillToken();
    } else {
        throw new RuntimeException("Invalid token kind");
    }
}

private TokenMgrError createTokenMgrError() {
    int error_line = input_stream.getEndLine();
    int error_column = input_stream.getEndColumn();
    String error_after = null;
    boolean EOFSeen = false;
    
    try {
        input_stream.readChar();
        input_stream.backup(1);
    } catch (java.io.IOException e1) {
        EOFSeen = true;
        error_after = curPos <= 1 ? "" : input_stream.GetImage();
        if (curChar == '\n' || curChar == '\r') {
            error_line++;
            error_column = 0;
        } else {
            error_column++;
        }
    }
    
    if (!EOFSeen) {
        input_stream.backup(1);
        error_after = curPos <= 1 ? "" : input_stream.GetImage();
    }
    
    return new TokenMgrError(EOFSeen, curLexState, error_line, error_column, error_after, curChar, TokenMgrError.LEXICAL_ERROR);
}