public Token getNextToken() {
    Token matchedToken;

    EOFLoop:
    for (;;) {
        try {
            curChar = input_stream.BeginToken();
        } catch (java.io.IOException e) {
            jjmatchedKind = 0;
            matchedToken = jjFillToken();
            return matchedToken;
        }

        try {
            skipWhitespaceAndSpecialChars();
        } catch (java.io.IOException e1) {
            continue EOFLoop;
        }

        if (tryMatchToken()) {
            matchedToken = createMatchedToken();
            if (matchedToken != null) {
                return matchedToken;
            }
        }

        handleLexicalError();
    }
}

private void skipWhitespaceAndSpecialChars() throws java.io.IOException {
    input_stream.backup(0);
    while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L) {
        curChar = input_stream.BeginToken();
    }
}

private boolean tryMatchToken() {
    jjmatchedKind = 0x7fffffff;
    jjmatchedPos = 0;
    int curPos = jjMoveStringLiteralDfa0_0();

    if (jjmatchedKind != 0x7fffffff) {
        if (jjmatchedPos + 1 < curPos) {
            input_stream.backup(curPos - jjmatchedPos - 1);
        }
        return isTokenKindValid();
    }
    return false;
}

private boolean isTokenKindValid() {
    return (jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L;
}

private Token createMatchedToken() {
    if (isTokenKindValid()) {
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
    }

    if (!info.eofSeen) {
        input_stream.backup(1);
        info.errorAfter = input_stream.GetImage();
    }

    return info;
}

private static class LexicalErrorInfo {
    boolean eofSeen = false;
    int errorLine = 0;
    int errorColumn = 0;
    String errorAfter = "";
}