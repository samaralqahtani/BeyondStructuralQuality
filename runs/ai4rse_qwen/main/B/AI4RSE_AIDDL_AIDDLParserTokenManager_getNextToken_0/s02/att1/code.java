public Token getNextToken() {
    Token matchedToken;
    int curPos = 0;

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
            input_stream.backup(0);
            while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L) {
                curChar = input_stream.BeginToken();
            }
        } catch (java.io.IOException e1) {
            continue EOFLoop;
        }

        jjmatchedKind = 0x7fffffff;
        jjmatchedPos = 0;
        curPos = jjMoveStringLiteralDfa0_0();

        if (jjmatchedKind != 0x7fffffff) {
            if (jjmatchedPos + 1 < curPos) {
                input_stream.backup(curPos - jjmatchedPos - 1);
            }
            if ((jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L) {
                matchedToken = jjFillToken();
                return matchedToken;
            } else {
                continue EOFLoop;
            }
        }

        // Handle lexical error
        LexicalErrorInfo errorInfo = prepareLexicalErrorInfo(curPos);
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
}

private LexicalErrorInfo prepareLexicalErrorInfo(int curPos) {
    LexicalErrorInfo info = new LexicalErrorInfo();
    info.errorLine = input_stream.getEndLine();
    info.errorColumn = input_stream.getEndColumn();
    info.errorAfter = "";
    info.eofSeen = false;

    try {
        input_stream.readChar();
        input_stream.backup(1);
    } catch (java.io.IOException e1) {
        info.eofSeen = true;
        info.errorAfter = curPos <= 1 ? "" : input_stream.GetImage();
        if (curChar == '\n' || curChar == '\r') {
            info.errorLine++;
            info.errorColumn = 0;
        } else {
            info.errorColumn++;
        }
        return info;
    }

    if (!info.eofSeen) {
        input_stream.backup(1);
        info.errorAfter = curPos <= 1 ? "" : input_stream.GetImage();
    }

    return info;
}

private static class LexicalErrorInfo {
    boolean eofSeen;
    int errorLine;
    int errorColumn;
    String errorAfter;
}