private int jjMoveNfa_0(int startState, int curPos) {
    int startsAt = 0;
    jjnewStateCnt = 56;
    int i = 1;
    jjstateSet[0] = startState;
    int kind = 0x7fffffff;
    
    for (;;) {
        if (++jjround == 0x7fffffff)
            ReInitRounds();
            
        if (curChar < 64) {
            long l = 1L << curChar;
            processLowCharStates(l, kind);
        } else if (curChar < 128) {
            long l = 1L << (curChar & 077);
            processMidCharStates(l, kind);
        } else {
            int i2 = (curChar & 0xff) >> 6;
            long l2 = 1L << (curChar & 077);
            processHighCharStates(i2, l2, kind);
        }
        
        if (kind != 0x7fffffff) {
            jjmatchedKind = kind;
            jjmatchedPos = curPos;
            kind = 0x7fffffff;
        }
        
        ++curPos;
        if ((i = jjnewStateCnt) == (startsAt = 56 - (jjnewStateCnt = startsAt)))
            return curPos;
            
        try { 
            curChar = input_stream.readChar(); 
        } catch(java.io.IOException e) { 
            return curPos; 
        }
    }
}

private void processLowCharStates(long l, int kind) {
    int i = jjnewStateCnt;
    int startsAt = 56 - jjnewStateCnt;
    
    do {
        switch(jjstateSet[--i]) {
            case 0:
                handleState0(l, kind);
                break;
            case 56:
                handleState56(l, kind);
                break;
            case 1:
                if ((0xfffffffffffffbffL & l) != 0L)
                    jjCheckNAddTwoStates(1, 2);
                break;
            case 2:
                if (curChar == 10 && kind > 1)
                    kind = 1;
                break;
            case 9:
                handleState9(l, kind);
                break;
            case 10:
                handleState10(l, kind);
                break;
            case 11:
                if (curChar == 63)
                    jjstateSet[jjnewStateCnt++] = 12;
                break;
            case 13:
                handleState13(l, kind);
                break;
            case 14:
                if (curChar == 34)
                    jjCheckNAddStates(10, 12);
                break;
            case 16:
                jjCheckNAddStates(10, 12);
                break;
            case 17:
                if ((0xfffffffbffffffffL & l) != 0L)
                    jjCheckNAddStates(10, 12);
                break;
            case 18:
                if (curChar == 34 && kind > 30)
                    kind = 30;
                break;
            case 19:
                handleNumericStates(l, kind);
                break;
            case 44:
                handleState44(l, kind);
                break;
            case 45:
                handleState45(l, kind);
                break;
            case 46:
                if (curChar == 35)
                    jjAddStates(22, 24);
                break;
            case 48:
                handleState48(l, kind);
                break;
            case 49:
                handleState49(l, kind);
                break;
            case 51:
                handleState51(l, kind);
                break;
            case 52:
                handleState52(l, kind);
                break;
            case 54:
                handleState54(l, kind);
                break;
            case 55:
                handleState55(l, kind);
                break;
            default : break;
        }
    } while(i != startsAt);
}

private void processMidCharStates(long l, int kind) {
    int i = jjnewStateCnt;
    int startsAt = 56 - jjnewStateCnt;
    
    do {
        switch(jjstateSet[--i]) {
            case 0:
                handleMidState0(l, kind);
                break;
            case 56:
                handleMidState56(l, kind);
                break;
            case 1:
                jjAddStates(27, 28);
                break;
            case 3:
                if (curChar == 73)
                    jjstateSet[jjnewStateCnt++] = 4;
                break;
            case 4:
                if (curChar == 78)
                    jjstateSet[jjnewStateCnt++] = 5;
                break;
            case 5:
                if (curChar == 70 && kind > 26)
                    kind = 26;
                break;
            case 6:
                if (curChar == 78)
                    jjstateSet[jjnewStateCnt++] = 7;
                break;
            case 7:
                if (curChar == 97)
                    jjstateSet[jjnewStateCnt++] = 8;
                break;
            case 8:
                if (curChar == 78 && kind > 27)
                    kind = 27;
                break;
            case 9:
                handleMidState9(l, kind);
                break;
            case 10:
                handleMidState10(l, kind);
                break;
            case 12:
                handleMidState12(l, kind);
                break;
            case 13:
                handleMidState13(l, kind);
                break;
            case 15:
                if (curChar == 92)
                    jjstateSet[jjnewStateCnt++] = 16;
                break;
            case 16:
                jjCheckNAddStates(10, 12);
                break;
            case 17:
                if ((0xffffffffefffffffL & l) != 0L)
                    jjCheckNAddStates(10, 12);
                break;
            case 23:
                if ((0x2000000020L & l) != 0L)
                    jjAddStates(29, 31);
                break;
            case 47:
                if (curChar == 98)
                    jjAddStates(32, 33);
                break;
            case 50:
                if (curChar == 120)
                    jjCheckNAddTwoStates(51, 52);
                break;
            case 52:
                handleMidState52(l, kind);
                break;
            case 53:
                if (curChar == 111)
                    jjAddStates(34, 35);
                break;
            default : break;
        }
    } while(i != startsAt);
}

