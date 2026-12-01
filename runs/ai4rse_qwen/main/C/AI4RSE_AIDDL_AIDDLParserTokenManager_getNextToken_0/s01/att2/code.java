public Token getNextToken() {
    Token matchedToken;

    EOFLoop :
    for (;;)
    {
        try
        {
            curChar = input_stream.BeginToken();
        }
        catch(java.io.IOException e)
        {
            jjmatchedKind = 0;
            matchedToken = jjFillToken();
            return matchedToken;
        }

        try { 
            input_stream.backup(0);
            while (curChar <= 44 && (0x100100002600L & (1L << curChar)) != 0L)
                curChar = input_stream.BeginToken();
        }
        catch (java.io.IOException e1) { 
            continue EOFLoop; 
        }
        
        jjmatchedKind = 0x7fffffff;
        jjmatchedPos = 0;
        int curPos = jjMoveStringLiteralDfa0_0();
        
        if (jjmatchedKind != 0x7fffffff)
        {
            if (jjmatchedPos + 1 < curPos)
                input_stream.backup(curPos - jjmatchedPos - 1);
            if ((jjtoToken[jjmatchedKind >> 6] & (1L << (jjmatchedKind & 077))) != 0L)
            {
                matchedToken = jjFillToken();
                return matchedToken;
            }
            else
            {
                continue EOFLoop;
            }
        }
        
        handleLexicalError();
    }
}

private void handleLexicalError() {
    int error_line = input_stream.getEndLine();
    int error_column = input_stream.getEndColumn();
    String error_after = null;
    boolean EOFSeen = false;
    
    try { 
        input_stream.readChar(); 
        input_stream.backup(1); 
    }
    catch (java.io.IOException e1) {
        EOFSeen = true;
        error_after = ""; // Default empty string
        try {
            error_after = input_stream.GetImage();
        } catch (Exception e2) {
            // Ignore exception, keep empty string
        }
        if (curChar == '\n' || curChar == '\r') {
            error_line++;
            error_column = 0;
        }
        else
            error_column++;
    }
    
    if (!EOFSeen) {
        input_stream.backup(1);
        error_after = ""; // Default empty string
        try {
            error_after = input_stream.GetImage();
        } catch (Exception e) {
            // Ignore exception, keep empty string
        }
    }
    
    throw new TokenMgrError(EOFSeen, curLexState, error_line, error_column, error_after, curChar, TokenMgrError.LEXICAL_ERROR);
}