private void processHighCharStates(int i2, long l2, int kind) {
    int i = jjnewStateCnt;
    int startsAt = 56 - jjnewStateCnt;
    
    do {
        switch(jjstateSet[--i]) {
            case 56:
            case 17:
            case 16:
                if ((jjbitVec0[i2] & l2) != 0L)
                    jjCheckNAddStates(10, 12);
                break;
            case 1:
                if ((jjbitVec0[i2] & l2) != 0L)
                    jjAddStates(27, 28);
                break;
            default : break;
        }
    } while(i != startsAt);
}

private void handleState0(long l, int kind) {
    if ((0x7000ecca00000000L & l) != 0L) {
        if (kind > 28)
            kind = 28;
        jjCheckNAdd(10);
    } else if ((0x3fe000000000000L & l) != 0L) {
        if (kind > 23)
            kind = 23;
        jjCheckNAddStates(0, 6);
    } else if (curChar == 48) {
        if (kind > 23)
            kind = 23;
        jjCheckNAddStates(7, 9);
    } else if (curChar == 34)
        jjCheckNAddStates(10, 12);
    else if (curChar == 59)
        jjCheckNAddTwoStates(1, 2);
    else if (curChar == 63)
        jjstateSet[jjnewStateCnt++] = 12;
    if ((0x280000000000L & l) != 0L)
        jjAddStates(13, 21);
    else if (curChar == 35)
        jjAddStates(22, 24);
}

private void handleState56(long l, int kind) {
    if ((0xfffffffbffffffffL & l) != 0L)
        jjCheckNAddStates(10, 12);
    else if (curChar == 34) {
        if (kind > 30)
            kind = 30;
    }
}

private void handleState9(long l, int kind) {
    if ((0x7000ecca00000000L & l) == 0L)
        return;
    if (kind > 28)
        kind = 28;
    jjCheckNAdd(10);
}

private void handleState10(long l, int kind) {
    if ((0x73ff6cca00000000L & l) == 0L)
        return;
    if (kind > 28)
        kind = 28;
    jjCheckNAdd(10);
}

private void handleState13(long l, int kind) {
    if ((0x3ff608000000000L & l) == 0L)
        return;
    if (kind > 29)
        kind = 29;
    jjstateSet[jjnewStateCnt++] = 13;
}

private void handleNumericStates(long l, int kind) {
    if ((0x280000000000L & l) != 0L)
        jjAddStates(13, 21);
}

private void handleState44(long l, int kind) {
    if (curChar != 48)
        return;
    if (kind > 23)
        kind = 23;
    jjCheckNAddStates(7, 9);
}

private void handleState45(long l, int kind) {
    if ((0x3fe000000000000L & l) == 0L)
        return;
    if (kind > 23)
        kind = 23;
    jjCheckNAddStates(0, 6);
}

private void handleState48(long l, int kind) {
    if ((0x280000000000L & l) != 0L)
        jjCheckNAdd(49);
}

private void handleState49(long l, int kind) {
    if ((0x3000000000000L & l) == 0L)
        return;
    if (kind > 20)
        kind = 20;
    jjCheckNAdd(49);
}

private void handleState51(long l, int kind) {
    if ((0x280000000000L & l) != 0L)
        jjCheckNAdd(52);
}

private void handleState52(long l, int kind) {
    if ((0x3ff000000000000L & l) == 0L)
        return;
    if (kind > 21)
        kind = 21;
    jjCheckNAdd(52);
}

private void handleState54(long l, int kind) {
    if ((0x280000000000L & l) != 0L)
        jjCheckNAdd(55);
}

private void handleState55(long l, int kind) {
    if ((0xff000000000000L & l) == 0L)
        return;
    if (kind > 22)
        kind = 22;
    jjCheckNAdd(55);
}

private void handleMidState0(long l, int kind) {
    if ((0x17fffffe07fffffeL & l) != 0L) {
        if (kind > 28)
            kind = 28;
        jjCheckNAdd(10);
    }
    if (curChar == 78)
        jjstateSet[jjnewStateCnt++] = 7;
    else if (curChar == 73)
        jjstateSet[jjnewStateCnt++] = 4;
}

private void handleMidState56(long l, int kind) {
    if ((0xffffffffefffffffL & l) != 0L)
        jjCheckNAddStates(10, 12);
    else if (curChar == 92)
        jjstateSet[jjnewStateCnt++] = 16;
}

private void handleMidState9(long l, int kind) {
    if ((0x17fffffe07fffffeL & l) == 0L)
        return;
    if (kind > 28)
        kind = 28;
    jjCheckNAdd(10);
}

private void handleMidState10(long l, int kind) {
    if ((0x17fffffe87fffffeL & l) == 0L)
        return;
    if (kind > 28)
        kind = 28;
    jjCheckNAdd(10);
}

private void handleMidState12(long l, int kind) {
    if ((0x7fffffe07fffffeL & l) == 0L)
        return;
    if (kind > 29)
        kind = 29;
    jjCheckNAdd(13);
}

private void handleMidState13(long l, int kind) {
    if ((0x7fffffe87fffffeL & l) == 0L)
        return;
    if (kind > 29)
        kind = 29;
    jjCheckNAdd(13);
}

private void handleMidState52(long l, int kind) {
    if ((0x7e0000007eL & l) == 0L)
        return;
    if (kind > 21)
        kind = 21;
    jjCheckNAdd(52);
}